# Changelog

## 1.7.1 — Touch Reliability & Direct AI Provider Key Links (code 22)

- Fix intermittent unresponsiveness on the Home `+` (Add a saved city) and Settings header buttons by moving route state reads inside `Surface`, replacing root `key(...) { rememberScrollState() }` resets with `LaunchedEffect`, scoping `PullToRefreshBox` strictly below the header and city selector rows, and enforcing `48dp × 48dp` minimum interactive touch targets globally across icon buttons and action controls; add Compose UI test coverage (`HomeNavigationClickabilityTest`).
- Add direct official API key console helpers in AI Intelligence settings for all 8 cloud AI providers (Google Gemini, OpenRouter, Groq, Mistral AI, Anthropic Claude, xAI Grok, OpenAI, Together AI) plus local/custom gateway setup hints.
- Target Android 16 (`compileSdk = 36`, `targetSdk = 36`) with edge-to-edge inset alignment, predictive back navigation, Android Photo Picker migration, strict HTTPS-first network security configuration, first-use BYOK AI opt-in consent, lightweight "Report AI output" action, and visible EPA/EEA/NWS/NIOSH informational awareness framing on the Home Environmental Advisory card.

[Release notes](docs/RELEASE_NOTES_1.7.1.md) · [Targeted screenshots](docs/screenshots/v1.7.1/README.md)

## 1.7.0 — Lifestyle & Environmental Intelligence (code 21)

- Add Daily Lifestyle & Exposure (10 presets, exposure duration buckets, indoor/vehicle climate controls, removable-layer preferences, and local-midnight Today’s Lifestyle Home override) organizing clothing into Wear now, Remove indoors, Carry or pack, and Add when outside without weakening outdoor protection.
- Add local, versioned Environmental Intelligence Engine grounded in EPA AirNow (May 2024 PM2.5 breakpoints), EEA/Open-Meteo CAMS, CDC/NIOSH, EPA/WHO UV, NOAA/NWS, and Astronomy Engine 2.1.19, keeping US AQI and European AQI strictly separate and resolving dominant pollutant only from comparable provider subindices.
- Add Protective Equipment Intelligence (`gear-*` taxonomy) integrated across Home, Weather Details, Activities, and Travel packing, including conditional adult NIOSH-approved N95 guidance for verified particulate elevation with strict safety exclusions for infants under 2, minors, gases, unknown dominant pollutants, and overriding official alerts.
- Add Outdoor Activity Advisor multi-hazard hourly heatmap and lexicographic Better Outdoor Window selector.
- Redesign Weather Details with native Jetpack Compose charts, true-north FROM wind compass, rain probability bars, humidity/cloud rings, cloud layer diagram, US/EU AQI scales, pollen bars, dynamic solar arc + 24h twilight bar, 0–11+ UV scale, geometric illuminated Moon phase disc, Compact/Visual/Professional modes, and Source+ always pinned last and collapsed by default.
- Add opt-in concise Environmental Alerts in Notifications, new Environmental Advisory native widget (19 total layouts), and 12 non-sensitive `env_*` KWGT variables (404 city-slot variables, 33 templates).

[Release notes](docs/RELEASE_NOTES_1.7.0.md) · [User guide](docs/LIFESTYLE_ENVIRONMENTAL_INTELLIGENCE.md) · [Practical examples](docs/V1.7.0_PRACTICAL_EXAMPLES.md)

## 1.6.8 — Clothing Intelligence & Personalization Refinement (code 20)

- Centralize personalized thermal labels and layer-change names.
- Audit 797 catalog types and 101 families; review ordinary cold-weather alternatives with required protection retained.
- Improve confirmed fabric, footwear and convenience matching.

[Release notes](docs/RELEASE_NOTES_1.6.8.md)

## 1.6.7 — Personal Clothing & Style Intelligence (code 19)

- Preserve all 797 catalog IDs and add reviewed family, layer, coverage and aesthetic metadata.
- Add strict matching, optional Today’s Vibe, fabric reference, confirmed color and convenience preferences, and qualitative priority.
- Retain baseline weather, activity protection, profile data and widget/KWGT contracts.

[Release notes](docs/RELEASE_NOTES_1.6.7.md) · [User guide](docs/PERSONAL_CLOTHING_INTELLIGENCE.md)

## 1.6.6 — Advanced Weather Intelligence (code 18)

- Add an optional Weather Snapshot, dedicated Weather Details, optional per-city data groups and offline solar/lunar calculations.
- Expand existing source measurements, normalized interval handling and derived thermal/wind calculations.
- Add nine weather-only native widget layouts, 392 KWGT city-slot variable definitions, 31 editor templates and cached indexed forecast sharing.
- Expand the web formula builder and migrate new preferences through secure backup.

[Release notes](docs/RELEASE_NOTES_1.6.6.md) · [Advanced Weather guide](docs/ADVANCED_WEATHER.md)

## 1.6.5 — Personal Style & Comfort (code 17)

- Add optional profile preferences, 16 styles, temporary occasions, five coverage presets and individual region controls.
- Rank suitable garments offline using fit, fabrics, footwear, coverage and ready wardrobe options. Keep specialized equipment and hazardous weather guidance.
- Add 483 catalog IDs and enrich 25. Expand offline recognition and support one-piece looks.
- Include preferences in settings transfers and optional profile backups.

[Release notes](docs/RELEASE_NOTES_1.6.5.md) · [Tutorial](docs/PERSONAL_STYLE.md)

## 1.6.4 — Secure Backup & Restore (code 16)

- Preserve the standard JSON settings export and add portable password-encrypted export including AI credentials, provider models and product research settings.
- Restore selected settings groups from encrypted and older standard backups. Require explicit credential replacement consent and preserve missing keys.
- Authenticate encrypted backups using AES-256-GCM and PBKDF2-HMAC-SHA256 (600,000 iterations). Validate before mutation and restore credentials into the destination vault.
- Preserve wardrobe backups, existing data and FOSS cloud restrictions.

[Release notes](docs/RELEASE_NOTES_1.6.4.md) · [Secure backup guide](docs/SECURE_SETTINGS_BACKUP.md)

## 1.6.3 — SmartScan 2.0 (code 15)

- Add independent product research selection, Gemini grounded display, explicitly consented fallback and recognition diagnostics.
- Support canonical product groups with shared style properties, bounded larger manufacturer pages, corrected robots matching and preservation of researched names and source evidence.

- Research product names in-app using configured SearXNG or consent-bound OpenAI web search; retrieve selected structured product sources.
- Support text-only AI suggestions and up to three photos of the same garment, with field-level provenance and conservative sourced comfort matching.

- Expand conservative garment identification from names and pasted specifications, with source labels and review before applying individual fields.
- Replace the garment details dialog with a full-screen editor and collapsible property groups, category-aware fields and explicit choices for unclassified suggestions.
- Expand optional AI photo recognition to visible garment characteristics, filter obviously incompatible model IDs and adapt image compression to payload limits.
- Add consent-bound product description context, a bounded product specification cache, explicit external product search and redacted provider failure categories.
- Distinguish HTTP authentication, model availability, invalid request, billing, explicit rate limit and quota errors. Keep the combined rate-or-quota category when the provider does not supply enough information.
- Verify OpenAI text, one-photo, multiple-photo and web research and Gemini 3.5 Flash-Lite text and photo recognition on a production-signed physical Android device. Gemini grounding remains account-dependent and returned HTTP 429 in live testing.

[Release notes](docs/RELEASE_NOTES_1.6.3.md) · [Development audit and acceptance tracker](docs/SMARTSCAN_2_DEVELOPMENT.md)

## 1.6.2 — Settings Export and Saved Locations (code 14)

- Export settings, saved cities, appearance, notification choices and AI provider configuration as JSON. Saved API keys remain in the device credential store.
- Manage saved cities with clearer selection controls and a delete confirmation.

[Release notes](docs/RELEASE_NOTES_1.6.2.md)

## 1.6.1 — Experience & Personalization (stable, code 13)

- Combined current conditions and clothing on Home. Grouped later changes under Plan Your Day and moved future dates to Upcoming Forecast.
- Added three navigation styles, customizable dashboard sections, a Personalization Center and resumable first setup.
- Added Notification Studio, garment-first Live layouts and additional hysteresis for rain and UV alerts.

[Release notes and usage](docs/RELEASE_NOTES_1.6.1.md)

## 1.6.0 — Weather-Adaptive Clothing and Equipment Intelligence

[Release notes](docs/RELEASE_NOTES_1.6.0.md)

- Added current-time clothing recommendations with observation, modeled or hourly provenance and a stale-data label.
- Separated full-day preparation, later rain and UV carry cues, and remaining-day clothing transitions.
- Added current and daily modes for native outfit widgets and KWGT Studio while preserving the existing activity-window default.
- Added an optional, cache-only WearCast Live notification and separate Smart Clothing Alerts for changing warmth, rain, and UV conditions, with cooldown and quiet hours.
- Added a Typography preview with independently adjustable heading and body size, system font choices, contrast-checked surface text color, and reset.

- Refined rain and UV protection, added waterproof walking footwear and compact umbrellas, and required an explicit entered UV label for protective eyewear matching.
- Added separate current and upcoming high-UV precautions and equipment artwork for headlamps, footwear traction and flotation gear.
- Added a saved activity selector for Today, identified the current clothing period and made the full-day outfit expandable.
- Corrected NWS card styling for empty and unavailable feeds. Advisories, watches and warnings retain their distinct product labels.
- Added Live quiet hours, feels-like temperature and expanded alerts for wind, freezing conditions and approaching rain.
- Expanded KWGT formulas with clothing timelines, preparation cues, normalized weather icons and recommendation timestamps.

The v1.5.1 development changes below are incorporated into v1.6.0.

## 1.5.1 — Development history

- Reused cached forecast data on first launch and when multiple native widgets share a city and location mode.
- Added a clearable local history of optional AI recognition outcomes with no stored photo, prompt, or credential data.

- Moved checklist save, share and export controls beside packing progress. Added an unpacked-only filter that keeps the checklist contents and exports intact.

- Prevented duplicate KWGT dispatches on Android 15 force-stop relaunch, handled disabled receivers, and kept missing formatted fields from displaying a unit by itself.
- Switched SmartScan to Android’s image picker with an eight-image limit, more visible camera access, and accessible batch status.

- Added dedicated KWGT Studio with automatic cached synchronization, connection diagnostics, a searchable formula library, a multi-city builder and 16 text templates.

- Added a KWGT formula library with copyable expressions for every bridge variable and four ready-to-paste Text templates.

- Made saved outfits editable in place, with unavailable and laundry items identified on the outfit card.

- Added accessibility headings to core screens and forecast comparison status announcements. Native widget actions have larger touch targets, and stale widgets prompt for a refresh before giving clothing advice.

- Improved Travel setup with compact city and illustrated activity menus, visible checklist buttons, and accessible packing progress.

- Added experimental direct OpenAI vision through the Responses API. Photo upload requires a restricted personal project key and explicit billing consent. The contract was verified with synthetic responses.

- Corrected KWGT refresh detection so an unchanged cache can still clear expired air-quality readings and stale outfit advice.

- Added compact weather-source selectors, a cached-only comparison option, source timestamps and per-metric paired-hour coverage.
- Made all activity profiles accessible through one illustrated selector. Photo approval now resets when switching AI cost modes, and model selection applies the active route’s ID rules.

- Added persistent Today, Activities, Wardrobe, Travel and Settings destinations. Wardrobe now has dedicated garment, outfit, profile and backup sections. Settings includes a searchable category directory.
- Added a full-page trip planner with date pickers, retained in-progress selections, and explicit forecast coverage and planning assumptions.

- Refined navigation across phone and wider layouts, grouped the Settings actions, and added larger wardrobe illustrations with availability and favorite status.
- Added scan-type photo guidance and a primary image picker in SmartScan, plus a copyable slot temperature formula in KWGT setup.

- Added the optional AI Intelligence Center with per-photo consent, personal credentials, and separate free, potentially billable and local networking modes. Live provider validation is in progress.
- Added English, French and Spanish offline SmartScan for labels and receipts with batch progress, localized field recognition and review before saving.
- Added wardrobe category filters, garment illustrations, an adaptive inventory layout and clearer advice when matching garments are unavailable.
- Added a first-run city action and a cached preview with contrast feedback in native widget configuration.
- Added experimental Mistral support for potentially billable opt-in recognition, on-device speech language selection, and local wardrobe matching by validated product identifiers.
- Added experimental Anthropic Claude and xAI Grok recognition with personal credentials and explicit per-photo billing consent. The routing and provider controls wrap on narrow screens.
- Added widget draft restoration during activity recreation and an action to discard unsaved changes.
- Added source and conflict indicators to wardrobe draft review. Conflicting label fields stay blank for confirmation, and similar suggestions remain separate.
- Reduced repeated wardrobe catalog work and preserved per-widget settings when Android remaps widget IDs and the old local settings are available.

[Development walkthrough](docs/V1.5.1_DEVELOPMENT.md) · [Completion scorecard](docs/V1.5.1_SCORECARD.md)

## 1.5.0 — Personal Wardrobe and Motorcycling Intelligence

- Added local wardrobe profiles, saved outfits, optional photo backups and owned-item suggestions.
- Added offline SmartScan with label and receipt OCR, batch review, optional on-device voice entry and structured product page import. Eligible editions include an opt-in OpenRouter preview constrained to free vision routes.
- Added travel packing, five-level local comfort feedback and a separate Motorcycling activity with named motorcycle setups and weather-related equipment guidance.
- Added opt-in KWGT city, forecast and general outfit variables, with a separate one-time confirmation for sharing favorite item names.
- Added Help & Support, optional editable diagnostic drafts and voluntary Ko-fi support in eligible editions.
- Added GitHub edition update checks and verification. The Samsung, FOSS and Play editions use their distribution channels.

[Complete v1.5.0 release notes](docs/RELEASE_NOTES_1.5.0.md) · [Development and verification status](docs/V1.5_MASTER_COMPLETION.md)

## 1.4.0 — Multi-Source Weather Intelligence

- Added global and saved-location selection of weather sources and models.
- Added eligible NOAA/NWS forecasts and optional independent fallback and official warnings.
- Added activity-window forecast comparisons and ECMWF ensemble spread.
- Added provider provenance and separated CAMS air-quality attribution.
- Isolated cached forecasts by source and location to keep the dashboard, activity planner and native widgets consistent.

[Complete v1.4.0 release notes](docs/RELEASE_NOTES_1.4.0.md)

## 1.3.1 — Visual Refresh

- **Original icon system.** The app ships 82 original vector drawables for weather, garments, footwear, accessories, equipment, activities and controls. Outfit illustrations follow stable catalog IDs, with category illustrations for other items.
- **Today dashboard.** A prominent condition and temperature card leads into compact wind, rain, UV and AQI indicators. The outfit shows distinct items. A horizontally scrollable timeline shows up to 24 hours of available forecasts, and seven-day cards show local dates, conditions and temperature ranges with clear expansion controls.
- **Activities and locations.** Illustrated activity cards and subtype controls make the planner easier to scan. Weather concerns have distinct emphasis. The header, saved-city controls and forecast status distinguish loading, cached weather and errors.
- **Appearance and settings.** Shared Material 3 styling covers light, dark, AMOLED and Android wallpaper colors where available. Settings are grouped by purpose, and system bar contrast follows the active theme.
- **Widgets.** All nine layouts use labeled refresh and settings icons in the chosen foreground color. Per-widget configuration, saved settings and update restoration carry forward.

[Complete v1.3.1 release notes](docs/RELEASE_NOTES_1.3.1.md)

## 1.3.0 — Outdoor & Activity Intelligence

- **Multiple locations.** Search for cities and neighborhoods, reorder or remove saved tabs, select a default independently from your current selection, and follow optional approximate live location. Location IDs and caches are coordinate-based. Existing city and display preferences migrate in place.
- **Today dashboard.** See current and apparent temperature, conditions, wind, precipitation probability, UV and US AQI where available. Expand up to seven local calendar days into morning, afternoon, evening and night. Choose Simple, Balanced or Detailed, Celsius or Fahrenheit, and personal temperature sensitivity.
- **Activity recommendations.** Get layers, footwear, accessories and equipment appropriate to the chosen subtype, exertion and duration. Essential gear stays visible in warm conditions and when forecast fields are missing.
- **Outdoor planner.** Compare contiguous forecast windows of the requested duration, with reasons and concerns based on daylight, precipitation, gusts, visibility, temperature and thunderstorms. Where available, inspect wind direction, dew point, forecast elevation, snow depth, freezing level and sunrise and sunset.
- **Android widgets.** Configure location, activity, layout, units, detail, colors, opacity and font size per instance. Widgets show cached forecast age, support on-demand and background refresh, and open the matching location and activity. Existing widgets restore after app updates.
- **Shared offline engine.** Dashboard, activities, widgets and optional daily notifications draw from the same bundled catalog. Forecast handling uses local calendar dates and supports daylight-saving transitions and missing data. Offline recommendations use saved forecasts.

[Complete v1.3.0 release notes](docs/RELEASE_NOTES_1.3.0.md)

## 1.0.0 — release preparation
- Documentation, licensing, release signing workflow and update checking.
- Reliability and missing-data handling improvements.

## 0.4.0
- Daily summary, layers, expandable days, widget, notifications, saved locations, sharing, AQI, UV and dynamic colors.

## 0.3.0
- Location timeout, search suggestions, weather icons and About.

## 0.2.0
- Persistent preferences, refresh on open and launcher icon.

## 0.1.0
- Initial weather and clothing advisor.
