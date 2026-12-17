"""Exercise WearCast cold starts and packing on an isolated Android emulator."""

import argparse
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = "com.wearcast.app"
ACTIVITY = f"{PACKAGE}/.MainActivity"
DUMP = "/sdcard/wearcast-stability.xml"


def run(args):
    def adb(*command):
        return subprocess.check_output(
            [args.adb, "-s", args.serial, *command], text=True, encoding="utf-8",
            errors="replace", timeout=55,
        ).strip()

    def resumed():
        activities = adb("shell", "dumpsys", "activity", "activities")
        return any("topResumedActivity" in line and ACTIVITY in line for line in activities.splitlines())

    def crash_records():
        output = adb("logcat", "-b", "crash", "-d", "-s", "AndroidRuntime:E")
        return {
            line for line in output.splitlines()
            if re.search(r"Process: com\.wearcast\.app, PID: \d+", line)
        }

    def nodes():
        for _ in range(3):
            if "dumped to" in adb("shell", "uiautomator", "dump", DUMP):
                return list(ET.fromstring(adb("shell", "cat", DUMP)).iter("node"))
            time.sleep(0.5)
        raise RuntimeError("The emulator did not return an accessibility hierarchy")

    def bounds(node):
        return tuple(map(int, re.findall(r"\d+", node.get("bounds", ""))))

    def tap(label):
        for _ in range(4):
            hierarchy = nodes()
            for node in hierarchy:
                if node.get("text") == label and node.get("bounds"):
                    left, top, right, bottom = bounds(node)
                    adb("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))
                    time.sleep(0.7)
                    return
        visible = [node.get("text") for node in hierarchy if node.get("text")]
        raise RuntimeError(f"Missing control {label!r}. Visible labels: {visible[:30]}")

    def pack():
        tap("Travel")
        tap("City · New York")
        tap("New York")
        tap("Add destination dates")
        tap("City · New York")
        tap("Oslo")
        tap("Add destination dates")
        for _ in range(4):
            hierarchy = nodes()
            if any(node.get("text") == "Generate checklist" for node in hierarchy):
                break
            scroll = next((node for node in hierarchy if node.get("class") == "android.widget.ScrollView"
                           and node.get("scrollable") == "true"), None)
            if scroll is None:
                raise RuntimeError("The travel packing dialog has no visible scroll container")
            left, top, right, bottom = bounds(scroll)
            x = str((left + right) // 2)
            height = bottom - top
            adb("shell", "input", "swipe", x, str(top + height * 4 // 5), x, str(top + height // 5), "350")
        tap("Generate checklist")
        for _ in range(4):
            text = [node.get("text", "") for node in nodes()]
            if all(any(line.startswith(f"{city} · ") and "forecast" in line.lower() for line in text)
                   for city in ("New York", "Oslo")):
                return
        raise RuntimeError(f"The generated checklist lacks two-city forecast coverage. Visible labels: {text[:30]}")

    if adb("shell", "getprop", "ro.kernel.qemu") != "1":
        raise RuntimeError("Select an emulator with an isolated synthetic WearCast fixture")
    pages = adb("shell", "getconf", "PAGE_SIZE")
    print(f"{args.serial}: {adb('shell', 'getprop', 'ro.build.fingerprint')}, page bytes={pages}", flush=True)
    if args.require_16k and pages != "16384":
        raise RuntimeError("Expected a 16 KiB emulator")
    system_server = adb("shell", "pidof", "system_server")
    if not system_server:
        raise RuntimeError("Android system_server is unavailable")
    existing = crash_records()
    for attempt in range(1, args.launches + 1):
        adb("shell", "am", "force-stop", PACKAGE)
        # Wait for the previous process and its resumed window to leave before starting a new cold launch.
        for _ in range(10):
            if not adb("shell", f"pidof {PACKAGE} || true") and not resumed():
                break
            time.sleep(0.25)
        else:
            raise RuntimeError(f"WearCast did not stop before cold launch {attempt}")
        if adb("shell", "pidof", "system_server") != system_server:
            raise RuntimeError(f"Android system_server restarted before cold launch {attempt}")
        adb("shell", "am", "start", "-W", "-n", ACTIVITY)
        if not resumed():
            raise RuntimeError(f"Launch {attempt} did not resume WearCast")
        if attempt <= args.packing:
            pack()
        time.sleep(1)
        if adb("shell", "pidof", "system_server") != system_server:
            raise RuntimeError(f"Android system_server restarted during cold launch {attempt}")
        if not resumed() or crash_records() - existing:
            raise RuntimeError(f"Process or foreground failure during launch {attempt}")
        print(f"Launch {attempt} passed" + (" with two-city packing" if attempt <= args.packing else ""), flush=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", default="adb")
    parser.add_argument("--serial", required=True)
    parser.add_argument("--launches", type=int, default=8)
    parser.add_argument("--packing", type=int, default=2)
    parser.add_argument("--require-16k", action="store_true")
    arguments = parser.parse_args()
    if not 0 <= arguments.packing <= arguments.launches or arguments.launches < 1:
        parser.error("Packing attempts must fit within a positive number of launches")
    run(arguments)
