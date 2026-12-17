"""Capture settings from the signed candidate on the disposable acceptance AVD."""
import re
import time
import xml.etree.ElementTree as ET

from v162_hosted_upgrades import APK, PACKAGE, TEMP, adb, digest, launch, seed_preferences


def find(label, scroll=False):
    for _ in range(8 if scroll else 2):
        adb("shell", "uiautomator", "dump", "/sdcard/v162-gallery.xml")
        root = ET.fromstring(adb("exec-out", "cat", "/sdcard/v162-gallery.xml"))
        for item in root.iter("node"):
            if label in (item.get("text"), item.get("content-desc")):
                return item
        if scroll:
            w, h = map(int, re.findall(rb"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
            adb("shell", "input", "swipe", w//2, h*4//5, w//2, h*2//5, 440)
    raise RuntimeError("UI control unavailable: " + label)


def tap(label, scroll=False):
    node = find(label, scroll)
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
    adb("shell", "input", "tap", (x1+x2)//2, (y1+y2)//2)
    time.sleep(.6)


def save(name):
    image = adb("exec-out", "screencap", "-p")
    if not image.startswith(b"\x89PNG\r\n\x1a\n"):
        raise RuntimeError("Invalid screen capture")
    (dest / name).write_bytes(image)


adb("install", APK)
adb("shell", "am", "force-stop", PACKAGE)
seed_preferences()
launch("1.6.2")
dest = TEMP / "v162-screens"
dest.mkdir()
(dest / "PROVENANCE.txt").write_text(f"Verified signed APK SHA-256 {digest(APK)}\nAndroid 16 emulator; synthetic Oslo and New York cities.\n")
tap("Settings")
tap("Locations")
find("Delete Oslo")
save("locations.png")
tap("All settings")
tap("Backup and restore", True)
find("Export settings")
save("settings-export.png")
