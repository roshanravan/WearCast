# WearCast development roadmap

## Released in [v1.3.0 — Outdoor & Activity Intelligence](https://github.com/roshanravan/WearCast/releases/tag/v1.3.0)

- Coordinate-based saved city tabs, independent default selection, reorder and removal, approximate live location, independent weather caches and migration from v1.0.1.
- A Today dashboard with three detail modes, seven local forecast days and four day periods.
- A shared offline catalog and recommendation engine covering 12 activity profiles, with exertion, duration, start time and subtype controls.
- An outdoor planner that compares contiguous forecast windows and explains the forecast factors, gaps and staleness.
- Nine independently configurable native widget layouts with cached advice, refresh and deep links.
- Android 10+ compatibility, existing package and signing identity, and continued free, ad-free and account-free use.

See the [changelog](CHANGELOG.md), [catalog coverage](docs/CATALOG.md) and [development checkpoint](DEVELOPMENT_CHECKPOINT.md).

## Released in v1.5.0

- Local wardrobe profiles, outfits, owned-item matching, SmartScan, packing and comfort feedback.
- Motorcycling with riding variants, named setups, weather precautions and protection recommendations.
- Opt-in KWGT data sharing, GitHub release updates and Help & Support.

## Recommended v1.5.1 maintenance

- Run the signed device checklist on the Galaxy S25 Ultra, Galaxy Z Fold and tablet. Record 16 KiB ARM64 behavior and both foldable display states.
- Expand recognition testing with diverse labels and receipts, and validate qualified OpenRouter routes with private test credentials.
- Verify portable KWGT preset import and export. Resolve differences between local signing inputs and the F-Droid recipe before any store submission.

Future work includes KLWP, Wear OS and provider expansion. Google Play and IzzyOnDroid submissions remain deferred.

The [master development specification](AI_DEVELOPMENT_PLAN.md) records the original approved scope. [Suggestions and architectural tradeoffs](SUGGESTIONS.md) remain available for future decisions.

## Released in v1.4.0

Included in v1.4.0: Open-Meteo model selection, independent NOAA/NWS forecasts, optional fallback and warnings, forecast comparison and ECMWF ensemble spread. Further work includes broader regional providers, key handling subject to access terms and independent accuracy studies.

## Distribution preparation

The development build isolates manual temperature sensitivity for local wardrobe profiles. The default profile keeps existing preference values for app advice, widgets and reminders. See the [feature implementation matrix](docs/V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) for open work and practical acceptance.

Samsung Galaxy Store is the first distribution priority and F-Droid is second. GitHub Releases and Obtainium remain supported. Google Play and IzzyOnDroid submissions are deferred. [Distribution readiness and submission packages](DISTRIBUTION_READINESS.md)

The GitHub gallery contains reviewed emulator captures and editable campaign artwork. Physical captures and final edition-specific store media are tracked separately. [Visual production scope and regeneration workflow](docs/V1.5_VISUAL_PRODUCTION.md)
