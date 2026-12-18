# WearCast clothing and equipment catalog

## v1.6.7 candidate audit

The candidate preserves all 797 identifiers and legacy functional properties. Its 101 descriptive family groupings support browsing, not weather-equivalence claims. It adds explicit display slots, 59 records with positive generic coverage metadata and 560 reviewed visual associations. The 17 caution notes remain separate from possible materials. See the [candidate audit](V1.6.7_CATALOG_AUDIT.json), [catalog dispositions](V1.6.7_CATALOG_DISPOSITION.csv) and [candidate guide](PERSONAL_CLOTHING_INTELLIGENCE.md). The public release remains v1.6.6.

## v1.6.5 audit

The 314 baseline IDs and all their recorded fields survive unchanged. The [mapping](STYLE_MAPPING.csv) accounts for 505 seed rows, including 25 enrichments, 476 new types and four merged names. Seven additional transitional, summer, monsoon and winter garments bring the increase to 483. Run `python3 tools/style_catalog.py` to reproduce the asset and mapping and `python3 tools/audit_style_catalog.py` with full history to verify it. The unchanged schema accepts optional style metadata. Absent properties decode as unknown. New entries never enter the legacy activity matching lists.

Storage categories include 196 base (including one-piece primary garments), 146 lower, 85 footwear, 26 socks, 52 middle, 93 outer, 99 accessory and 100 equipment records. Affinity metadata covers 365 shared, 117 women’s and 26 men’s entries. The other 289 retain their previous roles. Season tags guide mild and hot weather selection without using calendar months. Insulated, specialized and storm layers follow the original safety rules.

Shalwar kameez, suit trousers, a midweight crewneck sweatshirt and a thermal base top contribute aliases to canonical types. Five shared display names overlap motorcycle records, including Balaclava. Recognition favors ordinary garments in these collisions. Verify protective equipment independently. Material hints are possibilities only. Unknown cuts cannot satisfy strict coverage. Sets, overlays, swimwear and underlayers stay available for manual wardrobe use without automatically replacing primary layers.

## Runtime catalog

The bundled JSON catalog contains 797 unique items. Each stable identifier represents a generic item type for layering, weather protection, footwear or equipment. Schema 1 uses explicit nulls for uncertain attributes. Property labels are qualitative and do not specify measured ratings or guarantee product performance.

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
| Motorcycling | 181 |

23 additional baseline items are selected by shared weather rules. Coverage tests check every subtype in cold, wet, hot and missing forecasts. Catalog items may be shared across profiles. Clothing categories are ordered by layer and equipment is shown separately. Essential items stay present regardless of forecast coverage.

The engine uses the provider’s apparent temperature when available and the measured temperature otherwise. Personal sensitivity shifts qualitative clothing thresholds by three Celsius degrees. Exertion changes the layering choices around those thresholds. Wind, humidity, rain and UV affect shell, moisture and protection choices. The engine does not apply a second wind-chill or heat-index calculation. Long outings and resting variants receive additional dry-layer or insulation guidance. These rules are product heuristics, with no claimed physiological validation.

Planner comparisons consider daylight, precipitation chance, gusts, visibility, temperature and thunderstorms over contiguous hourly samples. Thresholds are practical comparison criteria and carry no safety certification. Provider data are attributed to Open-Meteo under CC BY 4.0. Review the [Forecast API](https://open-meteo.com/en/docs) and [service terms](https://open-meteo.com/en/terms).

The catalog text and UI color choices are original WearCast materials. Weather glyphs render with system fonts. Existing product screenshots and icon remain part of WearCast. This snapshot uses no external activity photographs.
