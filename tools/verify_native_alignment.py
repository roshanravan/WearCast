"""Verify 16 KiB ELF load alignment in an Android APK's 64-bit libraries."""

import argparse
import struct
import zipfile


PAGE_SIZE = 16_384
ABIS = ("arm64-v8a", "x86_64")


def verify_library(name, payload):
    if not payload.startswith(b"\x7fELF\x02\x01") or len(payload) < 64:
        raise ValueError(f"{name}: expected a 64-bit little-endian ELF header")
    table = struct.unpack_from("<Q", payload, 32)[0]
    entry_size, count = struct.unpack_from("<HH", payload, 54)
    if entry_size != 56 or table + entry_size * count > len(payload):
        raise ValueError(f"{name}: invalid ELF program-header table")
    loads = []
    for index in range(count):
        kind, _, offset, address, _, _, _, align = struct.unpack_from(
            "<IIQQQQQQ", payload, table + index * entry_size
        )
        if kind == 1:
            if align < PAGE_SIZE or align & (align - 1) or (offset - address) % PAGE_SIZE:
                raise ValueError(f"{name}: incompatible PT_LOAD segment at offset {offset:#x}")
            loads.append(align)
    if not loads:
        raise ValueError(f"{name}: no PT_LOAD segments")
    print(f"{name}: {len(loads)} load segments, minimum alignment {min(loads)} bytes")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk")
    args = parser.parse_args()
    try:
        with zipfile.ZipFile(args.apk) as apk:
            for abi in ABIS:
                libraries = [entry for entry in apk.infolist()
                             if entry.filename.startswith(f"lib/{abi}/") and entry.filename.endswith(".so")]
                if not libraries:
                    raise ValueError(f"No {abi} shared libraries found")
                for library in libraries:
                    verify_library(library.filename, apk.read(library))
    except (OSError, ValueError, zipfile.BadZipFile) as failure:
        parser.exit(1, f"Native alignment verification failed: {failure}\n")


if __name__ == "__main__":
    main()
