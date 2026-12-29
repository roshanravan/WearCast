<p align="center"><img src="docs/icon.svg" width="120" alt="WearCast icon"></p>

# WearCast

**Know the weather. Dress accordingly.**

Smart Weather, Clothing & Outdoor Activity Advisor for Android, created by **Farshid Roshanravan**.

[![Build](https://github.com/roshanravan/WearCast/actions/workflows/build.yml/badge.svg)](https://github.com/roshanravan/WearCast/actions/workflows/build.yml)
[![Latest release](https://img.shields.io/github/v/release/roshanravan/WearCast)](https://github.com/roshanravan/WearCast/releases/latest)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Support development on Ko-fi](https://img.shields.io/badge/Support%20development-Ko--fi-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/roshanravan)

WearCast turns weather forecasts into practical clothing advice using a local rule-based engine. Choose among Open-Meteo models and eligible NOAA/NWS forecasts, compare an activity window, or let Open-Meteo Best Match select a model. No account, advertising or subscription is implemented.

> **WearCast v1.7.1 — Official GitHub release (Build 22)** · [Official release](https://github.com/roshanravan/WearCast/releases/tag/v1.7.1) · [Signed APK](https://github.com/roshanravan/WearCast/releases/download/v1.7.1/WearCast-v1.7.1.apk) · [SHA-256](https://github.com/roshanravan/WearCast/releases/download/v1.7.1/SHA256SUMS.txt) · [Release notes](docs/RELEASE_NOTES_1.7.1.md) · [Targeted screenshots](docs/screenshots/v1.7.1/README.md)
>
> **Now in Google Play Closed Testing (v1.7.1, Build 22 · Recommended for testers):** Get automatic Play Store updates in 3 steps using the same Google account as your Play Store — (1) [Join the Google Group](https://groups.google.com/g/wearcast-closed-testers), (2) [Opt in as a tester](https://play.google.com/apps/testing/com.wearcast.app) (*Become a tester*), and (3) [Download on Google Play](https://play.google.com/store/apps/details?id=com.wearcast.app) (access usually takes about 5–10 minutes to propagate after joining and opting in, occasionally longer depending on Play Store caching — confirm the same Google account is used across the Group, opt-in link, and Play Store, and refresh or force-stop Play Store if needed; keep installed for 14 days to help unlock the public Play Store release). The direct signed GitHub APK (`WearCast-v1.7.1.apk`) remains available alongside it.

**New in v1.7.1** · Fixes intermittent unresponsiveness on Home’s `+` (Add a saved city) and Settings header buttons, enforces `48dp × 48dp` minimum touch targets globally, adds direct **Get API Key** console links for all 8 cloud AI providers (Google Gemini, OpenRouter, Groq, Mistral AI, Anthropic Claude, xAI Grok, OpenAI, Together AI) plus local/custom gateway hints, and updates the platform target to Android 16 (API 36) with edge-to-edge insets, predictive back, Photo Picker, first-use AI consent, and strict HTTPS-first network security. [Release notes](docs/RELEASE_NOTES_1.7.1.md) · [v1.7.1 AI provider screenshot](docs/screenshots/v1.7.1/v171-ai-provider-github.png)

**New in v1.7.0** · Daily Lifestyle & Exposure (10 presets + Today’s Lifestyle midnight-expiring override), local pollutant-specific Environmental Advisories (separate US EPA & European CAMS scales), integrated Protective Equipment Intelligence (with strict safety exclusions), Outdoor Activity Advisor & Better Outdoor Window heatmap, native graphical Weather Details (*Compact*, *Visual*, *Professional*, with **Source+ always pinned last and collapsed by default**), opt-in Environmental Alerts, 19 native widgets, and 404 KWGT city-slot variables with 33 templates. [User guide](docs/LIFESTYLE_ENVIRONMENTAL_INTELLIGENCE.md) · [Practical examples](docs/V1.7.0_PRACTICAL_EXAMPLES.md) · [Scientific traceability](docs/V1.7.0_TRACEABILITY_MATRIX.md) · [Original visual concept (SVG)](docs/design/v1.7.0-visual-intelligence-concept.svg)

**New in v1.6.8** · Preference-aware thermal clothing names, reviewed cold-weather ordinary alternatives and an audit of all 797 types and 101 families. [Practical examples](docs/V1.6.8_PERSONALIZATION_EXAMPLES.md) · [Audit](docs/V1.6.8_PERSONALIZATION_AUDIT.md) · [Release notes](docs/RELEASE_NOTES_1.6.8.md)

**New in v1.6.7** · Discover 101 descriptive clothing families across all 797 existing catalog types, 30 offline fabric references, Flexible/Strict matching, Today’s Vibe with 31 aesthetics and 16 moods, seven palettes, confirmed wardrobe convenience preferences, and qualitative outfit priorities. [Personal Clothing & Style guide](docs/PERSONAL_CLOTHING_INTELLIGENCE.md) · [Release notes](docs/RELEASE_NOTES_1.6.7.md) · [Acceptance](docs/V1.6.7_DEVELOPMENT.md)

**New in v1.6.5** · Choose styles for each profile, set coverage by body area and try an occasion without changing your defaults. Browse 797 offline clothing and equipment types. [Personal comfort tutorial](docs/PERSONAL_STYLE.md) · [Release notes](docs/RELEASE_NOTES_1.6.5.md) · [Test evidence](docs/V1.6.5_DEVELOPMENT.md)

**New in v1.6.6** · A customizable Weather Snapshot and dedicated Weather Details, optional source-aware weather and air-quality measurements, offline Sun & Moon Intelligence, nine additional weather-only widget layouts, and 392 city-slot KWGT variables with 31 templates. [Advanced Weather tutorial](docs/ADVANCED_WEATHER.md) · [Formula reference](docs/V1.6.6_KWGT_REFERENCE.md) · [Release notes](docs/RELEASE_NOTES_1.6.6.md) · [Verification](docs/V1.6.6_DEVELOPMENT.md)

[What’s new in v1.6.1](docs/RELEASE_NOTES_1.6.1.md) · Choose your navigation style, arrange Home in the Personalization Center and customize WearCast Live with Notification Studio.

[What's new in v1.6.2](docs/RELEASE_NOTES_1.6.2.md) · [Settings export and redesigned Locations](docs/V1.6.2_SETTINGS.md)

**SmartScan 2.0** includes richer garment AutoFill, text and multi-photo recognition, independent product research and source-verified specifications. [Release notes](docs/RELEASE_NOTES_1.6.3.md) · [SmartScan usage guide](docs/SMARTSCAN_2_USER_GUIDE.md). Official downloads remain available from the [stable release page](https://github.com/roshanravan/WearCast/releases/latest).

**Secure Backup & Restore (v1.6.4)** adds optional password-encrypted settings migration including API keys, alongside standard export and selective restore. [Backup guide](docs/SECURE_SETTINGS_BACKUP.md) · [Release notes](docs/RELEASE_NOTES_1.6.4.md).

[**Official website and interactive gallery**](https://roshanravan.omg.lol/WearCast/) · [Search and copy KWGT formulas](https://roshanravan.omg.lol/WearCast/#kwgt) · [Wardrobe and AI](https://roshanravan.omg.lol/WearCast/#wardrobe) · [Interactive playground](https://roshanravan.omg.lol/WearCast/#playground) · [User guides](https://roshanravan.omg.lol/WearCast/#docs)

## Explore WearCast intelligence

Your personal weather, clothing, lifestyle and environmental intelligence assistant. The recommendation engine runs locally and does not need an AI account. Fresh forecasts require connectivity. Optional SmartScan providers have separate credentials, terms and potential charges.

| Plan your day | Explore the forecast | Personalize |
| --- | --- | --- |
| [Personal Clothing & Style](docs/PERSONAL_CLOTHING_INTELLIGENCE.md) | [Advanced Weather](docs/ADVANCED_WEATHER.md) | [Wardrobe & SmartScan](docs/SMARTSCAN_2_USER_GUIDE.md) |
| [Lifestyle & Exposure](docs/LIFESTYLE_ENVIRONMENTAL_INTELLIGENCE.md) | [Environmental Intelligence](docs/LIFESTYLE_ENVIRONMENTAL_INTELLIGENCE.md) | [Travel & Packing](docs/SCENARIOS.md) |
| [Outdoor Activities](docs/activities/README.md) | [Protective Equipment](docs/V1.7.0_TRACEABILITY_MATRIX.md) | [Widgets & KWGT Studio](docs/KUSTOM_INTEGRATION_GUIDE.md) |
| | [Sun & Moon](docs/ADVANCED_WEATHER.md) | |

[Interactive verified demos](https://roshanravan.omg.lol/WearCast/#demos) · [Graphical Weather Details](https://roshanravan.omg.lol/WearCast/#weather-details) · [Screenshot gallery](https://roshanravan.omg.lol/WearCast/#gallery) · [Scientific traceability](docs/V1.7.0_TRACEABILITY_MATRIX.md)

## Lifestyle & Environmental Intelligence screenshots (v1.7.0)

Genuine captures from the v1.7.0 (Build 21) GitHub debug app on an isolated Android 15 (API 35) emulator using offline synthetic demonstration fixtures. Click any preview to open the full-resolution PNG.

<table><tr>
<td align="center"><a href="docs/screenshots/v1.7.0/v170-home-advisory.png"><img src="docs/screenshots/v1.7.0/readme-previews/v170-home-advisory.webp" width="154" alt="Home with Lifestyle layering and compact Environmental Advisory"></a><br><strong>Lifestyle &amp; Advisory</strong></td>
<td align="center"><a href="docs/screenshots/v1.7.0/v170-wind-compass.png"><img src="docs/screenshots/v1.7.0/readme-previews/v170-wind-compass.webp" width="154" alt="Graphical Weather Details with temperature chart and true-north wind compass"></a><br><strong>Charts &amp; Wind Compass</strong></td>
<td align="center"><a href="docs/screenshots/v1.7.0/v170-air-quality.png"><img src="docs/screenshots/v1.7.0/readme-previews/v170-air-quality.webp" width="154" alt="Separate US and European AQI scales with verified PM2.5 subindex"></a><br><strong>Air Quality (US &amp; EU)</strong></td>
<td align="center"><a href="docs/screenshots/v1.7.0/v170-window-source-last.png"><img src="docs/screenshots/v1.7.0/readme-previews/v170-window-source-last.webp" width="154" alt="Better Outdoor Window multi-hazard heatmap and Source+ pinned last"></a><br><strong>Window &amp; Source+ Last</strong></td>
</tr></table>

[v1.7.0 capture provenance](docs/screenshots/v1.7.0/README.md) · [Lifestyle & Environmental guide](docs/LIFESTYLE_ENVIRONMENTAL_INTELLIGENCE.md)

## Personal Clothing & Style Intelligence screenshots

Three genuine captures from the frozen v1.6.7 GitHub debug app on an isolated Android 16 emulator. Click to view the originals.

<table><tr>
<td align="center"><a href="docs/screenshots/v1.6.7/v167-matching.png"><img src="docs/screenshots/v1.6.7/readme-previews/v167-matching.webp" width="154" alt="Strict and flexible presentation matching"></a><br><strong>Personal comfort</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.7/v167-style.png"><img src="docs/screenshots/v1.6.7/readme-previews/v167-style.webp" width="154" alt="Aesthetic search and color palette preferences"></a><br><strong>Style intelligence</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.7/v167-vibe.png"><img src="docs/screenshots/v1.6.7/readme-previews/v167-vibe.webp" width="154" alt="Today’s Vibe mood and expression selector"></a><br><strong>Today’s Vibe</strong></td>
</tr></table>

[Capture provenance](docs/screenshots/v1.6.7/README.md) · [Style intelligence guide](docs/PERSONAL_CLOTHING_INTELLIGENCE.md)

## Advanced Weather Intelligence screenshots

Genuine captures from the v1.6.6 frozen app on an isolated Android emulator with synthetic demonstration data. Click to view the original.

<table><tr>
<td align="center"><a href="docs/screenshots/v1.6.6/weather-snapshot.png"><img src="docs/screenshots/v1.6.6/readme-previews/weather-snapshot.webp" width="154" alt="Optional weather snapshot below clothing recommendations"></a><br><strong>Weather Snapshot</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.6/weather-details.png"><img src="docs/screenshots/v1.6.6/readme-previews/weather-details.webp" width="154" alt="Weather Details and optional advanced data controls"></a><br><strong>Weather Details</strong></td>
</tr><tr>
<td align="center"><a href="docs/screenshots/v1.6.6/weather-wind-values.png"><img src="docs/screenshots/v1.6.6/readme-previews/weather-wind-values.webp" width="154" alt="Wind heading and cached wind measurements"></a><br><strong>Wind intelligence</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.6/weather-kwgt-advanced.png"><img src="docs/screenshots/v1.6.6/readme-previews/weather-kwgt-advanced.webp" width="154" alt="Search and copy advanced pressure formula with cached preview"></a><br><strong>Advanced KWGT formulas</strong></td>
</tr></table>

[Capture provenance](docs/screenshots/v1.6.6/README.md) · [Advanced Weather guide](docs/ADVANCED_WEATHER.md)

## New in v1.6.2

<table>
<tr>
<td align="center"><a href="docs/screenshots/v1.6.2/public-apk/locations.png"><img src="docs/screenshots/v1.6.2/readme-previews/locations.webp" width="154" alt="Saved cities with selected buttons and delete icons"></a><br><strong>Redesigned Locations</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.2/public-apk/settings-export.png"><img src="docs/screenshots/v1.6.2/readme-previews/settings-export.webp" width="154" alt="Settings export and separate wardrobe backup controls"></a><br><strong>Settings export</strong></td>
</tr>
</table>

[Full interactive gallery](https://roshanravan.omg.lol/WearCast/#gallery) · [v1.6.2 screenshot provenance](docs/screenshots/v1.6.2/public-apk/README.md)

<details>
<summary>Earlier v1.6.0 feature screenshots</summary>

## WearCast v1.6.0 in screenshots

Captured on Android from the production-signed v1.6.0 APK with example weather and wardrobe data. Select any screenshot to see the original at full resolution.

<table>
<tr>
<td align="center"><a href="docs/screenshots/v1.6.0/signed-candidate/what-to-wear-now.png"><img src="docs/screenshots/v1.6.0/readme-previews/what-to-wear-now.webp" width="154" alt="What to Wear Now"></a><br><strong>What to Wear Now</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.0/public-apk/clothing-timeline-detail.png"><img src="docs/screenshots/v1.6.0/readme-previews/clothing-timeline-detail.webp" width="154" alt="Today’s Clothing Timeline"></a><br><strong>Today’s Clothing Timeline</strong></td>
</tr>
</table>

<table>
<tr>
<td align="center"><a href="docs/screenshots/v1.6.0/public-apk/wearcast-live.png"><img src="docs/screenshots/v1.6.0/readme-previews/wearcast-live.webp" width="154" alt="WearCast Live notification"></a><br><strong>WearCast Live notification</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.0/public-apk/smart-clothing-alerts.png"><img src="docs/screenshots/v1.6.0/readme-previews/smart-clothing-alerts.webp" width="154" alt="Smart Clothing Alerts and quiet hours"></a><br><strong>Smart Clothing Alerts and quiet hours</strong></td>
</tr>
</table>

<table>
<tr>
<td align="center"><a href="docs/screenshots/v1.6.0/public-apk/activity-equipment.png"><img src="docs/screenshots/v1.6.0/readme-previews/activity-equipment.webp" width="100" alt="Activities and recommended gear"></a><br><strong>Activities and recommended gear</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.0/signed-candidate/travel.png"><img src="docs/screenshots/v1.6.0/readme-previews/travel.webp" width="100" alt="Travel planning"></a><br><strong>Travel planning</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.0/public-apk/packing-checklist.png"><img src="docs/screenshots/v1.6.0/readme-previews/packing-checklist.webp" width="100" alt="Packing checklist"></a><br><strong>Packing checklist</strong></td>
</tr>
</table>

<table>
<tr>
<td align="center"><a href="docs/screenshots/v1.6.0/signed-candidate/wardrobe.png"><img src="docs/screenshots/v1.6.0/readme-previews/wardrobe.webp" width="100" alt="My Wardrobe"></a><br><strong>My Wardrobe</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.0/public-apk/smartscan.png"><img src="docs/screenshots/v1.6.0/readme-previews/smartscan.webp" width="100" alt="SmartScan"></a><br><strong>SmartScan</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.0/public-apk/ai-intelligence.png"><img src="docs/screenshots/v1.6.0/readme-previews/ai-intelligence.webp" width="100" alt="AI Intelligence Center"></a><br><strong>AI Intelligence Center</strong></td>
</tr>
</table>

<table>
<tr>
<td align="center"><a href="docs/screenshots/v1.6.0/public-apk/native-dashboard.png"><img src="docs/screenshots/v1.6.0/readme-previews/native-dashboard.webp" width="100" alt="Native Dashboard widget"></a><br><strong>Native Dashboard widget</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.0/public-apk/kwgt-studio.png"><img src="docs/screenshots/v1.6.0/readme-previews/kwgt-studio.webp" width="100" alt="KWGT Studio"></a><br><strong>KWGT Studio</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.0/public-apk/kwgt-builder.png"><img src="docs/screenshots/v1.6.0/readme-previews/kwgt-builder.webp" width="100" alt="KWGT formula builder"></a><br><strong>KWGT formula builder</strong></td>
</tr>
</table>

<table>
<tr>
<td align="center"><a href="docs/screenshots/v1.6.0/signed-candidate/today.png"><img src="docs/screenshots/v1.6.0/readme-previews/today.webp" width="100" alt="Light"></a><br><strong>Light</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.0/signed-candidate/today-dark.png"><img src="docs/screenshots/v1.6.0/readme-previews/today-dark.webp" width="100" alt="Dark"></a><br><strong>Dark</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.0/signed-candidate/today-amoled.png"><img src="docs/screenshots/v1.6.0/readme-previews/today-amoled.webp" width="100" alt="AMOLED"></a><br><strong>AMOLED</strong></td>
</tr>
</table>

<table>
<tr>
<td align="center"><a href="docs/screenshots/v1.6.0/signed-candidate/today-dynamic.png"><img src="docs/screenshots/v1.6.0/readme-previews/today-dynamic.webp" width="154" alt="Material You wallpaper colors"></a><br><strong>Material You wallpaper colors</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.0/public-apk/typography.png"><img src="docs/screenshots/v1.6.0/readme-previews/typography.webp" width="154" alt="Typography preview"></a><br><strong>Typography preview</strong></td>
</tr>
</table>

<table>
<tr>
<td align="center"><a href="docs/screenshots/v1.6.0/signed-candidate/settings.png"><img src="docs/screenshots/v1.6.0/readme-previews/settings.webp" width="154" alt="Searchable settings"></a><br><strong>Searchable settings</strong></td>
<td align="center"><a href="docs/screenshots/v1.6.0/public-apk/support-wearcast.png"><img src="docs/screenshots/v1.6.0/readme-previews/support-wearcast.webp" width="154" alt="Support WearCast and Ko-fi"></a><br><strong>Support WearCast and Ko-fi</strong></td>
</tr>
</table>

[Capture provenance and full gallery](docs/screenshots/v1.6.0/public-apk/README.md) · [Historical screenshots and artwork](docs/SCREENSHOT_ARCHIVE.md)

</details>

[**Install and update with Obtainium (optional Shizuku mode)**](docs/OBTAINIUM_SHIZUKU_GUIDE.md) · [Standard APK install](docs/GETTING_STARTED.md)

**Android 10 or later.** [Install and verify the APK](docs/GETTING_STARTED.md), then save a city, refresh **Today**, and open **What to wear**. Expand a date for four periods of clothing advice, or open **Activities** to plan a specific outing.

## Explore WearCast

[Complete documentation index](docs/README.md) · [Settings](docs/SETTINGS.md) · [Illustrated tutorials](docs/V1.5_QUICK_START.md) · [FAQ](docs/FAQ.md) · [Future roadmap](ROADMAP.md)

### Previously introduced in v1.6.0

- **Dress for now and prepare for later.** Use the timestamped current outfit and local-time clothing timeline to decide what to wear, layer, or carry. Current, full-day and activity-window advice remain available separately.
- **Plan around conditions.** Compare selectable forecast sources and plan a hike, ride, or trip. Weather precautions and equipment guidance account for available forecast details and verified garment-label information.
- **Use your own wardrobe.** Edit local garments and saved outfits, import editable SmartScan drafts, use comfort preferences, and build packing lists for multiple destinations. Optional AI requires your own configuration and consent.
- **See advice where it helps.** Configure the nine native widget layouts or KWGT Studio. WearCast Live and Smart Clothing Alerts are optional and support quiet hours. Typography previews let you adjust headings, body text and contrast.

[Illustrated v1.6.0 guide](docs/V1.6.0_USER_GUIDE.md) · [Release notes](docs/RELEASE_NOTES_1.6.0.md) · [Verification](docs/V1.6.0_DEVELOPMENT.md) · [KWGT formulas](docs/KUSTOM_INTEGRATION_GUIDE.md)

| | Guide | What you will learn |
|---|---|---|
| 🌦️ | [Weather Intelligence](docs/WEATHER_INTELLIGENCE.md) | Compare all ten choices, configure sources, fallback and US warnings |
| 📖 | [User guide](docs/USER_GUIDE.md) | Complete feature walkthrough |
| 📱 | [Getting started](docs/GETTING_STARTED.md) | Install and personalize |
| 👕 | [How it works](docs/HOW_IT_WORKS.md) | From weather to outfit |
| 🚴 | [Cycling tutorial](docs/activities/CYCLING.md) | Plan a real-world ride |
| 🥾 | [Activity guide](docs/activities/README.md) | Twelve practical scenarios |
| 🧩 | [Widget guide](docs/WIDGET_GUIDE.md) | Customize your home screen |

## Why I Created WearCast

For decades, I've used, purchased, and subscribed to countless weather applications. Many of them are incredibly sophisticated, offering advanced weather radar, wind maps, atmospheric data, detailed charts, and an overwhelming amount of meteorological information.

Yet, despite all that technology, I often found myself asking one very simple question:

**What should I wear today?**

Living in New York City, experiencing several seasons in a single day is practically a local tradition. You can leave home on a cold winter-like morning, enjoy a surprisingly warm afternoon, experience a chilly evening, and find yourself wishing you had brought another layer by nighttime.

I didn't necessarily need more weather data. I needed something that could interpret that data for me and turn it into practical, everyday advice.

There was also a more personal reason.

I naturally tend to feel warmer than most people — aside from being a hot guy, of course. 🤫😉

I often underestimate the weather and leave home wearing less than I probably should, only to regret that decision later. My wife, on the other hand, tends to feel cold and frequently overdresses, eventually becoming uncomfortable, sweating, and having to remove layers throughout the day.

The same weather conditions can feel entirely different to two people. Temperature is measurable, but personal comfort is subjective.

That is where the idea for WearCast was born.

### Less Data, More Practical Advice

WearCast was designed around a simple philosophy: technology should simplify everyday decisions, not complicate them.

Rather than overwhelming users with meteorological information, WearCast uses its built-in clothing recommendation engine to translate weather conditions into practical suggestions for the morning, afternoon, evening, and night.

Users can personalize recommendations based on their temperature sensitivity:

- **Feel Cold** — for those who generally prefer warmer clothing.
- **Normal** — for balanced, everyday recommendations.
- **Feel Warm** — for those who naturally prefer lighter clothing.

These preferences can also be adjusted depending on personal circumstances, changing comfort levels, or when planning clothing for family members.

WearCast is equally useful when traveling. Simply select your destination and review the clothing recommendations for the upcoming days to get a better idea of what to pack before leaving home.

You don't need to understand meteorology, interpret complicated charts, or calculate how wind, humidity, and apparent temperature might affect your comfort. WearCast is designed to do that work for you.

### From Everyday Clothing to Outdoor Activity Intelligence

As WearCast evolved, I realized that knowing what to wear is only part of the question. My friend Sia, an enthusiastic motorcyclist, asked whether WearCast could help him prepare for his motorcycle rides. His suggestion inspired me to think beyond everyday clothing recommendations and explore activity-specific clothing, equipment, and preparation advice. So, in a way, Sia deserves a little credit for inspiring WearCast's Outdoor Activity Intelligence. 😉

A cyclist, a runner, a hiker and someone standing beside a lake fishing can experience the same temperature in completely different ways. Physical exertion, wind exposure, moisture, duration and rest periods all matter.

That is why I expanded the development plan to include twelve activity profiles, specialized clothing, accessories and appropriate equipment. The goal is to help users choose not only the right layers but also the right gear, whether that means a cycling helmet and windproof jersey, hiking boots and a waterproof shell, or thermal clothing and goggles for winter sports.

The activity planner helps people compare forecast windows for their outdoor plans, taking weather changes and daylight into account. It supports practical preparation.

**Dress for where you are, how you feel, and what you do.**

### Free, Open Source, and Built for Everyday Life

I wanted to create something accessible to everyone.

No advertisements. No subscriptions. No unnecessary accounts. No complicated interface standing between you and a simple answer.

Just practical, personalized clothing recommendations powered by weather data and a built-in recommendation engine.

WearCast is not intended to replace professional meteorological tools. It is intended to bridge the gap between knowing the weather and knowing how to prepare for it.

### The Future of WearCast

This is only the beginning.

One of my long-term goals is to introduce a personalized digital wardrobe, allowing users to add their own clothing items to the application.

Imagine waking up in the morning and, instead of receiving a generic recommendation to wear a sweater and a jacket, WearCast suggests the actual sweater, jacket, trousers, and shoes from your own closet that are most suitable for the day ahead.

I envision WearCast evolving into a personal clothing assistant that understands your preferences, your wardrobe, your daily activities, your travel plans, and the weather around you.

I also envision adding clothing through manual entry, photographs and clothing-label scanning, with optional AI-assisted identification. Users would review and confirm the detected properties before saving an item to their private wardrobe. The recommendation engine would then be able to suggest clothing they actually own. This is a future goal, not a feature of the current release.

There are many exciting possibilities ahead, but the original philosophy will always remain the same:

**Less complexity. More practicality. Better everyday decisions.**

Know the weather. Dress accordingly.

— **Farshid Roshanravan**  
Creator of WearCast

## The Evolution of WearCast

**WearCast v1.6.1 (13)** · [Experience & Personalization](docs/RELEASE_NOTES_1.6.1.md) brings current clothing to the top of Home, configurable navigation and forecasts, guided setup and Notification Studio.

The creator story records ideas as they were originally envisioned. The current release includes private household wardrobes, offline SmartScan, travel packing, comfort feedback and KWGT Studio. Broader optional AI, conversation, routes and cross-device work are tracked in the [master roadmap](ROADMAP.md) and [feature registry](docs/MASTER_FEATURE_REGISTRY.md).

The original clothing advisor grew into an activity planner, then gained multiple weather sources. The stable release still centers on the same question: what should I wear today? Version 1.5 adds private wardrobes, offline recognition, multi-stop packing and riding-specific advice. [Roadmap](ROADMAP.md) · [Release history](docs/RELEASE_HISTORY.md).

WearCast v1.6.0 focuses on current-time clothing, what to carry and how to prepare for changing weather. The release matrix records builds, test results and verification limits. [WearCast v1.6.0 development](docs/V1.6.0_DEVELOPMENT.md)

## Wardrobe, travel, widgets and updates

- **My Wardrobe** · Keep local household profiles, garment photos, quantities, availability and outfits. Turn on owned-item matching for Today and Activities. Export or restore JSON backups. [Wardrobe guide](docs/WARDROBE_USER_GUIDE.md)
- **SmartScan** · Scan clothing labels or receipt lines offline in English, French or Spanish. Review batch proposals before saving. Use supported on-device voice, barcode recognition or structured product-page import. Optional AI recognition is off by default. The AI Intelligence Center lets you choose a supported provider and review its privacy and billing conditions before use. [SmartScan walkthrough](docs/V1.5_QUICK_START.md)
- **Travel and comfort** · Pack across saved cities and profiles, include planned activities and laundry, edit and export checklists, and use local comfort feedback to tune layer suggestions. [Travel and comfort](docs/WARDROBE_USER_GUIDE.md#travel-packing-and-comfort)
- **Motorcycling** · Select a riding variant and named motorcycle, then review preparation, clothing, protective gear, luggage and wind or precipitation concerns. [Motorcycling guide](docs/MOTORCYCLING_GUIDE.md)
- **Launcher and updates** · Configure nine native layouts or share selected advice with KWGT. The GitHub edition can check and verify official updates. [Widgets](docs/WIDGET_GUIDE.md) · [KWGT](docs/KUSTOM_INTEGRATION_GUIDE.md) · [Updates](docs/APP_UPDATE_MANAGER.md)
- **Help & Support** · Open a local feedback draft, preview optional diagnostics, contact the developer or follow the voluntary Ko-fi link. [Support](docs/V1.5_HELP_SUPPORT.md)

[Illustrated tutorials and example scenarios](docs/V1.5_QUICK_START.md) · [Release notes](docs/RELEASE_NOTES_1.5.0.md) · [Appearance and native widget gallery](docs/screenshots/v1.5/development/README.md) · [Known limitations and verification](docs/V1.5_RELEASE_READINESS.md)

## Weather intelligence introduced in v1.4.0

- Ten selectable weather choices: Open-Meteo Best Match, direct NOAA/NWS and eight individual models.
- Global and per-location source preferences, with optional independent provider fallback for eligible locations.
- Forecast comparison for Today and activity windows, including optional ECMWF ensemble spread.
- Optional official NWS warnings for eligible US locations.
- Actual forecast source and freshness information; shared cached weather for native widgets.
- No API keys required. No accuracy improvement has yet been established.

[Full weather source comparison, setup and practical tutorials](docs/WEATHER_INTELLIGENCE.md) · [Complete feature walkthrough](docs/USER_GUIDE.md)

For example, compare Best Match with eligible direct NOAA/NWS for a two-hour New York ride, then check gust disagreement before choosing wind protection. For a weekday commute, expand the four periods and bring a layer you can remove later.

[Comparison with v1.3.1 and all earlier releases](docs/RELEASE_HISTORY.md)

<details>
<summary>Visual refresh in v1.3.1</summary>



- **82 original vector icons** cover conditions, apparel, gear, activities and controls. Outfit rows select garment artwork by catalog item or category.
- The redesigned Today dashboard emphasizes current conditions and outfit advice. It adds compact environmental metrics, a scrollable forecast of up to 24 hours, and clearer expandable daily forecasts.
- Activity cards, saved-place controls, organized settings and vector widget actions use a shared Material 3 palette. The interface supports light, dark, AMOLED and Android wallpaper colors where available.

[Complete v1.3.1 release notes](docs/RELEASE_NOTES_1.3.1.md)

</details>

## Core features

- **Multiple locations** · Search for cities and neighborhoods, save and reorder tabs, choose a default, or follow approximate live location. Each location has its own offline forecast and refresh time.
- **Today dashboard** · Current and apparent temperature, conditions, wind, rain probability, UV and US AQI where available. Expand seven local calendar days into morning, afternoon, evening and night advice. Choose Simple, Balanced or Detailed display, Celsius or Fahrenheit, and Feel Cold, Normal or Feel Warm.
- **Clothing and equipment** · Get base, middle and outer layers, lower-body clothing, footwear, socks, accessories and protection. Activities tailor suggestions to subtype, exertion, start time, duration and conditions.
- **Personalization** · Light, dark, AMOLED and Android 12+ wallpaper colors, shareable advice, optional daily notifications and GitHub update checks.

### Activity intelligence (v1.3 archive)

[Twelve illustrated activity profiles](docs/v13-activity-gallery.svg)

The offline catalog contains **131 unique entries** across **12 activity profiles** and **35 subtypes**. It includes 75 clothing and footwear entries, 19 accessories and 37 equipment entries. Across all categories, 14 entries are designated essential, 39 conditional and 78 comfort. [Catalog coverage and rules](docs/CATALOG.md)

| Activity | Subtypes |
| --- | --- |
| Everyday | General |
| Walking | Casual, Brisk, Commuting |
| Cycling | Road, Mountain, Recreational, Commuting, E-bike |
| Hiking | Trail, Mountain, Winter |
| Running | Jogging, Endurance, Trail |
| Camping | Daytime, Overnight |
| Fishing | Shore, Boat, Fly, Ice |
| Winter sports | Skiing, Snowboarding, Snowshoeing |
| Golf | Walking, Cart |
| Outdoor work | Light work, Moderate work, Heavy work |
| Photography | Walking, Stationary, Night |
| Outdoor leisure | Casual, Picnic, Spectating |

[Examples of cycling, hiking and winter sports clothing and equipment](docs/v13-gear-gallery.svg)

### Outdoor activity planner

The planner compares contiguous forecast windows that fit the selected duration. It explains daylight, precipitation, gusts, visibility and temperature factors, and flags missing or stale data. Optional details include wind direction, dew point, elevation, snow depth, freezing level and sunrise and sunset.

[Illustrative forecast graph and favorable cycling window](docs/v13-planner-graph.svg)

### One shared recommendation engine

See [the recommendation data-flow diagram](docs/HOW_IT_WORKS.md#recommendation-data-flow) for the inputs and the app surfaces that share the engine.

### Native widget layouts (v1.3 archive)

[Eight WearCast widget design concepts](docs/v13-widget-concepts.svg)

| Widget | Approximate launcher size |
| --- | --- |
| Original legacy | 4 × 2 |
| Minimal | 2 × 2 |
| Clothing layers | 4 × 2 |
| Daily planner | 4 × 3 |
| Detailed dashboard | 4 × 4 |
| AMOLED | 4 × 2 |
| Transparent compact | 4 × 1 |
| Cycling | 4 × 2 |
| Hiking | 4 × 2 |

Configure each widget independently with a location, activity, layout, background color or opacity, text color and size, units and recommendation detail. Widgets show cached forecast age and offer manual refresh. Tapping a widget opens its location and activity in WearCast. The illustration shows the eight newer layout concepts. Launcher sizes are approximate.

### My Wardrobe planning history

[Future personal wardrobe design concept](docs/future-wardrobe-concept.svg)

A private personal clothing inventory, linked to the master catalog, could eventually support manual entry, camera/gallery recognition, clothing-label OCR and optional AI providers. User confirmation, offline access and privacy are central to this design. Version 1.5 includes local wardrobe profiles, comfort feedback, travel packing and an opt-in KWGT bridge. OpenRouter is experimental in eligible editions.

See the [roadmap](ROADMAP.md), [master specification](AI_DEVELOPMENT_PLAN.md) and [future architecture proposals](SUGGESTIONS.md).

## Known limitations

- Forecast coverage and optional fields vary by weather model and location. Offline advice uses the most recent saved forecast for that location and may become stale.
- Planner results compare general forecast conditions at a location. Use local reports and official alerts for route, trail, ice, avalanche and severe-weather decisions.
- Widget dimensions and background refresh timing depend on the launcher and Android battery controls. Live widgets use last known coordinates. Daily notification times are approximate.
- The catalog describes generic clothing and gear with qualitative properties. Personal wardrobes and camera-based identification remain future work.

## Screenshots and release archive

See the [current and historical screenshot gallery](docs/SCREENSHOT_ARCHIVE.md) and [release history](docs/RELEASE_HISTORY.md). The archive includes the original dashboard, settings, About screen and widget.

## Install

Android 10 (API 29) or newer. Download the signed APK from [the latest official release](https://github.com/roshanravan/WearCast/releases/latest). Verify the SHA-256 checksum before installing. A one-time uninstall of earlier debug builds may be necessary; this clears their local settings.

## Build

Use JDK 17, Gradle 8.9, Android SDK 35 and build tools 35.0.0.

```sh
gradle :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
```

GitHub Actions builds debug artifacts. Official tagged releases require a persistent signing key; see [release instructions](RELEASING.md).

## Contributing and development reference

[Contributing guide](CONTRIBUTING.md) · [Report a bug or request a feature](https://github.com/roshanravan/WearCast/issues/new/choose) · [Security reporting](SECURITY.md)

- [Verified app capability inventory](docs/APP_CAPABILITIES.md)
- [v1.5 features and release verification](docs/V1.5_RELEASE_READINESS.md)
- [v1.3.1 visual changes, icon inventory and verification](docs/V1.3.1_UI_CANDIDATE.md)
- [Multi-source weather research for v1.4.0 review](docs/research/MULTI_SOURCE_WEATHER_AUDIT.md)

## Privacy and acknowledgments

See [Privacy](PRIVACY.md) and [Notices](NOTICE). Weather forecasts are provided by [Open-Meteo](https://open-meteo.com/) and eligible direct [NOAA/NWS](https://www.weather.gov/documentation/services-web-api) forecasts. Air quality is provided separately by Open-Meteo/CAMS where available; place search also uses Android Geocoder when available. WeatherMaster inspired the clothing advisor concept. WearCast's recommendation implementation is independently written.

The free Open-Meteo endpoint is subject to its noncommercial-use terms and usage limits. Review those terms before commercial deployment.

Clothing advice is general guidance, not an official severe-weather warning or medical advice.

## Creator and license

Farshid Roshanravan — [@roshanravan](https://github.com/roshanravan).

Public support is available by [email](mailto:roshanravan@omg.lol) or through [GitHub Issues](https://github.com/roshanravan/WearCast/issues).

WearCast is independently developed, free, open-source and ad-free. [Support development on Ko-fi](https://ko-fi.com/roshanravan) if you would like to make a voluntary donation. Every feature remains available regardless of donations.

See the [Help & Support guide](docs/V1.5_HELP_SUPPORT.md) for bug reports, feedback and optional diagnostics.

Apache License 2.0. See [LICENSE](LICENSE).
