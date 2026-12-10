# Personalized Smart Wardrobe audit

Research date: **December 10, 2026**. Baseline: released WearCast v1.3.1, tag commit `eb9b99b`. This branch contains designs and an isolated experiment. The app is unchanged.

## Verified baseline

The packaged JSON has schema **1**, **131 unique stable IDs**, 12 activity profiles and 35 variants. The categories are 13 base, 3 middle, 11 outer, 17 lower-body, 23 footwear, 8 socks, 19 accessories and 37 equipment. Roles are 14 essential, 39 conditional and 78 comfort. Records carry activity uses, qualitative weather suitability and explicitly nullable properties. These counts were read from the bundled asset and definitions. [Catalog](../../app/src/main/assets/catalog.json) · [Activity types](../../app/src/main/java/com/wearcast/app/ActivityPlanning.kt) · [Capabilities](../APP_CAPABILITIES.md)

| Component | Verified behavior | Recommended boundary |
| --- | --- | --- |
| ClothingCatalog and MasterCatalog | Validates schema and IDs, and loads a read-only bundled catalog once. | Reuse unchanged as the source of generic templates. Own item IDs in a separate database. |
| RecommendationEngine and Outfit | Uses activity, subtype, exertion, duration, comfort sensitivity and nullable weather. Returns selected catalog items and advice. | Retain generic outfit generation. Add stable slot metadata and an optional matcher downstream. |
| ForecastData and ActivityPlanner | Localized and UTC-aware forecast intervals and optional weather fields. Rules are shared by all activities. The released baseline uses Open-Meteo. | Depend on forecast and activity domain interfaces. Keep providers and image processing out of the matcher. |
| MainActivity and settings | Compose UI backed by SharedPreferences. Separate location preferences and offline caches. | Add an opt-in Wardrobe section later. Keep compact settings in preferences and persistent relationships in Room. |
| Widgets and notifications | Nine RemoteViews layouts, independently configured. WorkManager refresh and shared clothing engine. | Keep existing generic outputs by default. An explicit per-widget profile and redacted outfit summary could follow later. No photo or inference work in workers. |
| Android and dependencies | Android 10 (API 29) minimum, target 35, Compose Material 3, AndroidX Activity and WorkManager. Backup disabled. Apache 2.0 project. | Choose a compatible Room/Kotlin line. Baseline needs no ML, camera or storage permissions for the proposed manual path. Treat each new binary, model and dataset as a separate distribution decision. |

[Recommendation code](../../app/src/main/java/com/wearcast/app/ClothingCatalog.kt) · [PlaceStore](../../app/src/main/java/com/wearcast/app/PlaceStore.kt) · [Build configuration](../../app/build.gradle.kts) · [Privacy](../../PRIVACY.md)

## Feasibility conclusion

Start with local catalog Quick Add and deterministic matching. It can recommend owned items before a photo classifier exists. Use explicit item confirmation for every imported or inferred fact. Android Photo Picker and host camera flows can add optional reference photos without broad media access. Label OCR is likely to offer better practical value than broad image classification for fabric and care text, but its usefulness and the permissive distribution path still need measured validation.

**Verified:** released package, schema, counts and dependencies above. **Assumptions:** manual Quick Add needs fewer corrections than image-first entry, and a local matching stage preserves the existing weather behavior. **Unresolved:** usable accuracy on household photos, model and training-data rights for target garment classes, package-size budget and support across representative Android devices. The [offline feasibility report](OFFLINE_AI_FEASIBILITY.md) describes the limited desktop probe and the proposed Android evaluation.

## Review package

- [Local database and lifecycle](WARDROBE_DATABASE_ARCHITECTURE.md)
- [Recognition and optional cloud comparison](CLOTHING_RECOGNITION_AI_COMPARISON.md) · [CSV matrix](CLOTHING_RECOGNITION_MATRIX.csv)
- [Offline feasibility and recognition probe](OFFLINE_AI_FEASIBILITY.md)
- [Owned-item recommendation engine](WARDROBE_RECOMMENDATION_ENGINE.md)
- [UI proposal and original mockups](WARDROBE_UI_UX_PROPOSAL.md)
- [v1.5 decision proposal](V1.5_IMPLEMENTATION_PROPOSAL.md) · [Future roadmap](WARDROBE_FUTURE_ROADMAP.md)
- [Hybrid architecture](HYBRID_WARDROBE_ARCHITECTURE.md) · [Unified entry methods](SMARTSCAN_ENTRY_METHODS.md)
- [AI opportunity assessment](AI_OPPORTUNITIES_ASSESSMENT.md) · [Technology and cost matrix](AI_TECHNOLOGY_COMPARISON.csv)
- [Personalized engine design](PERSONALIZED_ENGINE_DESIGN.md) · [Final recommendation and approval choices](V1.5_FINAL_RECOMMENDATION.md)
- [Consolidated PDF](WEARCAST_WARDROBE_RESEARCH.pdf)
