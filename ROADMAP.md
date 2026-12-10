# WearCast development roadmap

Approved development scope, December 2026. Current official release is v1.0.1. The worktree contains the v1.3.0 implementation described in the [development checkpoint](DEVELOPMENT_CHECKPOINT.md). The phases below record the approved scope. The [acceptance checklist](docs/RELEASE_ACCEPTANCE.md) tracks release verification.

## Phase 1 — Multi-location and personalization (v1.1.0)
- Complete saved city tabs, stable default location, reorder/remove, independent forecast caches and migration of existing preferences.
- Comprehensive dashboard: weather, date, feels-like, wind, rain probability, UV, AQI; structured base/middle/outer layers, footwear, accessories, relevant protection and practical advice.
- Simple, Balanced (default), Detailed display modes; expandable seven-day forecast with local dates and four day periods.
- Six native widget designs: Minimal, Clothing Layers, Daily Planner, Detailed Dashboard, AMOLED, Transparent Compact. Preserve legacy layout.
- Per-widget location, appearance, layout, units and detail; tap opens matching city; refresh and stale-data indicators.
- Verify existing partial implementation before extending it.

## Phase 2 — Activity intelligence (v1.2.0)
- Everyday default; optional walking, cycling, hiking, running, camping, fishing, winter sports, golf, outdoor work, photography and outdoor leisure profiles.
- Personal temperature sensitivity, intensity, duration, start date/time and selected location.
- Structured activity-specific clothing, footwear, accessories, moisture management, removable layers and relevant precautions.
- Account for exertion, wind exposure, rest periods and changing conditions; avoid presenting unvalidated temperature offsets as scientific models.

## Phase 3 — Activity planner (v1.3.0)
- Forecast-based favorable activity windows with transparent reasons, uncertainty and missing-data handling.
- Add supported hourly wind gusts/direction, daylight, visibility, dew point, snow depth, freezing level and elevation where available and relevant. Verify API support and terms.
- Cycling and hiking widgets initially; allow activity selection independently per widget.
- Do not infer route-specific headwinds without route heading or claim trail, avalanche or severe-weather safety from general forecasts. Clearly distinguish general advice from official warnings.
- Keep everyday dashboard simple; activity planner is optional.

## Release gates
- Preserve com.wearcast.app, Apache 2.0, creator attribution, existing signing identity and Android 10+ compatibility.
- Preserve saved preferences and offline behavior; test migration from v1.0.1, multi-location switching, stale cache, timezone/DST, widget independence, activity rules and missing forecast data.
- Run compilation, lint, automated tests and practical device acceptance checks. No release tag until approved scope is implemented and verified.
- Keep free, ad-free, account-free operation. No signing secrets in source.
- Future: KWGT/KLWP, Google Play and F-Droid distribution, travel packing, family profiles, digital wardrobe.
