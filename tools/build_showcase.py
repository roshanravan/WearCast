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
    archival = [
        ('docs/screenshots/v1.5/public-apk/raw-screenshots/public-today-foldable-inner.png', 'archive-foldable.webp', 'Foldable inner display', 'v1.5.0 public APK · emulator archive', 'Foldables and tablets'),
        ('docs/screenshots/v1.5/public-apk/raw-screenshots/github-public-tablet-wardrobe.png', 'archive-tablet.webp', 'Tablet wardrobe', 'v1.5.0 public APK · emulator archive', 'Foldables and tablets'),
        ('docs/screenshots/v1.5/development/raw-screenshots/weather-comparison.png', 'archive-forecast.webp', 'Forecast source comparison', 'v1.5.0 development archive', 'Weather'),
        ('docs/screenshots/v1.5/development/raw-screenshots/kwgt-381-tablet-launcher.png', 'archive-kwgt.webp', 'KWGT 3.81 launcher rendering', 'v1.5 development · receiver archive', 'Widgets and notifications'),
    ]
    for original, name, title, version, category in archival:
        assert (ROOT / original).is_file() and (assets / name).is_file()
        shots.append(dict(original=original, preview=f'assets/{name}', title=title, version=version, category=category))
    release_evidence = "docs/development/experience-personalization/evidence"
    for file, label in (("home", "Home dashboard"), ("setup", "First-time setup"),
                        ("studio", "Notification Studio"), ("wide", "Wide-screen layout")):
        original = f"{release_evidence}/{file}.png"
        add(original, original, label, "v1.6.1 development evidence", "Personalization")

    for key, title in [("comfort", "Personal comfort and clothing choices"), ("regions", "Advanced body-area coverage")]:
        original = f"docs/screenshots/v1.6.5/{key}.png"
        add(original, original, title, "v1.6.5 · API 36 emulator · GitHub debug", "Settings")

    for key, title in [("weather-snapshot", "Optional Weather Snapshot"), ("weather-details", "Advanced Weather Details"), ("weather-wind-values", "Wind heading and measurements"), ("weather-kwgt-advanced", "Advanced KWGT pressure formula")]:
        original = f"docs/screenshots/v1.6.6/{key}.png"
        preview = f"docs/screenshots/v1.6.6/readme-previews/{key}.webp"
        if (ROOT / original).is_file() and (ROOT / preview).is_file():
            add(original, preview, title, "v1.6.6 · API 36 emulator · frozen GitHub debug", "Widgets and notifications" if "kwgt" in key else "Weather")
    for key, title in [("v167-matching", "Strict clothing matching"), ("v167-style", "Aesthetics and color preferences"), ("v167-vibe", "Today’s Vibe")]:
        original = f"docs/screenshots/v1.6.7/{key}.png"
        preview = f"docs/screenshots/v1.6.7/readme-previews/{key}.webp"
        add(original, preview, title, "v1.6.7 · API 36 emulator · frozen GitHub debug", "Settings" if key != "v167-vibe" else "Today")
    for key, title, category in [
        ("v170-home-advisory", "Lifestyle layering & Environmental Advisory", "Today"),
        ("v170-weather-visual", "Graphical Weather Details (Visual mode)", "Weather"),
        ("v170-wind-compass", "Wind compass & hourly dual charts", "Weather"),
        ("v170-rain-snow", "Rain & snow probability bars", "Weather"),
        ("v170-atmosphere", "Atmospheric rings, pressure & cloud layers", "Weather"),
        ("v170-air-quality", "Separate US & European AQI scales", "Weather"),
        ("v170-advisory-gear", "Environmental Advisory & local audiences", "Weather"),
        ("v170-sun-uv", "Dynamic Solar Arc & 24h daylight timeline", "Weather"),
        ("v170-moon", "Geometric Moon phase disc & 8-phase strip", "Weather"),
        ("v170-window-source-last", "Better Outdoor Window heatmap & Source+ last", "Weather"),
        ("v170-lifestyle-settings", "Daily Lifestyle & Exposure presets with icons", "Settings"),
    ]:
        original = f"docs/screenshots/v1.7.0/{key}.png"
        preview = f"docs/screenshots/v1.7.0/readme-previews/{key}.webp"
        add(original, preview, title, "v1.7.0 · API 35 emulator · synthetic fixture", category)
    base = ROOT / "app/src/main/java/com/wearcast/app"
    bridge = (base / "KustomBridge.kt").read_text(encoding="utf-8")
    registry = re.search(r"private val kustomFields = listOf\((.*?)\)", bridge, re.S)
    names = re.findall(r'"([a-z_]+)"', registry[1])
    assert "temp_c" in names and len(names) == len(set(names))
    studio = (base / "KustomFormulaStudio.kt").read_text(encoding="utf-8")
    field_labels = dict(re.findall(r'"([a-z_]+)" to "([^"]+)"', studio))
    formulas = [dict(name=name, label=field_labels.get(name, name.replace("_", " ").capitalize())) for name in names]
    detail_source = (base / "WeatherDetailRegistry.kt").read_text(encoding="utf-8")
    scalar_source = detail_source.split("internal val weatherDetailFields =", 1)[1].split(") + forecastDetailFields", 1)[0]
    details = re.findall(r'WeatherDetailField\("([a-z_0-9]+)", "([^"]+)", "([^"]*)", "([^"]+)"\)', scalar_source)
    assert len({key for key, *_ in details}) == len(details) and not set(names).intersection(key for key, *_ in details)
    formulas.extend(dict(name=key, label=label, unit=unit, category=group) for key, label, unit, group in details)
    for prefix, section, bounds in [("h", "indexedHourlyFields", range(1, 25)), ("d", "indexedDailyFields", range(7))]:
        block = detail_source.split("private val " + section + " =", 1)[1].split("private ", 1)[0]
        columns = re.findall(r'WeatherDetailField\("([a-z_0-9]+)", "([^"]+)", "([^"]*)", "([^"]+)"\)', block)
        for index in bounds:
            formulas.extend(dict(name=f"{prefix}{index:02}_{key}", label=f"{prefix.upper()}{index:02} {label}", unit=unit, category=group) for key, label, unit, group in columns)
    assert len(formulas) - 24 - 14 - 24 <= 350
    templates = [dict(name=name, size=size, description=description, keys=keys.split()) for name, size, description, keys in
                 re.findall(r'template\("([^"]+)", "([^"]+)", "([^"]+)",\s*"([^"]+)"\)', studio)]
    assert all(set(template["keys"]).issubset({field["name"] for field in formulas}) for template in templates)
    for count, name in [(2, "Two-city weather comparison"), (3, "Three-city weather comparison")]:
        assert name in studio
        templates.append(dict(name=name, size=f"4 × {count}", description="Configure city slots before sharing.", keys=[],
                              fixedFields=[dict(slot=slot, key=key) for slot in range(1, count+1) for key in ("city", "temp_c")]))
    assert "Personal wardrobe favorites" in studio
    templates.append(dict(name="Personal wardrobe favorites", size="4 × 2", description="Separate explicit wardrobe sharing consent.", keys=[],
                          fixedFields=[dict(namespace="wearcast_wardrobe", key="favorites")]))
    unit_block = studio.split("internal val unitPairs = mapOf(", 1)[1].split(")", 1)[0]
    unit_pairs = dict(re.findall(r'"([a-z_0-9]+)" to "([a-z_0-9]+)"', unit_block))
    digests = {}
    for record in (ROOT / "docs").glob("V*_ACCEPTED_APK_SHA256.txt"):
        version = re.fullmatch(r"V(\d+\.\d+\.\d+)_ACCEPTED_APK_SHA256.txt", record.name)
        digest = record.read_text(encoding="utf-8").strip()
        if version and re.fullmatch(r"[0-9a-f]{64}", digest):
            digests["v" + version[1]] = digest
    weather_source = (base / "WeatherProviders.kt").read_text(encoding="utf-8")
    models = re.findall(r'model\("[^"]+", "([^"]+)", "[^"]+"(?:, "([^"]+)")?\)', weather_source)
    weather = [("Automatic · Best Match", "Global • Open-Meteo"),
               ("NOAA/NWS", "Direct • eligible US and territory grids")]
    weather.extend((name, scope or "Global • Open-Meteo") for name, scope in models)
    app = (base / "ActivityPlanning.kt").read_text(encoding="utf-8").split("enum class Exertion")[0]
    activities = [re.findall(r'"([^"]+)"', row) for row in re.findall(r'\b[A-Z_]+\(([^)]*)\)', app)]
    activities = [row for row in activities if row]
    ai_source = (ROOT / "app/src/cloud/java/com/wearcast/app/WardrobeAiProvider.kt").read_text(encoding="utf-8")
    ai_block = ai_source.split("internal enum class WardrobeAiProvider", 1)[1].split("fun available", 1)[0]
    providers = re.findall(r'^    [A-Z]+\("([^"]+)",', ai_block, re.M)
    layout = (base / "WidgetConfiguration.kt").read_text(encoding="utf-8").split("enum class WidgetLayout",1)[1].split("data class",1)[0]
    widgets = re.findall(r'\b[A-Z_]+\("([^"]+)", "([^"]+)"\)', layout)
    assert len(weather) == 10 and len(activities) == 13 and len(providers) == 10 and len(widgets) >= 9
    content = dict(shots=shots, formulas=formulas, templates=templates, unitPairs=unit_pairs, digests=digests, weather=weather,
                   activities=activities, ai=providers, widgets=widgets,
                   guides=[
                      ("Lifestyle & Environmental Intelligence (v1.7.0)", "LIFESTYLE_ENVIRONMENTAL_INTELLIGENCE.md"),
                      ("v1.7.0 engine-verified examples", "V1.7.0_PRACTICAL_EXAMPLES.md"),
                      ("v1.7.0 scientific traceability matrix", "V1.7.0_TRACEABILITY_MATRIX.md"),
                      ("Personal Clothing & Style Intelligence", "PERSONAL_CLOTHING_INTELLIGENCE.md"), ("Practical clothing personalization examples", "V1.6.8_PERSONALIZATION_EXAMPLES.md"), ("Personal Style & Comfort", "PERSONAL_STYLE.md"), ("Install and update", "GETTING_STARTED.md"), ("First setup and appearance", "SETTINGS.md"),
                      ("Advanced Weather Intelligence", "ADVANCED_WEATHER.md"), ("Forecast sources", "WEATHER_INTELLIGENCE.md"), ("Wardrobe and SmartScan", "WARDROBE_USER_GUIDE.md"),
                      ("SmartScan 2.0 guide", "SMARTSCAN_2_USER_GUIDE.md"),
                      ("AI setup and privacy", "PRIVACY_AND_AI.md"), ("Activities and equipment", "activities/README.md"),
                      ("Travel and examples", "SCENARIOS.md"), ("Clothing and notifications", "V1.6.0_USER_GUIDE.md"),
                      ("Native widgets", "WIDGET_GUIDE.md"), ("KWGT setup and formulas", "KUSTOM_INTEGRATION_GUIDE.md"),
                      ("Settings export and Locations", "V1.6.2_SETTINGS.md"), ("FAQ and troubleshooting", "FAQ.md"),
                      ("Secure settings backup and restore", "SECURE_SETTINGS_BACKUP.md"),
                      ("Feature coverage and evidence", "WEBSITE_FEATURE_COVERAGE.md")])
    (destination / "showcase.json").write_text(json.dumps(content, ensure_ascii=False), encoding="utf-8")
    print(f"Built {len(shots)} verified asset paths and {len(formulas)} registry-backed formulas")


if __name__ == "__main__":
    build(Path(sys.argv[1]))
