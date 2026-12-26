"""Exercise public WearCast and Obtainium update discovery on a disposable emulator."""
import hashlib
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path


SDK = Path(os.environ["ANDROID_HOME"])
TEMP = Path(os.environ["RUNNER_TEMP"])
ADB = SDK / "platform-tools/adb"
SERIAL = f"emulator-{os.environ.get('EMULATOR_PORT', '5554')}"
PACKAGE = "com.wearcast.app"
OBTAINIUM = "dev.imranr.obtainium"
TARGET = os.environ.get("WEARCAST_DISCOVERY_VERSION", "1.6.5")
BASELINES = {
    "1.7.0": ("1.6.8", "8db62f3040dd619d3d0921f625d67cb1cab7569a0059e7cbf48b5e51717c59f6"),
    "1.6.8": ("1.6.7", "69d726f2dab595f90f23388ec1300d6d7075130160c912a299b11a31a503f2c1"),
    "1.6.7": ("1.6.6", "837b199f29147363a768286b74f7998e18460a01be2cb93d0e9296f41f611ee0"),
    "1.6.3": ("1.6.2", "8492b3a6ecb10098bc8c4c7fc18b12c09ace4b51b28208fdbc6fe624d558af23"),
    "1.6.4": ("1.6.3", "da4d5e65b56366646d7626a2fe49a198ead41f93fcc3e0da2a24c6f00af7ac0e"),
    "1.6.6": ("1.6.5", "502707a92bd6db1b5c6ffd7bf88eb212a4853aa629845e2e37eb8b07b3aafbac"),
    "1.6.5": ("1.6.4", "b31d45a64be3d5b899354b9cb7fa42e04330c6dfb374cda6b26dbb7b6086d8b7"),
}


def adb(*args):
    return subprocess.check_output([str(ADB), "-s", SERIAL, *map(str, args)], timeout=90)


def download(url, path, expected):
    subprocess.run(["curl", "--fail", "--silent", "--show-error", "--location", "--output", str(path), url], check=True, timeout=120)
    if hashlib.sha256(path.read_bytes()).hexdigest() != expected:
        raise RuntimeError(f"Checksum mismatch: {path.name}")


def nodes(package=None):
    path = "/data/local/tmp/wearcast-public-discovery.xml"
    adb("shell", "rm", "-f", path)
    adb("shell", "uiautomator", "dump", path)
    return [n for n in ET.fromstring(adb("exec-out", "cat", path)).iter("node") if package is None or n.get("package") == package]


def labels(package):
    return [value for n in nodes(package) for value in (n.get("text", ""), n.get("content-desc", "")) if value]


def tap(n):
    x, y, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
    adb("shell", "input", "tap", (x + x2) // 2, (y + y2) // 2)
    time.sleep(0.6)


def click(package, label, scroll=False, partial=False, optional=False):
    w, h = map(int, re.findall(rb"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
    for _ in range(8 if scroll else 3):
        try:
            visible = nodes(package)
        except (subprocess.SubprocessError, ET.ParseError):
            time.sleep(1)
            continue
        for n in visible:
            if any((label.lower() in v.lower() if partial else label.lower() == v.lower()) for v in (n.get("text", ""), n.get("content-desc", ""))):
                tap(n)
                return True
        if scroll:
            adb("shell", "input", "swipe", w // 2, h * 4 // 5, w // 2, h * 2 // 5, 450)
        time.sleep(0.5)
    if not optional:
        raise RuntimeError(f"Expected control unavailable: {label}")
    return False


def await_labels(package, predicate):
    observed = set()
    w, h = map(int, re.findall(rb"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
    for _ in range(15):
        try:
            observed.update(labels(package))
        except (subprocess.SubprocessError, ET.ParseError):
            continue
        if predicate(observed):
            return observed
        adb("shell", "input", "swipe", w // 2, h * 3 // 4, w // 2, h // 3, 500)
        time.sleep(2)
    safe_status = sorted(t for t in observed if re.search(r"GitHub|[Uu]pdate|[Ll]atest|1\.6\.[234567]|[Cc]onnection|[Nn]etwork|[Ee]rror|[Ff]ailed", t) and len(t) < 200)
    raise RuntimeError(f"Expected {package} update discovery unavailable; observed {safe_status}")


def main():
    version, digest = BASELINES[TARGET]
    baseline = TEMP / f"WearCast-v{version}.apk"
    download(f"https://github.com/roshanravan/WearCast/releases/download/v{version}/{baseline.name}", baseline, digest)
    obtainium = TEMP / "Obtainium-v1.7.5.apk"
    download("https://github.com/ImranR98/Obtainium/releases/download/v1.7.5/app-x86_64-release.apk", obtainium,
             "0a50495e1797067dd1a84b1aaf2aae5bf369d35f16f9301d8820b6667da79525")
    adb("shell", "am", "start", "-W", "-a", "android.settings.SETTINGS")
    adb("shell", "uiautomator", "dump", "/data/local/tmp/wearcast-health.xml")
    adb("install", baseline)
    failures = []
    if "--obtainium-only" not in sys.argv:
        adb("shell", "am", "start", "-W", "-n", PACKAGE + "/.MainActivity")
        click(PACKAGE, "Skip", optional=True)
        click(PACKAGE, "Settings")
        click(PACKAGE, "About and updates", scroll=True)
        click(PACKAGE, "App updates")
        click(PACKAGE, "Check for updates now")
        try:
            await_labels(PACKAGE, lambda texts: "A stable update is available." in texts and any(TARGET in t for t in texts))
            print(f"Official WearCast v{version} discovered v{TARGET} in the app updater.", flush=True)
        except Exception as error:
            failures.append(str(error))
            print(f"WearCast discovery: {error}", flush=True)
    if "--wearcast-only" in sys.argv:
        if failures:
            raise RuntimeError("; ".join(failures))
        return
    adb("install", obtainium)
    adb("shell", "am", "start", "-W", "-n", OBTAINIUM + "/.MainActivity")
    time.sleep(8)
    permission_packages = {"com.android.permissioncontroller", "com.google.android.permissioncontroller", "com.android.packageinstaller"}
    for n in nodes():
        if n.get("package") in permission_packages and n.get("text") in {"Don't allow", "Deny", "Not now"}:
            tap(n)
            break
    print("Obtainium launch packages:", sorted({n.get("package", "") for n in nodes()}), flush=True)
    click(OBTAINIUM, "Okay", optional=True)
    adb("shell", "am", "start", "-W", "-a", "android.intent.action.VIEW", "-d",
        "obtainium://add/https://github.com/roshanravan/WearCast", "-p", OBTAINIUM)
    time.sleep(8)
    click(OBTAINIUM, "Okay", optional=True)
    try:
        print("Obtainium initial controls:", labels(OBTAINIUM), flush=True)
        click(OBTAINIUM, "Add", scroll=True, optional=True)
        click(OBTAINIUM, "Okay", optional=True)
        click(OBTAINIUM, "Add", scroll=True, optional=True)
        click(OBTAINIUM, "WearCast", partial=True, optional=True)
        await_labels(OBTAINIUM, lambda texts: any(f"v{TARGET}" in t and ("Latest" in t or ".apk" in t) for t in texts) and any(PACKAGE in t for t in texts))
        print(f"Obtainium detected the stable WearCast v{TARGET} asset for com.wearcast.app.", flush=True)
    except Exception as error:
        failures.append(str(error))
        print(f"Obtainium discovery: {error}", flush=True)
        print("Foreground hierarchy packages:", sorted({n.get("package", "") for n in nodes()}), flush=True)
        log = adb("logcat", "-d", "-s", "AndroidRuntime:E", "flutter:E").decode(errors="replace")
        for line in log.splitlines():
            if "FATAL EXCEPTION" in line or "Process: dev.imranr.obtainium" in line or "Unhandled Exception" in line:
                print(line[:300], flush=True)
    if failures:
        raise RuntimeError("; ".join(failures))


if __name__ == "__main__":
    main()
