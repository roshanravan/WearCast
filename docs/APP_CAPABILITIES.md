# WearCast application capabilities

The sections below preserve the v1.4.0 baseline. WearCast v1.5.0 retains those capabilities and adds the features in the next section. The [signed v1.5 verification report](V1.5_RELEASE_READINESS.md) lists the current activity variants and catalog totals. See the [screenshot index](SCREENSHOT_ARCHIVE.md) for version-specific evidence.

## v1.6.0 development inventory

The development catalog contains 314 records. The app loads 24 base layers, 14 middle layers, 34 outer layers, 31 lower-body garments, 35 footwear types, 16 sock types, 60 accessories and 100 equipment records. These counts come from the shipped JSON categories. The existing 13 activity profiles and nine native layouts remain in the GitHub edition.

The [development walkthrough](V1.6.0_USER_GUIDE.md) documents the current-time outfit, daily timeline, precautions, typography, Live and Smart Clothing Alerts. The [acceptance record](V1.6.0_DEVELOPMENT.md) distinguishes tests and genuine development captures from final signed-device acceptance. The [KWGT registry](KUSTOM_VARIABLE_REFERENCE.md) lists the added fields and their conditions.

## Additions in v1.5.0

| Capability | Released behavior and boundaries |
| --- | --- |
| Catalog and activities | 312 clothing and equipment records, 13 activity profiles and 15 Motorcycling variants. The motorcycling planner has named setups, wind/exposure inputs and protection, rest and luggage reminders. Route weather and measured shielding remain future work. |
| Wardrobe and profiles | Local inventories, garments, quantities, availability, favorites, photos, outfit records and optional owner-item matching. Versioned JSON backup and restore, optional photos and selected preferences, and inventory CSV export. |
| SmartScan | English offline label OCR, candidate receipt lines, QR/EAN decoding, review-first batch entry, device-dependent offline speech and structured product imports. Experimental OpenRouter is opt-in in eligible editions with route restrictions. |
| Personalization | Profile-scoped manual sensitivity and opt-in comfort feedback. Compatible repeated feedback can suggest a removable layer. Reset and disable controls are available. |
| Packing | Editable multi-destination and household checklists with planned activities, laundry and available garments. Weather coverage and general preparation are distinct. |
| Launcher and updates | Nine native layouts and an opt-in KWGT bridge. The GitHub edition discovers and verifies updates. Store-specific builds use managed channels. |
| Support | Settings and About show Help & Support, editable opt-in diagnostics, feedback destinations and Ko-fi in eligible editions. |

[Illustrated v1.5 walkthrough](V1.5_QUICK_START.md) · [Implementation and limitations](V1.5_FEATURE_IMPLEMENTATION_MATRIX.md).

## Today and locations

- Today displays current temperature, feels-like temperature and a condition from the chosen forecast source. Balanced and Detailed show wind, today's maximum hourly precipitation probability and UV, and available US AQI. They also include a horizontally scrollable hourly timeline of up to 24 forecast samples with local time, condition, temperature and available rain probability.
- The outfit card lists recommended garments and equipment by role. In v1.3.1, the illustration follows each item's stable catalog ID or category. Advice can be shared via Android's share sheet. Simple limits the visible outfit category groups. Balanced adds weather and outfit details. Detailed includes additional advice in expanded day periods.
- Up to seven local calendar dates expand into morning, afternoon, evening and night. Daily cards show the dominant available condition and temperature range. Clock labels use the selected location's timezone, including DST transitions.
- Search resolves place names via Open-Meteo geocoding with Android Geocoder as an additional source where available. Save locations, select them from tabs, choose a separate default, move a location up or remove it. Approximate device location is optional.
- The refresh action and pull to refresh use the selected location. City caches use coordinate keys. The live cache has its own namespace. Saved forecast data remain available offline, with an update time and stale indicator. Removing a city removes its cache. Existing v1.0.1 data migrate into the current schema.
- The home screen includes settings, privacy and license information, an About screen with attribution, and a GitHub release check. No accounts, subscriptions, ads or analytics.

## Activities and variants

| Profile | Implemented variants |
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

## Catalog and recommendation engine

The bundled schema-versioned JSON contains **131 unique items**, spanning **12 activities and 35 variants**. Its eight category counts are Base 13, Middle 3, Outer 11, Lower 17, Footwear 23, Socks 8, Accessories 19 and Equipment 37. The 75 clothing and footwear items include all six clothing categories. Roles are 14 essentials, 39 conditional and 78 comfort. Some items belong to several activities. Weather-dependent generic items can be selected outside a profile-specific list. [Catalog documentation](CATALOG.md)

| Inputs | Behavior |
| --- | --- |
| Location, local date and available hourly samples | Scope the weather and timeframe supplied to the engine. |
| Personal comfort | Feel Cold, Normal or Feel Warm shifts the qualitative layer choice. |
| Activity, variant, exertion and duration | Affect baseline needs, ventilation, exposure and rest guidance. |
| Apparent or measured temperature, humidity, rain, wind/gusts, UV, snow and daylight | Affect warmth, shells, protection and explanatory advice when relevant. |
| Stable master catalog IDs | Resolve individual items, categories, compatibility and roles. |

The engine returns a structured outfit and a list of practical tips. Clothing includes base, middle and outer layers, lower-body clothing, footwear and socks. Accessories and equipment are grouped separately. Essential gear can remain visible when weather fields are absent. The same engine serves the planner, home screen, native widgets and daily advice.

## Planner

- Choose a supported activity and variant, light/moderate/intense exertion and 30 minutes, 1, 2, 4, 8, 12 or 24 hours. Set a local start date and time. The selected location is shared with Today.
- Inspect advice for that start or select up to three suggested nonoverlapping windows. Windows require contiguous hourly coverage for the selected duration. The planner compares precipitation probability, gusts, visibility, heat/cold, daylight and forecast thunderstorm codes.
- The planner marks incomplete and stale data. It handles DST gaps and offers the second local occurrence when the clock goes back. Where values exist, details show gusts, direction, visibility, dew point, snow depth, freezing level, grid elevation and daylight times.
- Suggested windows concern the forecast location and stated duration. WearCast has no route or live trail, ice or avalanche condition model.

## Widgets and personalization

The native Android launcher offers **Original Legacy, Minimal, Clothing Layers, Daily Planner, Detailed Dashboard, AMOLED, Transparent Compact, Cycling and Hiking**. Configure each widget's location (follow app, default, saved city or last known live location), activity, layout, Fahrenheit/Celsius, Simple/Balanced/Detailed, background RGB/ARGB and opacity, foreground RGB/ARGB and font size. Tap a widget to open its location and activity. Refresh and settings have separate controls. Cache age is displayed. WorkManager refresh depends on connectivity and Android scheduling.

App preferences include Fahrenheit/Celsius, Feel Cold/Normal/Feel Warm, dashboard detail, follow-system/light/dark/AMOLED, Android 12+ wallpaper colors, and optional daily advice at a chosen time. Daily advice uses the default saved city or last known live coordinates. Notification permission is required where Android enforces it.

## Tutorial boundaries

- Forecast and AQ field availability varies by region and upstream model. Offline advice can become stale. Weather conditions and planning indicators are general guidance and do not replace official alerts.
- Catalog properties are qualitative and item types are generic. Roof, shade, trail and exact terrain conditions can differ from a forecast grid. My Wardrobe and optional clothing-entry features are in separate v1.5 development. Additional weather providers remain subject to feasibility and approval.
- Widget sizes, refresh timing and scheduled notification delivery vary by Android device and launcher. An unconfigured or removed city can leave a widget without weather until a valid location is selected.
- The app supports Android 10 and newer. Full physical-device, TalkBack and all launcher combinations are outside the verification performed for this inventory.

## Weather Intelligence in v1.4

WearCast 1.4 also includes independent US forecasts, selectable Open-Meteo models, opt-in fallback and warnings, and activity-window comparisons. [Feature scope and limits](WEATHER_INTELLIGENCE.md).
