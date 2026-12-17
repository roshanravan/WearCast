"""Check public stable release metadata, single APK and externally pinned SHA-256."""
import argparse
import hashlib
import json
import re
import urllib.request

REPO = "roshanravan/WearCast"
RELEASES = f"https://github.com/{REPO}/releases"


def require(condition, message):
    if not condition:
        raise ValueError(message)


def verify(tag, expected):
    require(re.fullmatch(r"v\d+\.\d+\.\d+", tag), "Expected stable version tag")
    require(re.fullmatch(r"[a-f0-9]{64}", expected), "Invalid expected digest")
    with urllib.request.urlopen(f"https://api.github.com/repos/{REPO}/releases/latest", timeout=30) as response:
        data = json.load(response)
    require(data["tag_name"] == tag and not data["draft"] and not data["prerelease"]
            and data["html_url"] == f"{RELEASES}/tag/{tag}" and data["published_at"], "Unexpected latest release")
    apk = f"WearCast-{tag}.apk"
    assets = data["assets"]
    require([a["name"] for a in assets if a["name"].lower().endswith(".apk")] == [apk],
            "Expected one APK for automatic selection")

    def download(name, limit):
        asset, = [a for a in assets if a["name"] == name]
        url = f"{RELEASES}/download/{tag}/{name}"
        require(asset["browser_download_url"] == url and asset["state"] == "uploaded"
                and 0 < asset["size"] <= limit, f"Unexpected asset metadata for {name}")
        with urllib.request.urlopen(url, timeout=90) as response:
            content = response.read(limit + 1)
        require(len(content) == asset["size"], f"Size mismatch for {name}")
        return content

    sums = download("SHA256SUMS.txt", 16384).decode("ascii")
    require(sums.split() == [expected, apk], "Published checksum differs from accepted APK")
    require(hashlib.sha256(download(apk, 100 * 1024 * 1024)).hexdigest() == expected, "APK digest mismatch")
    print(f"Verified latest release metadata, public downloads and SHA-256 for {apk}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("tag")
    parser.add_argument("sha256")
    args = parser.parse_args()
    verify(args.tag, args.sha256)
