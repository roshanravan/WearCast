# WearCast v1.3.0 — Outdoor & Activity Intelligence

WearCast now helps you decide what to wear, what to bring and when to head out. Created by **Farshid Roshanravan**. Free and open source under Apache 2.0, with no ads, account or subscription.

## Changes since v1.0.1

- **Multiple locations.** Search for cities and neighborhoods, reorder or remove saved tabs, select a default independently from your current selection, and follow optional approximate live location. Location IDs and caches are coordinate-based. Existing city and display preferences migrate in place.
- **Today dashboard.** See current and apparent temperature, conditions, wind, precipitation probability, UV and US AQI where available. Expand up to seven local calendar days into morning, afternoon, evening and night. Choose Simple, Balanced or Detailed, Celsius or Fahrenheit, and personal temperature sensitivity.
- **Activity recommendations.** Get layers, footwear, accessories and equipment appropriate to the chosen subtype, exertion and duration. Essential gear stays visible in warm conditions and when forecast fields are missing.
- **Outdoor planner.** Compare contiguous forecast windows of the requested duration, with reasons and concerns based on daylight, precipitation, gusts, visibility, temperature and thunderstorms. Where available, inspect wind direction, dew point, forecast elevation, snow depth, freezing level and sunrise and sunset.
- **Android widgets.** Configure location, activity, layout, units, detail, colors, opacity and font size per instance. Widgets show cached forecast age, support on-demand and background refresh, and open the matching location and activity. Existing widgets restore after app updates.
- **Shared offline engine.** Dashboard, activities, widgets and optional daily notifications draw from the same bundled catalog. Forecast handling uses local calendar dates and supports daylight-saving transitions and missing data. Offline recommendations use saved forecasts.

## Catalog and activities

The offline catalog contains **131 unique entries** across **12 activity profiles** and **35 subtypes**. It includes 75 clothing and footwear entries, 19 accessories and 37 equipment entries. Across all categories, 14 entries are designated essential, 39 conditional and 78 comfort. [Catalog coverage and rules](https://github.com/roshanravan/WearCast/blob/v1.3.0/docs/CATALOG.md)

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

## Widget layouts

Original legacy, Minimal, Clothing Layers, Daily Planner, Detailed Dashboard, AMOLED, Transparent Compact, Cycling and Hiking.

## Compatibility and limitations

Android 10 or newer. Package com.wearcast.app, version code 7. The production-signed APK supports an in-place upgrade of the official v1.0.1 installation. An existing debug installation requires a separate clean install.

Forecast fields vary by region and model. Cached advice can become stale. Recommendations use qualitative rules, and planner windows compare general conditions at the selected location. Check official alerts and local conditions for route, trail, ice, avalanche and severe-weather decisions. Launcher dimensions, background refresh and notification delivery are approximate. Live widgets use last known coordinates. My Wardrobe, camera identification, label OCR and optional AI integration remain future proposals.

Automated verification covered debug and release builds, lint, 12 unit tests and three instrumentation tests each on Android 10 and 15 emulators. Emulator checks covered the debug-signed v1.0.1 upgrade, offline migration and widget restoration and refresh.

Download the signed APK and the accompanying SHA-256 checksum from the release assets.
