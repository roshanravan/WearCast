"""Archive an untouched ADB screenshot with provenance, or verify an archive."""

import argparse
import hashlib
import json
import re
import struct
import subprocess
from datetime import datetime, timezone
from math import gcd
from pathlib import Path


PACKAGE = "com.wearcast.app"
PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"
SLUG = re.compile(r"[a-z0-9]+(?:-[a-z0-9]+)*")
APK_PATH = re.compile(r"/[A-Za-z0-9/_.~+=-]+\.apk")


def adb(args, *command):
    return subprocess.check_output([args.adb, "-s", args.serial, *command], timeout=60)


def dimensions(png):
    if png[:8] != PNG_SIGNATURE or png[8:16] != b"\x00\x00\x00\x0dIHDR":
        raise ValueError("ADB did not return a PNG screenshot")
    width, height = struct.unpack(">II", png[16:24])
    if width == 0 or height == 0 or png[-12:] != b"\x00\x00\x00\x00IEND\xae\x42\x60\x82":
        raise ValueError("The PNG header or end marker is invalid")
    return width, height


def package_provenance(args):
    dump = adb(args, "shell", "dumpsys", "package", PACKAGE).decode("utf-8", "replace")
    name = re.search(r"(?m)^\s*versionName=(\S+)\s*$", dump)
    code = re.search(r"(?m)^\s*versionCode=(\d+)\b", dump)
    if not name or not code:
        raise ValueError(f"Cannot identify the installed {PACKAGE} package")
    paths = adb(args, "shell", "pm", "path", PACKAGE).decode().splitlines()
    installed = {}
    for line in paths:
        if not line.startswith("package:"):
            continue
        path = line.removeprefix("package:")
        if not APK_PATH.fullmatch(path) or Path(path).name in installed:
            raise ValueError("Unexpected installed APK path")
        payload = adb(args, "exec-out", "cat", path)
        if not payload.startswith(b"PK\x03\x04"):
            raise ValueError(f"Cannot read installed APK bytes for {Path(path).name}")
        installed[Path(path).name] = hashlib.sha256(payload).hexdigest()
    if not installed:
        raise ValueError("No installed APK was found")
    return {"version": name[1], "version_code": int(code[1]), "installed_apks": installed}


def capture(args):
    if not SLUG.fullmatch(args.case):
        raise ValueError("Use a lower-case hyphenated case name, such as today-light-phone")
    if not re.fullmatch(r"[a-f0-9]{40}", args.commit):
        raise ValueError("Provide the full source commit SHA")
    raw = args.output / "raw-screenshots"
    image = raw / f"{args.case}.png"
    sidecar = raw / f"{args.case}.json"
    if image.exists() or sidecar.exists():
        raise ValueError(f"Capture already exists: {args.case}. Use a new case name for a retake.")

    package = package_provenance(args)
    if args.version != package["version"]:
        raise ValueError(f"Expected installed version {args.version}, found {package['version']}")
    with args.apk.open("rb") as artifact:
        build_hash = hashlib.file_digest(artifact, "sha256").hexdigest()
    if build_hash not in package["installed_apks"].values():
        raise ValueError("The supplied APK does not match an installed APK")
    android = adb(args, "shell", "getprop", "ro.build.version.release").decode().strip()
    emulator = adb(args, "shell", "getprop", "ro.kernel.qemu").decode().strip() == "1"
    displays = adb(args, "shell", "dumpsys", "SurfaceFlinger", "--display-id").decode("utf-8", "replace")
    display_ids = re.findall(r"(?m)^Display (\d+)\b", displays)
    if args.display_id is not None and args.display_id not in display_ids:
        raise ValueError("The specified display ID was not reported by SurfaceFlinger")
    if args.display_id is None and len(display_ids) > 1:
        raise ValueError("Multiple displays are active. Choose --display-id from dumpsys SurfaceFlinger --display-id.")
    display = args.display_id or (display_ids[0] if display_ids else None)
    capture_command = ["exec-out", "screencap", "-p"]
    if display:
        capture_command.extend(("-d", display))
    png = adb(args, *capture_command)
    width, height = dimensions(png)
    divisor = gcd(width, height)
    timestamp = datetime.now(timezone.utc).isoformat(timespec="seconds")
    record = {
        "filename": image.name,
        "package": PACKAGE,
        **package,
        "apk_sha256": build_hash,
        "edition": args.edition,
        "source_commit": args.commit,
        "feature": args.feature,
        "device_profile": args.device,
        "display_id": display,
        "emulator": emulator,
        "android_release": android,
        "theme": args.theme,
        "width": width,
        "height": height,
        "aspect_ratio": f"{width // divisor}:{height // divisor}",
        "capture_at": timestamp,
        "data": args.data,
        "platform": args.platform,
        "verification": "needs-visual-review",
        "png_sha256": hashlib.sha256(png).hexdigest(),
    }
    raw.mkdir(parents=True, exist_ok=True)
    with image.open("xb") as output:
        output.write(png)
    created_sidecar = False
    try:
        with sidecar.open("x", encoding="utf-8", newline="\n") as output:
            created_sidecar = True
            output.write(json.dumps(record, indent=2, ensure_ascii=False) + "\n")
    except Exception:
        if created_sidecar:
            sidecar.unlink(missing_ok=True)
        image.unlink()
        raise
    print(image)


def verify(args):
    raw = args.output / "raw-screenshots"
    images = {item.stem for item in raw.glob("*.png")}
    metadata = {item.stem for item in raw.glob("*.json")}
    if not images or images != metadata:
        raise ValueError("Raw PNGs and individual provenance files must form nonempty matching sets")
    records = []
    for case in sorted(images):
        row = json.loads((raw / f"{case}.json").read_text(encoding="utf-8"))
        png = (raw / f"{case}.png").read_bytes()
        width, height = dimensions(png)
        divisor = gcd(width, height)
        if row["filename"] != f"{case}.png" or row["png_sha256"] != hashlib.sha256(png).hexdigest() or (
            row["width"], row["height"], row["aspect_ratio"]
        ) != (width, height, f"{width // divisor}:{height // divisor}"):
            raise ValueError(f"Capture does not match its provenance: {case}")
        if args.approved_only and row["verification"] != "visually-verified":
            raise ValueError(f"Capture is still awaiting visual review: {case}")
        records.append(row)
    if args.manifest:
        args.manifest.write_text(json.dumps(records, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"Verified {len(records)} original captures against their provenance")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    screen = commands.add_parser("capture")
    screen.add_argument("--adb", default="adb")
    screen.add_argument("--serial", required=True)
    screen.add_argument("--output", type=Path, required=True)
    screen.add_argument("--apk", type=Path, required=True)
    screen.add_argument("--commit", required=True)
    screen.add_argument("--version", required=True)
    screen.add_argument("--edition", choices=("github", "foss", "samsung", "play"), required=True)
    screen.add_argument("--case", required=True)
    screen.add_argument("--feature", required=True)
    screen.add_argument("--device", required=True)
    screen.add_argument("--display-id")
    screen.add_argument("--theme", required=True)
    screen.add_argument("--data", required=True)
    screen.add_argument("--platform", default="documentation")
    check = commands.add_parser("verify")
    check.add_argument("--output", type=Path, required=True)
    check.add_argument("--approved-only", action="store_true")
    check.add_argument("--manifest", type=Path)
    args = parser.parse_args()
    try:
        (capture if args.command == "capture" else verify)(args)
    except (ValueError, OSError, KeyError, struct.error, subprocess.SubprocessError) as failure:
        parser.exit(2, f"Capture check failed: {failure}\n")


if __name__ == "__main__":
    main()
