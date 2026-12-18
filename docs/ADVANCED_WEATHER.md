# Advanced Weather Intelligence

WearCast v1.6.6 (build 18) adds progressive access to weather measurements while keeping **What to Wear Now** and existing activity, wardrobe and travel advice in place. The GitHub edition uses the existing ten forecast choices and independent Open-Meteo/CAMS air data plus optional official NWS warnings. Weather calculations never use AI or API credentials.

## Weather Details and Snapshot

1. Select a saved city on Home, then open **Weather details** beneath the current weather summary. The same destination is reachable from **Settings → Weather Intelligence → Weather details and optional data**.
2. Expand Temperature & comfort, Wind intelligence, Rain & snow, Atmosphere, Air quality, Sun & daylight, Moon intelligence, Official warnings or Source. The cached forecast source and timezone appear above the measurements. The hourly chart and numeric list keep missing intervals blank. Choose Daily for seven local dates.
3. In **Wind intelligence**, optionally enter your travel heading in true-north degrees (0–359). WearCast computes headwind, tailwind and crosswind from the sustained hourly forecast and the supplied heading. Clear the heading whenever you wish. No route or location tracking is added by this control.
4. Optionally enable additional forecast measurements or CAMS air quality and pollen. Each preference is per selected location. A refresh may use an extra existing-provider call for each group. Central European Best Match may also request a small lightning-potential series. Turning the group off removes its cached supplementary fields. The basic forecast remains independent of optional failures.
5. In **Settings → Personalization Center**, enable Weather Snapshot and choose up to eight fields. Use the accessible move controls to reorder the fields. The card stays below clothing recommendations and can be moved or hidden in Custom mode. Existing dashboard preferences are preserved and the snapshot is off for an upgraded installation.

### Weather and source interpretation

- The app exposes hourly measurements, full-day statistics only when sufficient data is present, source and update information, regional pollen and pollutant values, and solar/lunar geometry. Model-based forecasts and station observations differ in origin and time. Values are unavailable when the selected model, region, or cached interval lacks coverage. Real zero is retained.
- Precipitation amounts describe precipitation water equivalent over the forecast interval. Snow depth and snowfall length are different measurements. NWS period totals spanning multiple hours are not divided into invented hourly amounts. Snowfall limit and freezing level represent different heights above mean sea level.
- Derived wind chill and heat index use NOAA reference formulas in their applicable domains. Frost point uses Magnus saturation-vapor-pressure equations over liquid water and ice. Displayed values do not alter the existing deterministic clothing engine's apparent-temperature input. Wind trend and component calculations use the cached forecast; neither CAPE nor model lightning potential constitutes an official warning.
- Air quality comes from modeled Open-Meteo/CAMS data, with separate US and European AQI units. Regional pollen availability varies with season. The existing US AQI clothing context stays in place.
- Local solar and lunar calculations use Astronomy Engine 2.1.19 (MIT, Don Cross). Estimated events assume a smooth horizon and standard conditions. Cloud cover, terrain and buildings affect visibility. High-latitude dates may have no sunrise, sunset, or lunar rise/set. The source labels distinguish calculated astronomy from provider values. Golden hour uses −4° to +6° solar altitude, blue hour −6° to −4°.

Reference sources: [Open-Meteo forecasts](https://open-meteo.com/en/docs), [CAMS air quality](https://open-meteo.com/en/docs/air-quality-api), [NWS API](https://www.weather.gov/documentation/services-web-api), [NOAA wind chill](https://www.weather.gov/safety/cold-wind-chill-chart), [NOAA heat index](https://www.wpc.ncep.noaa.gov/html/heatindex_equation.shtml), [NPL humidity calculations](https://www.npl.co.uk/resources/q-a/dew-point-and-relative-humidity), [USNO definitions](https://aa.usno.navy.mil/faq/RST_defs), [Astronomy Engine](https://github.com/cosinekitty/astronomy/tree/v2.1.19).

## Native weather widgets

The nine legacy layouts remain available. The nine weather-only presets include Compact Weather, Wind Intelligence, Atmospheric Conditions, Rain & Snow, Air Quality, Sun & Daylight, Moon Intelligence, Weather Forecast and Custom Weather. Use the existing launcher widget configuration for city, units, colors and font. Custom Weather lets you choose up to six measurements. Values come from the shared forecast cache. The new weather-only layouts do not display clothing or wardrobe entries. Use an appropriately sized launcher grid for the chosen content.

## KWGT Studio

Open **Settings → Widgets and KWGT → Open KWGT Studio**. The city-slot namespace and legacy keys remain compatible. The Formula Library and official website have 392 city-slot variable definitions and 31 editor templates, including the original 45 variables and 16 templates. The wardrobe/test namespaces remain separate.

1. Enable sharing and choose saved city slots 1–3. Choose **Weather only** for weather without general outfit advice or personal favorites.
2. Enable Advanced cached weather to send the new scalar groups. Optional data must already be present in the corresponding city cache. No network request is initiated by KWGT sharing.
3. Optionally export 6, 12 or 24 hours, plus seven local dates. Select forecast temperature units. Hourly icons are supported in six- and twelve-hour mode to keep the broadcast bounded. Each hour keeps its expected chronological index and each daily key keeps its local date, even when a measurement is missing. Daily high/low require full-day coverage.
4. Select **Formula library**, search by field, copy a formula or use the Builder and Templates. Examples: `$br(wearcast1,pressure_msl_hpa)$`, `$br(wearcast2,moon_phase)$`, `$br(wearcast3,h01_temp_c)$`, `$br(wearcast1,d01_high_c)$`. Review units and missing-value behavior. A valid zero displays as zero, missing values are empty.
5. Use **Send cached data** or opt in to automatic sync. Turning off sharing requests clearing previously sent values; values stored independently by KWGT may need clearing within that application.

The [online KWGT formula builder](https://roshanravan.omg.lol/WearCast/#kwgt) creates formula text using the same public registry and never accesses your weather, location, wardrobe or API keys. Real portable `.kwgt` imports depend on Kustom's external export/import capabilities; the supplied templates are editor recipes.

[Field disposition](V1.6.6_FIELD_DISPOSITION.csv) · [Provider capability audit](V1.6.6_PROVIDER_CAPABILITIES.csv) · [Acceptance tracker](V1.6.6_DEVELOPMENT.md) · [Earlier widget guide](WIDGET_GUIDE.md) · [Secure backup guide](SECURE_SETTINGS_BACKUP.md)
