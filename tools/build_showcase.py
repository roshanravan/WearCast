"""Build the static WearCast showcase from versioned evidence and live app sources."""

import json
import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
GALLERY = "docs/screenshots/v1.6.0"
CATEGORIES = {
    "Today": ["what-to-wear-now", "clothing-timeline-detail", "activity-equipment"],
    "Wardrobe and travel": ["wardrobe", "smartscan", "ai-intelligence", "travel", "packing-checklist"],
    "Widgets and notifications": ["native-dashboard", "wearcast-live", "smart-clothing-alerts", "kwgt-studio", "kwgt-builder"],
    "Appearance": ["today", "today-dark", "today-amoled", "today-dynamic", "typography"],
    "Settings": ["settings", "support-wearcast"],
}


def build(destination):
    shutil.copytree(ROOT / "site", destination, dirs_exist_ok=True)
    assets = destination / "assets"
    source = (ROOT / "README.md").read_text(encoding="utf-8")
    pattern = rf'href="({GALLERY}/[^"]+\.png)"><img src="({GALLERY}/readme-previews/([^"]+)\.webp)"[^>]+alt="([^"]+)"'
    old = {key: (original, preview, title) for original, preview, key, title in re.findall(pattern, source)}
    shots = []

    def add(original, preview, title, version, category):
        assert (ROOT / original).is_file(), original
        filename = Path(preview).name
        shutil.copyfile(ROOT / preview, assets / filename)
        shots.append(dict(original=original, preview=f"assets/{filename}", title=title,
                          version=version, category=category))

    current = (
        ("locations", "Redesigned saved cities", "Settings"),
        ("settings-export", "Settings export", "Settings"),
        ("plan-your-day", "Plan Your Day and layer changes", "Today"),
        ("floating", "Floating navigation", "Navigation"),
        ("classic", "Classic navigation", "Navigation"),
        ("three-dot", "Three-dot navigation", "Navigation"),
    )
    for name, title, category in current:
        original = f"docs/screenshots/v1.6.2/public-apk/{name}.png"
        preview = f"docs/screenshots/v1.6.2/readme-previews/{name}.webp"
        if (ROOT / preview).is_file():
            add(original, preview, title, "v1.6.2 production-signed APK", category)
    for category, keys in CATEGORIES.items():
        for key in keys:
            add(*old[key], "v1.6.0 production-signed APK", category)
    release_evidence = "docs/development/experience-personalization/evidence"
    for file, label in (("home", "Home dashboard"), ("setup", "First-time setup"),
                        ("studio", "Notification Studio"), ("wide", "Wide-screen layout")):
        original = f"{release_evidence}/{file}.png"
        add(original, original, label, "v1.6.1 development evidence", "Personalization")

    base = ROOT / "app/src/main/java/com/wearcast/app"
    bridge = (base / "KustomBridge.kt").read_text(encoding="utf-8")
    registry = re.search(r"private val kustomFields = listOf\((.*?)\)", bridge, re.S)
    names = re.findall(r'"([a-z_]+)"', registry[1])
    assert "temp_c" in names and len(names) == len(set(names))
    studio = (base / "KustomFormulaStudio.kt").read_text(encoding="utf-8")
    field_labels = dict(re.findall(r'"([a-z_]+)" to "([^"]+)"', studio))
    formulas = [dict(name=name, label=field_labels.get(name, name.replace("_", " ").capitalize())) for name in names]
    digests = {}
    for record in (ROOT / "docs").glob("V*_ACCEPTED_APK_SHA256.txt"):
        version = re.fullmatch(r"V(\d+\.\d+\.\d+)_ACCEPTED_APK_SHA256.txt", record.name)
        digest = record.read_text(encoding="utf-8").strip()
        if version and re.fullmatch(r"[0-9a-f]{64}", digest):
            digests["v" + version[1]] = digest
    content = dict(shots=shots, formulas=formulas, digests=digests)
    (destination / "showcase.json").write_text(json.dumps(content, ensure_ascii=False), encoding="utf-8")
    print(f"Built {len(shots)} verified asset paths and {len(formulas)} registry-backed formulas")


if __name__ == "__main__":
    build(Path(sys.argv[1]))
