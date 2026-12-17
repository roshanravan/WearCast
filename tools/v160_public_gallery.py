"""Capture documentation from the public APK on a disposable Android emulator."""

import re
import subprocess
import sys
import time

from v160_hosted_visuals import APK, DEST, EXPECTED, PACKAGE, adb, digest, fixture, launch, plant, save, seed_wardrobe, tap, tree


def screen_size():
    return tuple(map(int, re.findall(rb"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1]))


def swipe(upwards=True):
    width, height = screen_size()
    start, end = (4, 2) if upwards else (2, 4)
    adb("shell", "input", "swipe", width // 2, height * start // 5, width // 2, height * end // 5, 430)


def locate(label, move=False):
    for _ in range(5 if move else 1):
        for node in tree():
            if label in (node.get("text"), node.get("content-desc")):
                return node
        if move:
            swipe()
    return None


def click(label, move=False):
    node = locate(label, move)
    if node is None:
        print(f"Could not locate {label}", flush=True)
        return False
    a, b, c, d = map(int, re.findall(r"\d+", node.get("bounds")))
    adb("shell", "input", "tap", (a + c) // 2, (b + d) // 2)
    time.sleep(.5)
    return True


def area(label):
    adb("shell", "am", "force-stop", PACKAGE)
    launch("1.6.0")
    return click("Settings") and click(label, move=True)


def recapture(name, marker):
    if locate(marker, move=True) is not None:
        save(name, marker)
    else:
        print(f"Marker not visible: {marker!r}", flush=True)


def settings():
    if area("Appearance") and click("Typography", move=True):
        save("typography", "Typography")
    if area("AI Intelligence Center") and click("AI Intelligence"):
        if click("Optional AI off"):
            save("ai-intelligence", "Routing mode")
    if area("Widgets and KWGT") and click("Open KWGT Studio", move=True):
        save("kwgt-studio", "KWGT Studio")
        if click("Formula library") and click("Builder"):
            save("kwgt-builder", "Builder")
    if area("About and updates") and click("About WearCast", move=True):
        save("support-wearcast", "Support on Ko-fi")
    adb("shell", "am", "force-stop", PACKAGE)
    launch("1.6.0")
    if click("Wardrobe") and click("SmartScan", move=True):
        save("smartscan", "SmartScan")


def notifications():
    adb("shell", "pm", "grant", PACKAGE, "android.permission.POST_NOTIFICATIONS")
    if area("Notifications"):
        recapture("smart-clothing-alerts", "Quiet hours for clothing alerts")
    if area("Notifications"):
        click("Send test notification", move=True)
    for _ in range(15):
        if b"|com.wearcast.app|61|" in adb("shell", "cmd", "notification", "list"):
            adb("shell", "cmd", "statusbar", "expand-notifications")
            time.sleep(1)
            save("wearcast-live", "WearCast Live")
            return
        time.sleep(1)
    print("WearCast Live test notification was not posted", flush=True)


def widget():
    width, height = screen_size()
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(1)
    adb("shell", "input", "swipe", width // 2, height * 3 // 5, width // 2, height * 3 // 5, 1100)
    if not click("Widgets"):
        return
    if click("Search"):
        adb("shell", "input", "text", "WearCast")
        time.sleep(1)
    if not click("WearCast", move=True):
        return
    time.sleep(1)
    def preview_nodes():
        return [n for n in tree() if n.get("resource-id", "").endswith(("/widget_cell", "/widget_preview", "/widget_preview_container"))]
    cells = preview_nodes()
    if not cells:
        swipe()
        cells = preview_nodes()
    if not cells:
        cells = [n for n in tree() if "WearCast" in (n.get("text", "") + n.get("content-desc", "")) and n.get("long-clickable") == "true"]
    if cells:
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", cells[0].get("bounds")))
        x, y = (x1 + x2) // 2, (y1 + y2) // 2
        adb("shell", "input", "tap", x, y)
        time.sleep(.8)
        if not click("Add") and not click("Add to home screen"):
            adb("shell", "input", "motionevent", "DOWN", x, y)
            time.sleep(1)
            adb("shell", "input", "motionevent", "MOVE", width // 2, height // 3)
            adb("shell", "input", "motionevent", "UP", width // 2, height // 3)
            time.sleep(1)
    else:
        click("Add") or click("Add to home screen")
        print("Widget picker diagnostics", [(n.get("resource-id"), n.get("text"), n.get("long-clickable")) for n in tree() if n.get("text") or n.get("long-clickable") == "true"], flush=True)
    if locate("Detailed Dashboard 4×4", move=True) is not None:
        click("Detailed Dashboard 4×4")
        click("Save widget", move=True) or click("Save", move=True) or click("Add widget", move=True)
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(2)
    if any(node.get("resource-id", "").endswith("/widget_text") for node in tree()):
        image = adb("exec-out", "screencap", "-p")
        if image.startswith(b"\x89PNG\r\n\x1a\n"):
            (DEST / "native-dashboard.png").write_bytes(image)
            print("Captured a rendered native launcher widget", flush=True)


def planning():
    width, height = screen_size()
    def center(label):
        for _ in range(12):
            for node in tree():
                if label.lower() in node.get("text", "").lower():
                    _, y1, _, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
                    if y2 > height * 2 // 3:
                        adb("shell", "input", "swipe", width // 2, height * 3 // 4, width // 2, height // 2, 450)
                    return True
            adb("shell", "input", "swipe", width // 2, height * 3 // 4, width // 2, height // 2, 450)
        print(f"Could not center {label}", flush=True)
        return False

    timeline = "Today's Clothing Timeline"
    if center(timeline):
        click("Show earlier periods")
        save("clothing-timeline-detail", timeline)
    adb("shell", "am", "force-stop", PACKAGE)
    launch("1.6.0")
    if click("Activities") and center("Outfit and equipment"):
        save("activity-equipment", "Outfit and equipment")
    adb("shell", "am", "force-stop", PACKAGE)
    launch("1.6.0")
    if click("Travel") and click("Add destination dates", move=True) and click("Generate checklist", move=True):
        time.sleep(2)
        for _ in range(3):
            if locate("Show unpacked only"):
                break
            swipe(False)
        if center("Show unpacked only"):
            save("packing-checklist", "Show unpacked only")


if __name__ == "__main__":
    scene = sys.argv[1]
    if digest(APK) != EXPECTED or adb("shell", "getprop", "ro.kernel.qemu").strip() != b"1":
        raise RuntimeError("Expected the verified public APK and a disposable emulator")
    for attempt in range(3):
        try:
            adb("root")
            adb("wait-for-device")
            if adb("shell", "id", "-u").strip() == b"0":
                break
        except (OSError, RuntimeError, subprocess.SubprocessError):
            if attempt == 2:
                raise
        time.sleep(4)
    if adb("shell", "id", "-u").strip() != b"0" or adb("shell", "pm", "list", "packages", "-u", PACKAGE).strip():
        raise RuntimeError("Expected a clean rooted emulator")
    DEST.mkdir()
    (DEST / "PROVENANCE.txt").write_text(
        f"Public WearCast-v1.6.0.apk SHA-256 {EXPECTED}\n"
        "Android 16 x86-64 emulator with synthetic Oslo/New York and wardrobe data.\n",
        encoding="utf-8",
    )
    adb("install", APK)
    launch("1.6.0")
    adb("shell", "am", "force-stop", PACKAGE)
    fixture()
    seed_wardrobe()
    if scene == "notifications":
        plant("shared_prefs/wearcast_live.xml", b'<map><boolean name="enabled" value="true"/><boolean name="expanded" value="true"/><boolean name="alerts" value="true"/><boolean name="alert.quiet" value="true"/></map>')
    launch("1.6.0")
    {"settings": settings, "notifications": notifications, "widget": widget, "planning": planning}[scene]()
    if not list(DEST.glob("*.png")):
        print([(n.get("text"), n.get("content-desc")) for n in tree() if n.get("text") or n.get("content-desc")], flush=True)
        raise RuntimeError(f"No {scene} screenshots met the UI verification")
