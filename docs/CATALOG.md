# WearCast clothing and equipment catalog

The bundled JSON catalog contains 131 unique items. Each stable identifier represents a generic item type for layering, weather protection, footwear or equipment. Schema 1 uses explicit nulls for uncertain attributes. Property labels are qualitative and do not specify measured ratings or guarantee product performance.

| Activity | Profile and subtype items |
| --- | ---: |
| Everyday | 4 |
| Walking | 8 |
| Cycling | 19 |
| Hiking | 16 |
| Running | 13 |
| Camping | 11 |
| Fishing | 14 |
| Winter Sports | 13 |
| Golf | 7 |
| Outdoor Work | 6 |
| Photography | 9 |
| Leisure | 5 |

21 additional items are selected by shared weather rules. Coverage tests check every subtype in cold, wet, hot and missing forecasts. Catalog items may be shared across profiles. Clothing categories are ordered by layer and equipment is shown separately. Essential items stay present regardless of forecast coverage.

The engine uses the provider’s apparent temperature when available and the measured temperature otherwise. Personal sensitivity shifts qualitative clothing thresholds by three Celsius degrees. Exertion changes the layering choices around those thresholds. Wind, humidity, rain and UV affect shell, moisture and protection choices. The engine does not apply a second wind-chill or heat-index calculation. Long outings and resting variants receive additional dry-layer or insulation guidance. These rules are product heuristics, with no claimed physiological validation.

Planner comparisons consider daylight, precipitation chance, gusts, visibility, temperature and thunderstorms over contiguous hourly samples. Thresholds are practical comparison criteria and carry no safety certification. Provider data are attributed to Open-Meteo under CC BY 4.0. Review the [Forecast API](https://open-meteo.com/en/docs) and [service terms](https://open-meteo.com/en/terms).

The catalog text and UI color choices are original WearCast materials. Weather glyphs render with system fonts. Existing product screenshots and icon remain part of WearCast. This snapshot uses no external activity photographs.
