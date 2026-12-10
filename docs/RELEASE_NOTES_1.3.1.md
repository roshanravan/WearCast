# WearCast v1.3.1 — Visual Refresh

WearCast v1.3.1 makes it easier to read the forecast, recognize individual outfit items and set up an outdoor activity. It is a visual and usability update to v1.3.0.

## Changes since v1.3.0

- **Original icon system.** The app ships 82 original vector drawables for weather, garments, footwear, accessories, equipment, activities and controls. Outfit illustrations follow stable catalog IDs, with category illustrations for other items.
- **Today dashboard.** A prominent condition and temperature card leads into compact wind, rain, UV and AQI indicators. The outfit shows distinct items. A horizontally scrollable timeline shows up to 24 hours of available forecasts, and seven-day cards show local dates, conditions and temperature ranges with clear expansion controls.
- **Activities and locations.** Illustrated activity cards and subtype controls make the planner easier to scan. Weather concerns have distinct emphasis. The header, saved-city controls and forecast status distinguish loading, cached weather and errors.
- **Appearance and settings.** Shared Material 3 styling covers light, dark, AMOLED and Android wallpaper colors where available. Settings are grouped by purpose, and system bar contrast follows the active theme.
- **Widgets.** All nine layouts use labeled refresh and settings icons in the chosen foreground color. Per-widget configuration, saved settings and update restoration carry forward.

## Compatibility and verification

The production update uses package com.wearcast.app, version name 1.3.1 and version code 8. Android 10 and later are supported. The update uses the permanent WearCast signing identity.

Candidate verification passed 15 unit tests and three instrumentation tests each on Android 10 and 15. Debug and release lint reported zero errors. Emulator checks covered three themes, cached forecasts, activity navigation, large text and restoration of independently configured widgets.

Forecast fields and launcher sizing vary. Extended TalkBack testing and physical Galaxy S25 Ultra testing remain open. The v1.4 multi-source weather research is under separate review.

[See the actual v1.3.1 screenshots](https://github.com/roshanravan/WearCast/blob/v1.3.1/docs/SCREENSHOT_ARCHIVE.md#version-131).
