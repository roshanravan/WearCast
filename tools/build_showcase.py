"""Build the static WearCast showcase from versioned evidence and live app sources."""

import html
import json
import xml.etree.ElementTree as ET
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


# Each device entry references an existing gallery preview and its original provenance.
HERO_GROUPS = (
    ("Core Intelligence", (
        ("v170-home-advisory", "Personalized clothing", "See which layers to wear now and what to carry."),
        ("v170-weather-visual", "Graphical Weather Details", "Compare actual and apparent temperatures over time."),
        ("v170-air-quality", "Environmental Intelligence", "Read separate US and European AQI scales."))),
    ("Personalization & Lifestyle", (
        ("comfort", "Personal comfort", "Choose your clothing preferences and coverage."),
        ("v170-lifestyle-settings", "Daily Lifestyle & Exposure", "Account for commutes, indoor climate and time outside."),
        ("v167-vibe", "Today’s Vibe", "Try a mood or style for the day."))),
    ("Professional Weather Intelligence", (
        ("v170-wind-compass", "Wind intelligence", "Read wind direction, sustained speeds and gusts."),
        ("v170-rain-snow", "Rain and snow", "Compare precipitation likelihood with expected totals."),
        ("v170-air-quality", "Pollutant intelligence", "See which pollutant drives the reported index."))),
    ("Outdoor & Environmental Protection", (
        ("v170-sun-uv", "Sun and daylight", "Track solar elevation, daylight and twilight."),
        ("v170-window-source-last", "Better Outdoor Window", "Compare forecast hazards before choosing an activity window."),
        ("v170-pm25-n95-gear", "Protective equipment", "See conditional adult N95 guidance in a synthetic PM2.5 case."))),
    ("Wardrobe & SmartScan", (
        ("wardrobe", "Personal wardrobe", "Organize garments, favorites and saved outfits."),
        ("smartscan", "SmartScan", "Import a garment image or read a label."),
        ("what-to-wear-now", "Outfit recommendations", "See suggested layers for your forecast."))),
    ("Widgets & Customization", (
        ("native-dashboard", "Native Android widgets", "See cached advice from your home screen."),
        ("kwgt-builder", "KWGT Formula Builder", "Combine weather and clothing fields for a city slot."),
        ("typography", "Appearance and typography", "Adjust how WearCast looks and reads."))),
)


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
    for key, title in [
        ("v170-pm25-n95-gear", "Verified PM2.5: conditional adult N95 guidance"),
        ("v170-ozone-no-respirator", "Verified ozone: particulate respirators do not filter gases"),
    ]:
        original = f"docs/screenshots/v1.7.0/website-evidence/{key}.png"
        preview = f"docs/screenshots/v1.7.0/website-evidence/{key}.webp"
        if (ROOT / original).is_file():
            add(original, preview, title, "v1.7.0 build 21 · API 35 emulator · synthetic fixture",
                "Protective equipment")
    if (ROOT / "docs/screenshots/v1.7.1/v171-ai-provider-github.png").is_file():
        add("docs/screenshots/v1.7.1/v171-ai-provider-github.png",
            "docs/screenshots/v1.7.1/readme-previews/v171-ai-provider-github.webp",
            "Direct AI Provider API Key Links (v1.7.1)",
            "v1.7.1 build 22 · API 36 emulator · GitHub debug",
            "Settings")
    latest_categories = {
        "v170-home-advisory": "Home and clothing", "v170-lifestyle-settings": "Lifestyle and exposure",
        "v170-air-quality": "Environmental intelligence", "v170-advisory-gear": "Protective equipment",
        "v170-sun-uv": "Sun and Moon", "v170-moon": "Sun and Moon",
        "v170-window-source-last": "Outdoor activities",
        "v171-ai-provider-github": "Settings",
    }
    for shot in shots:
        shot["latest"] = shot["version"].startswith("v1.7.0") or shot["version"].startswith("v1.7.1")
        if shot["latest"]:
            shot["category"] = latest_categories.get(Path(shot["original"]).stem,
                                                   shot["category"] if shot["category"] == "Protective equipment" else "Weather Details")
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
    catalog = json.loads((ROOT / "app/src/main/assets/catalog.json").read_text(encoding="utf-8"))
    catalog_items = catalog["items"]
    reference = catalog["style_reference"]
    style = (base / "StyleIntelligence.kt").read_text(encoding="utf-8")
    mood_block = style.split("internal val moodLooks = linkedMapOf(", 1)[1].split("internal val convenienceLabels", 1)[0]
    lifestyle = (base / "LifestyleIntelligence.kt").read_text(encoding="utf-8").split("enum class LifestylePreset", 1)[1].split("enum class", 1)[0]
    gradle = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
    stats = dict(version=re.search(r'versionName = "([^"]+)"', gradle)[1],
                 build=int(re.search(r'versionCode = (\d+)', gradle)[1]),
                 catalog=len(catalog_items), families=len({row["refinement"]["family"] for row in catalog_items}),
                 fabrics=len(reference["fabrics"]), aesthetics=len(reference["aesthetics"]),
                 moods=len(re.findall(r'"[a-z_]+" to setOf', mood_block)), palettes=len(reference["palettes"]),
                 lifestyles=len(re.findall(r'^    [A-Z_]+\("', lifestyle, re.M)),
                 sources=len(weather), activities=len(activities), widgets=len(widgets),
                 variables=len(formulas), templates=len(templates))
    examples = []
    for filename, release in [("V1.7.0_PRACTICAL_EXAMPLES.md", "1.7.0"), ("V1.6.8_PERSONALIZATION_EXAMPLES.md", "1.6.8")]:
        document = (ROOT / "docs" / filename).read_text(encoding="utf-8")
        for line in document.splitlines():
            if not line.startswith("| ") or line.startswith(("| ---", "| Scenario")):
                continue
            cells = [cell.strip().replace("**", "").replace("*", "").replace(chr(96), "") for cell in line.strip("|").split("|")]
            expected = 5 if release == "1.7.0" else 3
            assert len(cells) == expected, line
            examples.append(dict(cells=cells, guide=filename, release=release))
    content = dict(stats=stats, examples=examples, shots=shots, formulas=formulas, templates=templates, unitPairs=unit_pairs, digests=digests, weather=weather,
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
    shots_by_name = {Path(shot["preview"]).stem: shot for shot in shots}
    hero = [dict(title=title, screens=[
        dict(shots_by_name[key], title=label, description=description, preview="assets/hero-previews/" + Path(shots_by_name[key]["preview"]).with_suffix(".webp").name)
        for key, label, description in devices
    ]) for title, devices in HERO_GROUPS]
    assert all((destination / shot["preview"]).is_file() for group in hero for shot in group["screens"])
    content["hero"] = hero

    index = destination / "index.html"
    page = index.read_text(encoding="utf-8")
    android = "{http://schemas.android.com/apk/res/android}"
    drawable = ROOT / "app/src/main/res/drawable"
    for icon in ("shirt", "car", "wind", "air", "gear", "sun", "hike", "settings", "pack", "moon"):
        vector = ET.parse(drawable / f"wc_{icon}.xml").getroot()
        paths = []
        for path in vector.findall("path"):
            data = html.escape(path.attrib[android + "pathData"], quote=True)
            paths.append(f'<path d="{data}"/>')
        svg = '<svg class="feature-icon" width="24" height="24" viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.55" stroke-linecap="round" stroke-linejoin="round">' + "".join(paths) + "</svg>"
        page = page.replace(f"<!-- icon:{icon} -->", svg)
    gear_shots = [shot for shot in shots if "/website-evidence/" in shot["original"]]
    gear_panels = "".join(
        f'<figure><a href="https://github.com/roshanravan/WearCast/blob/main/{shot["original"]}">'
        f'<img src="{shot["preview"]}" alt="{html.escape(shot["title"], quote=True)} in WearCast" '
        f'width="154" height="342" loading="lazy" decoding="async"></a>'
        f'<figcaption>{html.escape(shot["title"])} · synthetic weather fixture</figcaption></figure>'
        for shot in gear_shots)
    page = page.replace("<!-- protective screenshots -->",
                        f'<div class="weather-panels gear-evidence">{gear_panels}</div>' if gear_panels else "")
    first = hero[0]
    cards = []
    for slot, shot in zip(("left", "center", "right"), first["screens"]):
        label, description = html.escape(shot["title"]), html.escape(shot["description"])
        priority = ' fetchpriority="high"' if slot == "center" else ''
        cards.append(f'<figure class="hero-phone" data-slot="{slot}">'
                     f'<a class="hero-frame" href="https://github.com/roshanravan/WearCast/blob/main/{shot["original"]}" aria-label="Enlarge {label}">'
                     f'<span class="hero-screen"><img src="{shot["preview"]}" alt=""{priority}><img alt=""></span></a>'
                     f'<figcaption><strong>{label}</strong><span>{description}</span></figcaption></figure>')
    page = page.replace("<!-- hero phones -->", "".join(cards))
    version = stats["version"]
    release_base = f"https://github.com/roshanravan/WearCast/releases/download/v{version}/"
    page = page.replace('id="apk" href="https://github.com/roshanravan/WearCast/releases/latest"',
                        f'id="apk" href="{release_base}WearCast-v{version}.apk"')
    page = page.replace('id="checksum" href="https://github.com/roshanravan/WearCast/releases/latest"',
                        f'id="checksum" href="{release_base}SHA256SUMS.txt"')
    page = page.replace('id="notes" href="https://github.com/roshanravan/WearCast/releases/latest"',
                        f'id="notes" href="https://github.com/roshanravan/WearCast/releases/tag/v{version}"')
    page = page.replace('Latest stable release on GitHub', f'v{version} · Build {stats["build"]} · Stable')
    index.write_text(page, encoding="utf-8")
    (destination / "showcase.json").write_text(json.dumps(content, ensure_ascii=False), encoding="utf-8")
    print(f"Built {len(shots)} verified asset paths and {len(formulas)} registry-backed formulas")


if __name__ == "__main__":
    build(Path(sys.argv[1]))
