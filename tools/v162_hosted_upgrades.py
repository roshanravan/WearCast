"""Verify the frozen production candidate and test synthetic data on an isolated CI AVD."""

import hashlib
import json
import os
import re
import sqlite3
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

PACKAGE = "com.wearcast.app"
FINGERPRINT = "478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb"
BASELINES = {
    "1.0.0": "43e4aae2a886afdffe96c5329a4d206c7a4484308a4802763b1b3beb12da3411",
    "1.0.1": "a63388f498ded8502a45d2e08829707cd9a932aa849eef9eafd4d9eae854b6b9",
    "1.3.0": "a156b53b19c07d32881efa8493e8e06890c9f4c5ce7ecf381facf2267943e952",
    "1.3.1": "bbe21c7814cc98fbe8e8927833e683c368ed202c0c43f68439cc6d70d353c9ab",
    "1.4.0": "96cde403cb7496aa07c9707a253442e01d863579b12e6d35d9b33ed6bb03a4fd",
    "1.5.0": "e7e60a4a3b9116f781e697379ed3523a6fd18547258d752f33904293cd396135",
    "1.6.0": "03f2690218847e9758621efccd7816bc422481087a54a3701712307c9dcd579e",
    "1.6.1": "447cd60770cca3a1be5c80d49476c9ccaa0f04273f5a901bca08eff9fd3a9eb2",
}
TEMP = Path(os.environ["RUNNER_TEMP"])
SDK = Path(os.environ["ANDROID_HOME"])
TOOLS = SDK / "build-tools/35.0.0"
CANDIDATE_VERSION = os.environ.get("WEARCAST_CANDIDATE_VERSION", "1.6.2")
CANDIDATE_CODE = int(os.environ.get("WEARCAST_CANDIDATE_CODE", "14"))
if (CANDIDATE_VERSION, CANDIDATE_CODE) in (("1.6.3", 15), ("1.6.4", 16), ("1.6.5", 17), ("1.6.6", 18), ("1.6.7", 19), ("1.6.8", 20), ("1.7.0", 21)):
    BASELINES["1.6.2"] = "8492b3a6ecb10098bc8c4c7fc18b12c09ace4b51b28208fdbc6fe624d558af23"
    if CANDIDATE_VERSION in ("1.6.4","1.6.5","1.6.6","1.6.7","1.6.8","1.7.0"):
        BASELINES["1.6.3"] = "da4d5e65b56366646d7626a2fe49a198ead41f93fcc3e0da2a24c6f00af7ac0e"
    if CANDIDATE_VERSION in ("1.6.5", "1.6.6", "1.6.7", "1.6.8", "1.7.0"):
        BASELINES["1.6.4"] = "b31d45a64be3d5b899354b9cb7fa42e04330c6dfb374cda6b26dbb7b6086d8b7"
    if CANDIDATE_VERSION in ("1.6.6", "1.6.7", "1.6.8", "1.7.0"):
        BASELINES["1.6.5"] = "502707a92bd6db1b5c6ffd7bf88eb212a4853aa629845e2e37eb8b07b3aafbac"
    if CANDIDATE_VERSION in ("1.6.7", "1.6.8", "1.7.0"):
        BASELINES["1.6.6"] = "837b199f29147363a768286b74f7998e18460a01be2cb93d0e9296f41f611ee0"
    if CANDIDATE_VERSION in ("1.6.8", "1.7.0"):
        BASELINES["1.6.7"] = "69d726f2dab595f90f23388ec1300d6d7075130160c912a299b11a31a503f2c1"
    if CANDIDATE_VERSION == "1.7.0":
        BASELINES["1.6.8"] = "8db62f3040dd619d3d0921f625d67cb1cab7569a0059e7cbf48b5e51717c59f6"
elif (CANDIDATE_VERSION, CANDIDATE_CODE) != ("1.6.2", 14):
    raise RuntimeError("Unknown acceptance candidate")
ONLY_BASELINE = os.environ.get("WEARCAST_ONLY_BASELINE")
if ONLY_BASELINE is not None and ONLY_BASELINE not in BASELINES:
    raise RuntimeError("Unknown selected baseline")
APK = TEMP / f"WearCast-v{CANDIDATE_VERSION}.apk"
PREFS = "shared_prefs/MainActivity.xml"
PRIVATE = f"/data/user/0/{PACKAGE}"
CITIES = [
    {"name": "Oslo", "lat": 59.9139, "lon": 10.7522},
    {"name": "New York", "lat": 40.7128, "lon": -74.006},
]


def output(*args):
    return subprocess.check_output(list(map(str, args)), timeout=120)


def adb(*args):
    return output(SDK / "platform-tools/adb", "-s", f"emulator-{os.environ.get('EMULATOR_PORT', '5554')}", *args)


def digest(path):
    with path.open("rb") as data:
        return hashlib.file_digest(data, "sha256").hexdigest()


def baseline(version):
    return TEMP / f"WearCast-v{version}.apk"


def verify(apk, version, code):
    signature = output(TOOLS / "apksigner", "verify", "--verbose", "--print-certs", apk).decode()
    expected = (
        f"Signer #1 certificate SHA-256 digest: {FINGERPRINT}",
        "Number of signers: 1",
        "Verified using v2 scheme (APK Signature Scheme v2): true",
    )
    if not all(line in signature.splitlines() for line in expected):
        raise RuntimeError(f"Unexpected signing identity or scheme for {version}")
    metadata = output(TOOLS / "aapt", "dump", "badging", apk).decode()
    prefix = f"package: name='{PACKAGE}' versionCode='{code}' versionName='{version}'"
    if not metadata.startswith(prefix):
        raise RuntimeError(f"Unexpected package identity for {version}")
    return signature


def prepare():
    signature = verify(APK, CANDIDATE_VERSION, CANDIDATE_CODE)
    output(TOOLS / "zipalign", "-c", "-P", "16", "4", APK)
    native = output(sys.executable, "tools/verify_native_alignment.py", APK).decode()
    for code, (version, expected) in enumerate(BASELINES.items(), start=5):
        if ONLY_BASELINE and version != ONLY_BASELINE:
            continue
        path = baseline(version)
        url = f"https://github.com/roshanravan/WearCast/releases/download/v{version}/{path.name}"
        output("curl", "--fail", "--silent", "--show-error", "--location", "--retry", "2", "--output", path, url)
        if digest(path) != expected:
            raise RuntimeError(f"Published baseline digest changed: {version}")
        verify(path, version, code if code <= 10 else code + 1)
    report = (
        f"Frozen application revision {os.environ['FROZEN_REVISION']}\n"
        f"Signed APK SHA-256 {digest(APK)}\n"
        f"com.wearcast.app {CANDIDATE_VERSION} ({CANDIDATE_CODE})\n"
        f"16 KiB ZIP alignment and {1 if ONLY_BASELINE else len(BASELINES)} public baseline identities verified.\n"
        f"{signature}\n{native}"
    )
    print(report, flush=True)
    (TEMP / f"v{CANDIDATE_VERSION.replace('.', '')}-verification.txt").write_text(report, encoding="utf-8")


def launch(version):
    launch_result = adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/.MainActivity").decode()
    package = adb("shell", "dumpsys", "package", PACKAGE).decode()
    stamp = re.search(r"firstInstallTime=(.+)", package)
    if "Status: ok" not in launch_result or not stamp or not re.search(rf"^\s*versionName={re.escape(version)}\s*$", package, re.M):
        raise RuntimeError(f"WearCast {version} did not install and launch as expected")
    return stamp.group(1).strip()


def plant(relative, contents):
    local = TEMP / "v162-emulator-fixture"
    local.write_bytes(contents)
    remote = "/data/local/tmp/v162-fixture"
    adb("push", local, remote)
    adb("shell", f'set -e; dest={PRIVATE}/{relative}; dir=$(dirname "$dest"); '
        f'owner=$(stat -c %u:%g {PRIVATE}); mkdir -p "$dir"; cp {remote} "$dest"; '
        'chown "$owner" "$dir" "$dest"; chmod 660 "$dest"; restorecon -R "$dir"; rm ' + remote)
    local.unlink()


def seed_preferences(version=None):
    fixture = ET.Element("map")
    for key, value in {
        "places": json.dumps(CITIES), "mode": "city", "savedCity": "Oslo", "defaultCity": "Oslo",
        "lat": "59.9139", "lon": "10.7522", "defaultPlace": "599139:107522", "activePlace": "599139:107522",
    }.items():
        ET.SubElement(fixture, "string", name=key).text = value
    ET.SubElement(fixture, "boolean", name="fahrenheit", value="false")
    if version in ("1.6.5", "1.6.6", "1.6.7", "1.6.8"):
        for key, value in {"style1.default": ("full,men,strict_matching,aesthetic-dark_academia,prefercolor-navy,convenience-machine_washable" if version in ("1.6.7", "1.6.8") else "full,women,style_evening"), "theme": "amoled", "home.mode": "Custom", "widget:123:layout": "HIKING", "widget:123:location": "599139:107522"}.items():
            ET.SubElement(fixture, "string", name=key).text = value
    if version in ("1.6.6", "1.6.7", "1.6.8"):
        ET.SubElement(fixture, "boolean", name="home.weatherSnapshot", value="true")
        ET.SubElement(fixture, "boolean", name="weatherAdvanced:599139:107522", value="true")
        ET.SubElement(fixture, "string", name="home.weatherFields").text = "wind_kmh|uv"
    plant(PREFS, ET.tostring(fixture, encoding="utf-8", xml_declaration=True))


def verify_preferences(version=None):
    prefs = {item.attrib["name"]: item for item in ET.fromstring(adb("exec-out", "cat", f"{PRIVATE}/{PREFS}"))}
    cities = json.loads(prefs["places"].text)
    if {city["name"] for city in cities} != {"Oslo", "New York"} or prefs["fahrenheit"].get("value") != "false":
        raise RuntimeError("Synthetic cities or Celsius preference did not survive upgrade")
    if any(prefs[key].text != "599139:107522" for key in ("activePlace", "defaultPlace")):
        raise RuntimeError("Synthetic active/default city did not survive upgrade")
    if version in ("1.6.5", "1.6.6", "1.6.7", "1.6.8"):
        expected = {"style1.default": ("full,men,strict_matching,aesthetic-dark_academia,prefercolor-navy,convenience-machine_washable" if version in ("1.6.7", "1.6.8") else "full,women,style_evening"), "theme": "amoled", "home.mode": "Custom", "widget:123:layout": "HIKING", "widget:123:location": "599139:107522"}
        if any(prefs.get(key) is None or prefs[key].text != value for key, value in expected.items()):
            raise RuntimeError("Style, appearance or widget preferences changed after upgrade")
    if version in ("1.6.6", "1.6.7", "1.6.8"):
        if prefs["home.weatherSnapshot"].get("value") != "true" or prefs["weatherAdvanced:599139:107522"].get("value") != "true" or prefs["home.weatherFields"].text != "wind_kmh|uv":
            raise RuntimeError("Advanced weather settings changed after v1.6.6 upgrade")


def seed_wardrobe():
    path = TEMP / "v162-fixture-wardrobe.db"
    path.unlink(missing_ok=True)
    with sqlite3.connect(path) as db:
        db.executescript("""
            PRAGMA user_version=3;
            CREATE TABLE profile (id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL);
            CREATE TABLE garment (id TEXT PRIMARY KEY NOT NULL, profile_id TEXT NOT NULL REFERENCES profile(id),
                catalog_id TEXT, name TEXT, category TEXT, availability TEXT, favorite INTEGER, quantity INTEGER, fields TEXT);
            CREATE TABLE saved_outfit (id TEXT PRIMARY KEY NOT NULL, profile_id TEXT NOT NULL REFERENCES profile(id), name TEXT);
            CREATE TABLE outfit_garment (outfit_id TEXT REFERENCES saved_outfit(id), garment_id TEXT REFERENCES garment(id),
                PRIMARY KEY(outfit_id, garment_id));
            CREATE TABLE garment_photo (id TEXT PRIMARY KEY NOT NULL, garment_id TEXT REFERENCES garment(id), kind TEXT, jpeg BLOB);
            INSERT INTO profile VALUES ('default', 'Synthetic wardrobe');
            INSERT INTO garment VALUES ('28bf9b6e-6721-4680-8095-09ac89a1cafa', 'default', NULL,
                'Synthetic shell', 'OUTER', 'READY', 1, 2, '{}');
            INSERT INTO saved_outfit VALUES ('9f889766-4cc0-4e39-9357-f131d905e701', 'default', 'Synthetic outfit');
            INSERT INTO outfit_garment VALUES ('9f889766-4cc0-4e39-9357-f131d905e701', '28bf9b6e-6721-4680-8095-09ac89a1cafa');
        """)
    adb("shell", "rm", "-f", f"{PRIVATE}/databases/wardrobe.db-wal", f"{PRIVATE}/databases/wardrobe.db-shm")
    plant("databases/wardrobe.db", path.read_bytes())
    path.unlink()


def wardrobe():
    path = TEMP / "v162-read-wardrobe.db"
    path.write_bytes(adb("exec-out", "cat", f"{PRIVATE}/databases/wardrobe.db"))
    try:
        with sqlite3.connect(path) as db:
            return [db.execute(f"SELECT * FROM {table} ORDER BY 1").fetchall()
                    for table in ("profile", "garment", "saved_outfit", "outfit_garment")]
    finally:
        path.unlink()


def test():
    if adb("shell", "getprop", "ro.kernel.qemu").strip() != b"1":
        raise RuntimeError("This harness requires an isolated CI emulator")
    adb("root")
    adb("wait-for-device")
    if adb("shell", "id", "-u").strip() != b"0" or adb("shell", "pm", "list", "packages", "-u", PACKAGE).strip():
        raise RuntimeError("The disposable emulator must be rooted and have no WearCast package")
    system = adb("shell", "pidof", "system_server").strip()
    if not system or adb("shell", "getconf", "PAGE_SIZE").strip() != b"16384":
        raise RuntimeError("A running 16 KiB emulator is required")
    adb("shell", "svc", "power", "stayon", "true")
    adb("shell", "wm", "dismiss-keyguard")
    if b"Status: ok" not in adb("shell", "am", "start", "-W", "-a", "android.settings.SETTINGS"):
        raise RuntimeError("Settings preflight failed")
    for i in range(3):
        path = f"/sdcard/wearcast-preflight-{i}.xml"
        adb("shell", "uiautomator", "dump", path)
        if b'package="com.android.settings"' not in adb("shell", "cat", path):
            raise RuntimeError("Settings hierarchy unavailable")
        if adb("shell", "pidof", "system_server").strip() != system:
            raise RuntimeError("Android restarted during preflight")
    print("16 KiB Settings and UiAutomation preflight passed", flush=True)
    adb("install", APK)
    launch(CANDIDATE_VERSION)
    print("Fresh signed install and launch: PASS", flush=True)
    adb("uninstall", PACKAGE)
    for version in BASELINES:
        if ONLY_BASELINE and version != ONLY_BASELINE:
            continue
        adb("install", baseline(version))
        first_install = launch(version)
        adb("shell", "am", "force-stop", PACKAGE)
        seed_preferences(version)
        before = None
        if version in ("1.5.0", "1.6.0", "1.6.1", "1.6.2", "1.6.3", "1.6.4", "1.6.5", "1.6.6", "1.6.7", "1.6.8"):
            seed_wardrobe()
            before = wardrobe()
        adb("install", "-r", APK)
        if launch(CANDIDATE_VERSION) != first_install:
            raise RuntimeError(f"Install timestamp changed for upgrade from {version}")
        adb("shell", "am", "force-stop", PACKAGE)
        verify_preferences(version)
        if before is not None and wardrobe() != before:
            raise RuntimeError("Synthetic wardrobe or outfit rows changed after the upgrade")
        if adb("shell", "pidof", "system_server").strip() != system:
            raise RuntimeError("Android system_server restarted during the upgrade matrix")
        print(f"{version} to {CANDIDATE_VERSION}: PASS (install, launch, cities, Celsius"
              f"{', wardrobe and outfit rows' if before is not None else ''})", flush=True)
        adb("uninstall", PACKAGE)


if __name__ == "__main__":
    {"prepare": prepare, "test": test}[sys.argv[1]]()
