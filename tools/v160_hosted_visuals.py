"""Capture the exact production-signed candidate on a disposable CI emulator."""

import json
import re
import time
import xml.etree.ElementTree as ET
from datetime import datetime, timedelta
from pathlib import Path
from zoneinfo import ZoneInfo

from v160_hosted_upgrades import APK, CITIES, PACKAGE, PREFS, TEMP, adb, digest, launch, plant, seed_wardrobe

EXPECTED = "03f2690218847e9758621efccd7816bc422481087a54a3701712307c9dcd579e"
DEST = TEMP / "v160-screens"


def fixture(theme="light", dynamic=False):
    zone = ZoneInfo("Europe/Oslo")
    now = datetime.now(zone)
    start = now.replace(hour=0, minute=0, second=0, microsecond=0)
    hours = [start + timedelta(hours=index) for index in range(168)]
    size = len(hours)
    weather = {
        "timezone": str(zone), "wc_source": "best", "wc_issued": now.isoformat(),
        "current": {"temperature_2m": 12, "apparent_temperature": 9, "wind_speed_10m": 14, "weather_code": 3},
        "hourly": {
            "time": [hour.replace(tzinfo=None).isoformat(timespec="minutes") for hour in hours],
            "epoch_time": [int(hour.timestamp()) for hour in hours],
            "temperature_2m": [12 if hour.hour < 11 else 17 for hour in hours],
            "apparent_temperature": [9 if hour.hour < 11 else 15 for hour in hours],
            "weather_code": [61 if hour.hour in range(14, 18) else 3 for hour in hours],
            "precipitation_probability": [80 if hour.hour in range(14, 18) else 5 for hour in hours],
            "wind_speed_10m": [14] * size, "wind_gusts_10m": [19] * size,
            "is_day": [int(7 <= hour.hour < 19) for hour in hours],
        },
    }
    prefs = ET.Element("map")
    key = "weather:599139:107522:source:best"
    for name, value in {
        "places": json.dumps(CITIES), "mode": "city", "theme": theme, "displayMode": "DETAILED",
        "defaultPlace": "599139:107522", "activePlace": "599139:107522", key: json.dumps(weather),
    }.items():
        ET.SubElement(prefs, "string", name=name).text = value
    ET.SubElement(prefs, "long", name=f"{key}:updated", value=str(int(now.timestamp() * 1000)))
    ET.SubElement(prefs, "boolean", name="fahrenheit", value="false")
    ET.SubElement(prefs, "boolean", name="dynamic", value=str(dynamic).lower())
    plant(PREFS, ET.tostring(prefs, encoding="utf-8", xml_declaration=True))


def tree():
    adb("shell", "uiautomator", "dump", "/sdcard/v160-visual.xml")
    return list(ET.fromstring(adb("exec-out", "cat", "/sdcard/v160-visual.xml")).iter("node"))


def save(name, marker):
    nodes = tree()
    if not any(marker in node.get("text", "") for node in nodes):
        print(f"Skipped {name}: expected UI label {marker!r} was not visible", flush=True)
        return
    png = adb("exec-out", "screencap", "-p")
    if not png.startswith(b"\x89PNG\r\n\x1a\n"):
        raise RuntimeError("Screen capture is not PNG data")
    (DEST / f"{name}.png").write_bytes(png)
    print(f"Captured {name} from signed APK {EXPECTED}", flush=True)


def tap(label):
    for node in tree():
        if node.get("text") == label:
            x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds", "")))
            adb("shell", "input", "tap", (x1 + x2) // 2, (y1 + y2) // 2)
            time.sleep(0.6)
            return True
    return False


def find_by_scrolling(marker):
    width, height = map(int, re.findall(rb"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
    for _ in range(6):
        if any(marker in node.get("text", "") for node in tree()):
            return True
        adb("shell", "input", "swipe", width // 2, height * 4 // 5, width // 2, height * 2 // 5, 460)
    return False


if __name__ == "__main__":
    if digest(APK) != EXPECTED:
        raise RuntimeError("The screenshot APK differs from the signed upgrade-tested candidate")
    if adb("shell", "getprop", "ro.kernel.qemu").strip() != b"1":
        raise RuntimeError("The screenshots require a disposable emulator")
    adb("root")
    adb("wait-for-device")
    if adb("shell", "id", "-u").strip() != b"0" or adb("shell", "pm", "list", "packages", "-u", PACKAGE).strip():
        raise RuntimeError("Expected a clean rooted emulator")
    DEST.mkdir()
    (DEST / "PROVENANCE.txt").write_text(
        f"Frozen revision 8791e62a45be7b0c5f0d156fbdc31805eb11dae9\nSigned APK SHA-256 {EXPECTED}\n"
        "Android emulator, synthetic Oslo and New York locations and wardrobe.\n", encoding="utf-8"
    )
    adb("install", APK)
    launch("1.6.0")
    adb("shell", "am", "force-stop", PACKAGE)
    fixture()
    seed_wardrobe()
    launch("1.6.0")
    save("today", "Oslo")
    if find_by_scrolling("Activity · Everyday"):
        save("what-to-wear-now", "Activity · Everyday")
    if find_by_scrolling("Today's Clothing Timeline"):
        save("clothing-timeline", "Today's Clothing Timeline")
    for name, label, marker in (
        ("activities", "Activities", "Activity ·"), ("wardrobe", "Wardrobe", "SmartScan"),
        ("travel", "Travel", "Trip name"), ("settings", "Settings", "Search settings"),
    ):
        if tap(label):
            save(name, marker)
    for theme, dynamic in (("dark", False), ("amoled", False), ("system", False), ("light", True)):
        adb("shell", "am", "force-stop", PACKAGE)
        fixture(theme, dynamic)
        launch("1.6.0")
        save("today-dynamic" if dynamic else f"today-{theme}", "Oslo")
    adb("shell", "am", "force-stop", PACKAGE)
    fixture()
    plant("shared_prefs/wearcast_live.xml", b'<map><boolean name="enabled" value="true"/><boolean name="expanded" value="true"/></map>')
    adb("shell", "pm", "grant", PACKAGE, "android.permission.POST_NOTIFICATIONS")
    launch("1.6.0")
    for _ in range(12):
        if b"wearcast_live" in adb("shell", "dumpsys", "notification"):
            break
        time.sleep(1)
    adb("shell", "cmd", "statusbar", "expand-notifications")
    save("wearcast-live", "WearCast Live")
    if not list(DEST.glob("*.png")):
        raise RuntimeError("No verified screen captures were produced")
