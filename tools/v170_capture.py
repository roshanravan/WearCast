"""Capture and verify targeted v1.7.0 Lifestyle & Environmental Intelligence screens on isolated Android emulators."""
import argparse
import hashlib
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ADB = str(ROOT / ".gradle/android-sdk/platform-tools/adb.exe")
PACKAGE = "com.wearcast.app"
OUT_DIR = ROOT / "docs/screenshots/v1.7.0"
PREV_DIR = OUT_DIR / "readme-previews"


def adb(*args, serial=None, binary=False):
    cmd = [ADB]
    if serial:
        cmd += ["-s", serial]
    cmd += list(args)
    res = subprocess.run(cmd, capture_output=True, check=True)
    return res.stdout if binary else res.stdout.decode("utf-8", errors="replace")


def screen_size(serial=None):
    out = adb("shell", "wm", "size", serial=serial)
    m = re.search(r"(\d+)x(\d+)", out)
    return (int(m.group(1)), int(m.group(2))) if m else (1080, 2400)


def dump_nodes(serial=None, onscreen_only=True):
    w, h = screen_size(serial)
    adb("shell", "uiautomator", "dump", "/data/local/tmp/ui.xml", serial=serial)
    xml_text = adb("exec-out", "cat", "/data/local/tmp/ui.xml", serial=serial)
    root = ET.fromstring(xml_text)
    nodes = []
    for elem in root.iter("node"):
        text = (elem.attrib.get("text") or "").strip()
        desc = (elem.attrib.get("content-desc") or "").strip()
        bounds = elem.attrib.get("bounds") or ""
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            cx, cy = (x1 + x2) // 2, (y1 + y2) // 2
            if onscreen_only and not (y2 > y1 and 60 <= cy <= h - 90 and x2 > x1):
                continue
        else:
            x1 = y1 = x2 = y2 = cx = cy = 0
        nodes.append((text, desc, cx, cy, x1, y1, x2, y2))
    return nodes


def visible_texts(serial=None):
    return [t or d for t, d, *_ in dump_nodes(serial=serial) if t or d]


def swipe_down(distance=750, serial=None):
    w, h = screen_size(serial)
    x = w // 2
    y1 = int(h * 0.74)
    y2 = max(int(h * 0.16), y1 - distance)
    adb("shell", "input", "swipe", str(x), str(y1), str(x), str(y2), "900", serial=serial)
    time.sleep(0.6)


def swipe_up(distance=600, serial=None):
    w, h = screen_size(serial)
    x = w // 2
    y1 = int(h * 0.25)
    y2 = min(int(h * 0.85), y1 + distance)
    adb("shell", "input", "swipe", str(x), str(y1), str(x), str(y2), "900", serial=serial)
    time.sleep(0.6)


def find_node(target, partial=False, serial=None):
    for text, desc, cx, cy, x1, y1, x2, y2 in dump_nodes(serial=serial):
        for candidate in (text, desc):
            if not candidate:
                continue
            hit = target.lower() in candidate.lower() if partial else target.lower() == candidate.lower()
            if hit and cx > 0 and cy > 0:
                return (text, desc, cx, cy, x1, y1, x2, y2)
    return None


def scroll_header_near_top(target, partial=False, max_scrolls=28, top_limit=680, serial=None):
    """Scrolls down gently until target node is visible and positioned near the top of the viewport."""
    _, h = screen_size(serial)
    for _ in range(max_scrolls + 1):
        node = find_node(target, partial=partial, serial=serial)
        if node is not None:
            y1 = node[5]
            if y1 <= top_limit:
                return True
            delta = min(int(h * 0.42), max(140, y1 - 320))
            swipe_down(delta, serial=serial)
            continue
        swipe_down(int(h * 0.32), serial=serial)
    return find_node(target, partial=partial, serial=serial) is not None


def scroll_until(target, max_scrolls=18, distance=900, serial=None):
    for _ in range(max_scrolls + 1):
        joined = " | ".join(visible_texts(serial=serial)).lower()
        if target.lower() in joined:
            return True
        swipe_down(distance, serial=serial)
    return False


def tap_label(target, partial=False, max_scrolls=8, optional=False, serial=None):
    for _ in range(max_scrolls + 1):
        node = find_node(target, partial=partial, serial=serial)
        if node is not None:
            adb("shell", "input", "tap", str(node[2]), str(node[3]), serial=serial)
            time.sleep(1.0)
            return True
        swipe_down(750, serial=serial)
    if optional:
        return False
    raise AssertionError(f"Could not find UI element matching {target!r}. Visible: {visible_texts(serial=serial)[:24]}")


def launch_app(serial=None):
    adb("shell", "am", "force-stop", PACKAGE, serial=serial)
    time.sleep(0.4)
    adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/.MainActivity", serial=serial)
    for _ in range(8):
        time.sleep(0.7)
        joined = " | ".join(visible_texts(serial=serial))
        if "What to Wear Now" in joined or "Weather details" in joined:
            return
    time.sleep(0.8)


def configure_scenario(name, serial=None):
    out = adb(
        "shell", "am", "instrument", "-w",
        "-e", "class", f"{PACKAGE}.VisualFixtureProbe#configureV170Scenario",
        "-e", "v170Scenario", name,
        f"{PACKAGE}.test/androidx.test.runner.AndroidJUnitRunner",
        serial=serial
    )
    assert "OK (1 test)" in out, f"Scenario {name} failed: {out}"


def capture(name, expected_substrings, out_dir=OUT_DIR, make_preview=True, serial=None):
    time.sleep(0.8)
    texts = visible_texts(serial=serial)
    joined = " | ".join(texts)
    print(f"[{name}] visible: {texts[:18]}", flush=True)
    for exp in expected_substrings:
        assert exp.lower() in joined.lower(), f"[{name}] Missing expected text {exp!r}. Visible: {texts[:30]}"
    out_dir.mkdir(parents=True, exist_ok=True)
    png_path = out_dir / f"{name}.png"
    png_path.write_bytes(adb("exec-out", "screencap", "-p", serial=serial, binary=True))
    if make_preview:
        PREV_DIR.mkdir(parents=True, exist_ok=True)
        with Image.open(png_path) as img:
            img.thumbnail((540, 1200))
            img.save(PREV_DIR / f"{name}.webp", "WEBP", quality=85)
    sha = hashlib.sha256(png_path.read_bytes()).hexdigest()[:16]
    print(f"Saved {png_path} ({png_path.stat().st_size} bytes, sha256={sha}...)", flush=True)


def open_weather_details(serial=None):
    launch_app(serial=serial)
    assert scroll_until("Weather details", max_scrolls=4, distance=500, serial=serial), "Weather details button not found on Home"
    tap_label("Weather details", partial=False, max_scrolls=1, serial=serial)
    time.sleep(1.5)


def capture_core(serial=None):
    configure_scenario("theme_light", serial=serial)
    launch_app(serial=serial)

    # 1. Home (Lifestyle layering + polished Environmental Advisory card)
    assert scroll_until("Environmental Advisory", max_scrolls=6, distance=650, serial=serial)
    capture("v170-home-advisory", ["Lifestyle layering", "Environmental Advisory", "US AQI 137"], serial=serial)

    # 2. Weather Details Visual mode (Header + Temperature chart with Y-axis, gridlines, current indicator)
    tap_label("Environmental Advisory", partial=True, max_scrolls=2, serial=serial)
    time.sleep(1.5)
    assert scroll_header_near_top("Temperature & comfort", partial=False, max_scrolls=6, top_limit=960, serial=serial)
    capture("v170-weather-visual", ["Temperature & comfort", "Feels like"], serial=serial)

    # 3. Wind intelligence compass & sustained/gust bars
    assert scroll_header_near_top("Wind intelligence", partial=False, max_scrolls=14, top_limit=540, serial=serial)
    capture("v170-wind-compass", ["Wind intelligence", "Sustained"], serial=serial)

    # 4. Rain & snow graphical intelligence
    assert scroll_header_near_top("Rain & snow", partial=False, max_scrolls=14, top_limit=540, serial=serial)
    capture("v170-rain-snow", ["Rain & snow", "Rain chance"], serial=serial)

    # 5. Atmospheric intelligence
    assert scroll_header_near_top("Atmospheric conditions", partial=False, max_scrolls=14, top_limit=540, serial=serial)
    capture("v170-atmosphere", ["Atmospheric conditions", "Humidity"], serial=serial)

    # 6. Air quality & pollution
    assert scroll_header_near_top("Air quality & pollution", partial=False, max_scrolls=16, top_limit=540, serial=serial)
    capture("v170-air-quality", ["Air quality & pollution", "US AQI"], serial=serial)

    # 7. Environmental advisory & protective gear
    assert scroll_header_near_top("Environmental advisory & gear", partial=False, max_scrolls=16, top_limit=540, serial=serial)
    capture("v170-advisory-gear", ["Environmental advisory & gear", "Dominant:"], serial=serial)

    # 8. Sun, daylight & UV
    assert scroll_header_near_top("Sun, daylight & UV", partial=False, max_scrolls=16, top_limit=540, serial=serial)
    capture("v170-sun-uv", ["Sun, daylight & UV", "Sunrise"], serial=serial)

    # 9. Moon intelligence
    assert scroll_header_near_top("Moon intelligence", partial=False, max_scrolls=16, top_limit=540, serial=serial)
    capture("v170-moon", ["Moon intelligence", "illuminated"], serial=serial)

    # 10. Better outdoor window & Source+ pinned last
    assert scroll_header_near_top("Better outdoor window", partial=False, max_scrolls=16, top_limit=620, serial=serial)
    assert scroll_until("Source+", max_scrolls=10, distance=650, serial=serial)
    capture("v170-window-source-last", ["Source+"], serial=serial)

    # 11. Daily Lifestyle & Exposure settings with preset icons
    launch_app(serial=serial)
    tap_label("Settings", partial=False, max_scrolls=1, serial=serial)
    tap_label("Personal comfort", partial=True, max_scrolls=4, serial=serial)
    assert scroll_header_near_top("Daily Lifestyle & Exposure", partial=False, max_scrolls=16, top_limit=560, serial=serial)
    capture("v170-lifestyle-settings", ["Daily Lifestyle & Exposure", "Mostly driving"], serial=serial)


def capture_phase_b_evidence(evidence_dir, serial=None):
    evidence_dir.mkdir(parents=True, exist_ok=True)

    # A. Today's Lifestyle live override on Home
    configure_scenario("theme_light", serial=serial)
    launch_app(serial=serial)
    tap_label("Lifestyle", partial=True, max_scrolls=1, serial=serial)
    time.sleep(0.8)
    # Scroll inside dialog if needed or tap Walking commuter / Office worker
    w, h = screen_size(serial)
    adb("shell", "input", "swipe", str(w // 2), str(int(h * 0.56)), str(w // 2), str(int(h * 0.34)), "600", serial=serial)
    time.sleep(0.6)
    if not tap_label("Walking commuter", partial=False, max_scrolls=1, optional=True, serial=serial):
        tap_label("Office worker", partial=False, max_scrolls=1, serial=serial)
    tap_label("Apply today", partial=False, max_scrolls=1, serial=serial)
    time.sleep(1.0)
    capture("v170-todays-lifestyle-override", ["Lifestyle"], out_dir=evidence_dir, make_preview=False, serial=serial)

    # B. Verified PM2.5 particulate smoke -> actual conditional NIOSH N95 respirator in Gear
    configure_scenario("pm25_n95", serial=serial)
    open_weather_details(serial=serial)
    assert scroll_header_near_top("Environmental advisory & gear", partial=False, max_scrolls=22, top_limit=520, serial=serial)
    assert scroll_header_near_top("Recommended protective gear", partial=False, max_scrolls=8, top_limit=680, serial=serial)
    capture("v170-pm25-n95-gear", ["NIOSH-approved N95", "Conditional"], out_dir=evidence_dir, make_preview=False, serial=serial)

    # C. Verified Ozone smog -> Dominant Ozone, NO particulate respirator, explicit gas note
    configure_scenario("ozone_gas", serial=serial)
    open_weather_details(serial=serial)
    assert scroll_header_near_top("Environmental advisory & gear", partial=False, max_scrolls=22, top_limit=480, serial=serial)
    capture("v170-ozone-no-respirator", ["Ozone", "do NOT filter gases"], out_dir=evidence_dir, make_preview=False, serial=serial)

    # D. Dark theme Weather Details
    configure_scenario("theme_dark", serial=serial)
    open_weather_details(serial=serial)
    capture("v170-theme-dark", ["Weather details", "Temperature & comfort"], out_dir=evidence_dir, make_preview=False, serial=serial)

    # E. AMOLED theme Weather Details
    configure_scenario("theme_amoled", serial=serial)
    open_weather_details(serial=serial)
    capture("v170-theme-amoled", ["Weather details", "Temperature & comfort"], out_dir=evidence_dir, make_preview=False, serial=serial)

    # F. Compact mode (verify Source+ last)
    configure_scenario("mode_compact", serial=serial)
    open_weather_details(serial=serial)
    assert scroll_until("Source+", max_scrolls=18, distance=900, serial=serial)
    capture("v170-mode-compact", ["Source+"], out_dir=evidence_dir, make_preview=False, serial=serial)

    # G. Professional mode (full numerical fields)
    configure_scenario("mode_professional", serial=serial)
    open_weather_details(serial=serial)
    assert scroll_header_near_top("Temperature & comfort", partial=False, max_scrolls=4, top_limit=520, serial=serial)
    capture("v170-mode-professional", ["Temperature & comfort"], out_dir=evidence_dir, make_preview=False, serial=serial)

    # H. Large-font accessibility (1.35x)
    configure_scenario("theme_light", serial=serial)
    adb("shell", "settings", "put", "system", "font_scale", "1.35", serial=serial)
    time.sleep(0.8)
    try:
        open_weather_details(serial=serial)
        capture("v170-large-font", ["Weather details"], out_dir=evidence_dir, make_preview=False, serial=serial)
    finally:
        adb("shell", "settings", "put", "system", "font_scale", "1.0", serial=serial)
        time.sleep(0.6)

    # I. Genuine rendered Android Environmental Native Widget
    configure_scenario("pm25_n95", serial=serial)
    configure_scenario("render_env_widget", serial=serial)
    widget_out = evidence_dir / "v170-widget-environmental.png"
    adb("pull", f"/sdcard/Android/data/{PACKAGE}/files/v170-widget-environmental.png", str(widget_out), serial=serial)
    assert widget_out.exists() and widget_out.stat().st_size > 1000
    print(f"Saved {widget_out} ({widget_out.stat().st_size} bytes)", flush=True)


def capture_tablet(evidence_dir, serial=None):
    evidence_dir.mkdir(parents=True, exist_ok=True)
    configure_scenario("theme_light", serial=serial)
    open_weather_details(serial=serial)
    capture("v170-tablet-layout", ["Weather details", "Temperature & comfort"], out_dir=evidence_dir, make_preview=False, serial=serial)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--mode", choices=["core", "evidence", "all", "tablet"], default="core")
    parser.add_argument("--evidence-dir", default=str(ROOT / "docs/screenshots/v1.7.0"))
    parser.add_argument("--serial", default=None)
    args = parser.parse_args()
    ev_dir = Path(args.evidence_dir)
    if args.mode in ("core", "all"):
        capture_core(serial=args.serial)
    if args.mode in ("evidence", "all"):
        capture_phase_b_evidence(ev_dir, serial=args.serial)
    if args.mode == "tablet":
        capture_tablet(ev_dir, serial=args.serial)
    print(f"V1.7.0 CAPTURE ({args.mode}) COMPLETE!", flush=True)


if __name__ == "__main__":
    main()
