# WearCast development roadmap

## Released in [v1.3.0 — Outdoor & Activity Intelligence](https://github.com/roshanravan/WearCast/releases/tag/v1.3.0)

- Coordinate-based saved city tabs, independent default selection, reorder and removal, approximate live location, independent weather caches and migration from v1.0.1.
- A Today dashboard with three detail modes, seven local forecast days and four day periods.
- A shared offline catalog and recommendation engine covering 12 activity profiles, with exertion, duration, start time and subtype controls.
- An outdoor planner that compares contiguous forecast windows and explains the forecast factors, gaps and staleness.
- Nine independently configurable native widget layouts with cached advice, refresh and deep links.
- Android 10+ compatibility, existing package and signing identity, and continued free, ad-free and account-free use.

See the [changelog](CHANGELOG.md), [catalog coverage](docs/CATALOG.md) and [development checkpoint](DEVELOPMENT_CHECKPOINT.md).

## Future development

- My Wardrobe with private personalized clothing databases, recommendations from owned items and family wardrobe profiles.
- Camera and gallery identification, clothing-label OCR and optional AI providers, with user confirmation and consent.
- Travel packing assistance, comfort feedback and wardrobe availability.
- KWGT and KLWP integration, Wear OS, and evaluation of Google Play and F-Droid distribution.

The [master development specification](AI_DEVELOPMENT_PLAN.md) records the original approved scope. [Suggestions and architectural tradeoffs](SUGGESTIONS.md) remain available for future decisions.

## Released in v1.4.0

Included in v1.4.0: Open-Meteo model selection, independent NOAA/NWS forecasts, optional fallback and warnings, forecast comparison and ECMWF ensemble spread. Further work includes broader regional providers, key handling subject to access terms and independent accuracy studies.

## v1.5 development and distribution

The development build isolates manual temperature sensitivity for local wardrobe profiles. The default profile keeps existing preference values for app advice, widgets and reminders. See the [feature implementation matrix](docs/V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) for open work and practical acceptance.

Samsung Galaxy Store is the first distribution priority and F-Droid is second. GitHub Releases and Obtainium remain supported. Google Play and IzzyOnDroid submissions are deferred. [Distribution readiness and submission packages](DISTRIBUTION_READINESS.md)

After v1.5 feature acceptance, capture the verified app across devices and themes, document all settings and widgets, produce illustrated walkthroughs and build the platform-specific media kit. [Visual production scope and regeneration workflow](docs/V1.5_VISUAL_PRODUCTION.md)
