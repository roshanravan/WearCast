"""Capture and verify targeted v1.7.0 Lifestyle & Environmental Intelligence screens on an isolated Android emulator."""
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


def adb(*args, binary=False):
    res = subprocess.run([ADB, *args], capture_output=True, check=True)
    return res.stdout if binary else res.stdout.decode("utf-8", errors="replace")


def dump_nodes(onscreen_only=True):
    adb("shell", "uiautomator", "dump", "/data/local/tmp/ui.xml")
    xml_text = adb("exec-out", "cat", "/data/local/tmp/ui.xml")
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
            if onscreen_only and not (y2 > y1 and 80 <= cy <= 2200 and x2 > x1):
                continue
        else:
            cx, cy = 0, 0
        nodes.append((text, desc, cx, cy, bounds))
    return nodes


def visible_texts():
    return [t or d for t, d, *_ in dump_nodes() if t or d]


def swipe_down(distance=1000):
    y2 = max(350, 1750 - distance)
    adb("shell", "input", "swipe", "540", "1750", "540", str(y2), "350")
    time.sleep(0.8)


def scroll_until(target, max_scrolls=14, distance=950):
    for _ in range(max_scrolls + 1):
        joined = " | ".join(visible_texts()).lower()
        if target.lower() in joined:
            return True
        swipe_down(distance)
    return False


def tap_label(target, partial=False, max_scrolls=8, optional=False):
    for _ in range(max_scrolls + 1):
        for text, desc, cx, cy, _ in dump_nodes():
            for candidate in (text, desc):
                if not candidate:
                    continue
                hit = target.lower() in candidate.lower() if partial else target.lower() == candidate.lower()
                if hit and cx > 0 and cy > 0:
                    adb("shell", "input", "tap", str(cx), str(cy))
                    time.sleep(1.0)
                    return True
        swipe_down(900)
    if optional:
        return False
    raise AssertionError(f"Could not find UI element matching {target!r}. Visible: {visible_texts()[:20]}")


def capture(name, expected_substrings):
    time.sleep(0.8)
    texts = visible_texts()
    joined = " | ".join(texts)
    print(f"[{name}] visible: {texts[:18]}", flush=True)
    for exp in expected_substrings:
        assert exp.lower() in joined.lower(), f"[{name}] Missing expected text {exp!r}. Visible: {texts[:30]}"
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    PREV_DIR.mkdir(parents=True, exist_ok=True)
    png_path = OUT_DIR / f"{name}.png"
    png_path.write_bytes(adb("exec-out", "screencap", "-p", binary=True))
    with Image.open(png_path) as img:
        img.thumbnail((540, 1200))
        img.save(PREV_DIR / f"{name}.webp", "WEBP", quality=85)
    print(f"Saved {png_path} ({png_path.stat().st_size} bytes)", flush=True)


def main():
    adb("shell", "am", "force-stop", PACKAGE)
    time.sleep(0.4)
    adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/.MainActivity")
    time.sleep(2.0)

    # 1. Home (scrolled slightly so Lifestyle layering card and Environmental Advisory are visible together)
    assert scroll_until("Environmental Advisory", max_scrolls=4, distance=500), "Environmental Advisory not found on Home"
    capture("v170-home-advisory", ["Driving context", "Environmental Advisory", "US AQI 137"])

    # 2. Tap Environmental Advisory card -> opens Weather Details directly!
    tap_label("Environmental Advisory", partial=True, max_scrolls=1)
    time.sleep(1.5)
    capture("v170-weather-visual", ["Weather details", "Temperature & comfort"])

    # 3. Scroll to Wind intelligence compass
    assert scroll_until("Wind intelligence", max_scrolls=5, distance=800), "Wind intelligence not found"
    swipe_down(350)
    capture("v170-wind-compass", ["Wind intelligence"])

    # 4. Scroll to Air quality & Environmental Advisory & Protective Gear
    assert scroll_until("Air quality & pollution", max_scrolls=10, distance=900), "Air quality not found"
    swipe_down(300)
    capture("v170-air-quality", ["Air quality & pollution", "US AQI"])

    assert scroll_until("Environmental advisory & gear", max_scrolls=8, distance=850), "Advisory section not found"
    swipe_down(350)
    capture("v170-advisory-gear", ["Environmental advisory & gear"])

    # 5. Scroll to Sun/UV, Moon, Better Outdoor Window & Source+ pinned last
    assert scroll_until("Sun, daylight & UV", max_scrolls=8, distance=900), "Sun & UV not found"
    swipe_down(350)
    capture("v170-sun-uv", ["Sun, daylight & UV"])

    assert scroll_until("Better outdoor window", max_scrolls=10, distance=900), "Better outdoor window not found"
    assert scroll_until("Source+", max_scrolls=8, distance=900), "Source+ not found at bottom"
    capture("v170-window-source-last", ["Source+"])

    # 6. Open Personal Comfort -> Daily Lifestyle & Exposure settings
    adb("shell", "am", "force-stop", PACKAGE)
    time.sleep(0.4)
    adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/.MainActivity")
    time.sleep(1.5)
    tap_label("Settings", partial=False, max_scrolls=1)
    tap_label("Personal comfort", partial=True, max_scrolls=4)
    assert scroll_until("Daily Lifestyle & Exposure", max_scrolls=8, distance=800), "Daily Lifestyle & Exposure not found"
    swipe_down(300)
    capture("v170-lifestyle-settings", ["Daily Lifestyle & Exposure", "Mostly driving"])

    print("ALL 7 TARGETED v1.7.0 CAPTURES VERIFIED!", flush=True)


if __name__ == "__main__":
    main()
