# WearCast master roadmap

[WearCast v1.6.8](https://github.com/roshanravan/WearCast/releases/tag/v1.6.8) is the stable public GitHub baseline. The milestones below are approved for planning and research. Implementation, paid infrastructure, ports and publication require separate authorization.

## Released baseline

- v1.3.0 established saved cities, independent forecast caches, outdoor planning and nine native widgets. v1.3.1 refreshed the visual system.
- v1.4.0 introduced selectable Open-Meteo models, eligible NOAA/NWS forecasts and warnings, independent fallback, comparison and ensemble spread.
- v1.6.0 adds current-time clothing, daily transitions, carry and safety guidance, WearCast Live, Smart Clothing Alerts and typography controls. [Release notes](docs/RELEASE_NOTES_1.6.0.md)
- v1.5.0 added local wardrobe profiles and outfits, offline SmartScan, packing, comfort feedback, motorcycling, an opt-in Kustom bridge, support and GitHub update discovery. Its OpenRouter preview still uses the release's restricted routing. [Release history](docs/RELEASE_HISTORY.md) · [v1.5 evidence](docs/V1.5_RELEASE_READINESS.md)

| Phase | Planning focus |
| --- | --- |
| [v1.5.1](docs/roadmap/V1.5.1.md) | Optional multi-provider AI, SmartScan refinement, application-wide UI modernization, independent Wardrobe and Travel screens, searchable Settings, KWGT Studio and widget portability, compatibility and distribution gates. [GitHub release readiness](docs/V1.5.1_GITHUB_RELEASE_READINESS.md) · [Comprehensive scorecard](docs/V1.5.1_SCORECARD.md). |
| [v1.6.0](docs/roadmap/V1.6.0.md) | Weather-adaptive clothing and equipment, current and daily context, WearCast Live, widgets and typography. [GitHub acceptance and deferred distribution](docs/V1.6.0_DEVELOPMENT.md). |
| [v1.6.7](docs/development/clothing-catalog-refinement/DEVELOPMENT_PLAN.md) | Personal Clothing & Style Intelligence: approved seven-proposal scope (catalog families, fabric reference, aesthetics/mood, outfit compatibility, convenience, color and recommendation priority); released and verified on GitHub, including signed upgrade acceptance. |
| [v1.7.0](docs/roadmap/V1.7.0.md) | GPX route weather, motorcycle exposure and luggage, richer travel packing and optional calendar research. |
| [v1.8.0](docs/roadmap/V1.8.0.md) | Tasker, shortcuts, reminders, Kustom integrations and privacy-scoped connectivity. |
| [v2.0.0 and beyond](docs/roadmap/V2.0.0.md) | Wear OS, optional encrypted synchronization, iOS and desktop/web feasibility. |

## Permanent policy

WearCast’s core stays free, open source, ad-free, account-free and independent of AI. Future AI may use user-configured free, paid or local routes. The user decides whether to share data or incur costs. Deterministic weather, warnings and equipment protections remain authoritative. [AI architecture](docs/AI_ARCHITECTURE.md) · [Provider matrix](docs/AI_PROVIDER_MATRIX.md) · [Privacy and AI](docs/PRIVACY_AND_AI.md)

[Master feature registry](docs/MASTER_FEATURE_REGISTRY.md) · [Machine-readable registry](docs/MASTER_FEATURE_REGISTRY.json) · [Deferred work](docs/DEFERRED_FEATURES.md) · [Release strategy](docs/RELEASE_STRATEGY.md) · [Original development plan](AI_DEVELOPMENT_PLAN.md) · [Historical suggestions](SUGGESTIONS.md)

## v1.6.2 settings and Locations

The GitHub patch adds settings JSON export and redesigned saved-city controls. The [settings guide](docs/V1.6.2_SETTINGS.md) explains the exported fields and credential boundary. The [official showcase](https://roshanravan.omg.lol/WearCast/) hosts the screenshot gallery and current KWGT formula reference.

## Approved Experience & Personalization milestone (v1.6.1 stable, physical acceptance deferred)
[Development blueprint](docs/development/experience-personalization/MASTER_DEVELOPMENT_PLAN.md) · [Checkpoint tracker](docs/development/experience-personalization/CHECKPOINTS.md). Three navigation styles, clothing-first Home, dashboard personalization, onboarding, adaptive layouts and Notification Studio. The v1.7+ roadmap remains unchanged. See [verification and open gates](docs/development/experience-personalization/ACCEPTANCE.md).

## Interactive Visual Showcase & Documentation

Deferred for separate authorization. Potential work includes organized device, theme and navigation galleries, a carousel, a dedicated GitHub Pages showcase, demonstrations, animated previews, videos and improved visual tutorials. Keep historical galleries intact.

## SmartScan 2.0 (v1.6.3)

[SmartScan 2.0 audit and implementation tracker](docs/SMARTSCAN_2_DEVELOPMENT.md) records the owner-approved garment recognition and editor improvements, with independent verification and external dependencies. [Release notes](docs/RELEASE_NOTES_1.6.3.md) and [usage guide](docs/SMARTSCAN_2_USER_GUIDE.md) describe the new workflow. Gemini grounding is an optional integration subject to provider account eligibility and rate/quota limits.

## Secure Backup & Restore (v1.6.4)

Owner-authorized incremental GitHub release. [Secure backup guide](docs/SECURE_SETTINGS_BACKUP.md) · [Acceptance tracker](docs/V1.6.4_DEVELOPMENT.md). Standard exports remain available and complete encrypted backups enable selective migration of configuration and credentials. No new gallery screenshots are needed.

## Personal Style & Comfort (v1.6.5)

Profile preferences, occasion selection, coverage and catalog expansion. [User guide](docs/PERSONAL_STYLE.md) · [Approved plan](docs/development/personal-style-comfort/DEVELOPMENT_PLAN.md) · [Catalog mapping](docs/STYLE_MAPPING.csv) · [Release evidence](docs/V1.6.5_DEVELOPMENT.md)

Travel and Outdoor Intelligence remains scheduled for v1.7.0. Later milestones retain their existing scope.

## Advanced Weather Intelligence (v1.6.6)

Owner approved all 15 design/feature decisions on 2026-12-18. Keep clothing-first Home and existing sources; add optional customizable Weather Snapshot and Weather Details, advanced wind/atmospheric/precipitation measurements, air quality and regional pollen, validated offline Sun & Moon calculations, dashboard and native weather widget customization, weather-only KWGT sharing and additive variables/templates, parity with the online KWGT formula builder, opt-in data groups and cache optimization. Existing preferences/wardrobe data/formulas/widgets, free-service policy, model IDs and permanent signer remain intact. No new weather provider. Implementation/publication initiated separately through Codex; only materially changed screens get new screenshots. This planning package is not release evidence and does not displace v1.7+.

[Development plan](docs/development/advanced-weather-intelligence/DEVELOPMENT_PLAN.md) · [Data/API matrix](docs/development/advanced-weather-intelligence/DATA_FIELD_MATRIX.csv) · [API/data architecture](docs/development/advanced-weather-intelligence/API_AND_DATA_ARCHITECTURE.md) · [UI/widgets](docs/development/advanced-weather-intelligence/UI_WIDGET_SPEC.md) · [KWGT contract](docs/development/advanced-weather-intelligence/KWGT_STUDIO_CONTRACT.md) · [Acceptance gates](docs/development/advanced-weather-intelligence/ACCEPTANCE_RELEASE.md).

[Implementation and acceptance tracker](docs/V1.6.6_DEVELOPMENT.md) · [Advanced Weather guide](docs/ADVANCED_WEATHER.md) · [Provider capability audit](docs/V1.6.6_PROVIDER_CAPABILITIES.csv). v1.7.0 and later scope is preserved.

## Clothing Catalog & Recommendation Refinement (v1.6.7 development)

Owner-requested planning documentation, 2026-12-18. Audit/enrich existing 797 stable IDs, family and presentation metadata, strict/flexible preferences, clear layering, all-season coverage and conservative weather-equivalent personalization. Keep v1.6.6 stable; this documentation commit does not authorize any implementation, build or release. No v1.7+ scope or store submission change.

[Development plan](docs/development/clothing-catalog-refinement/DEVELOPMENT_PLAN.md) · [Static audit](docs/development/clothing-catalog-refinement/STATIC_AUDIT.md) · [Catalog/engine specification](docs/development/clothing-catalog-refinement/CATALOG_AND_ENGINE_SPEC.md) · [Acceptance gates](docs/development/clothing-catalog-refinement/ACCEPTANCE.md).

### Style & Mood Intelligence (v1.6.7)

Owner requested incorporating this idea into the planning scope on 2026-12-18, while continuing to review the other brainstorm proposals. Keep the clothing-first experience, existing occasion/style settings, offline deterministic engine, safety, coverage and preferences. Research distinct fashion aesthetics and self-selected moods, intensity and bounded garment-affinity ranking; only validated options should ship. [Research/specification](docs/development/clothing-catalog-refinement/STYLE_MOOD_RESEARCH_AND_SPEC.md) · [Candidate vocabulary](docs/development/clothing-catalog-refinement/STYLE_MOOD_VOCABULARY.csv) · [Open owner review register](docs/development/clothing-catalog-refinement/BRAINSTORM_REVIEW.md). No code or publication authorization and no changes to v1.7+ or store decisions.

### Owner-selected seven-proposal scope (v1.6.7 plan)

On 2026-12-18 owner selected the seven fully recommended improvements, not the partially recommended or deferred proposals. Title: **Personal Clothing & Style Intelligence**. [Consolidated Codex implementation guide](docs/development/clothing-catalog-refinement/CODEX_IMPLEMENTATION_GUIDE.md) · [Precomputed R&D package](docs/development/clothing-catalog-refinement/research-pack/README.md). Research artifacts are static review and synthetic reference computations (not runtime acceptance). Existing release channels, v1.7+ scope, and owner authorization boundary remain unchanged.

## v1.6.8 refinement

Owner-approved catalog audit, unified naming and seasonal matching released and verified. [Acceptance tracker](docs/V1.6.8_DEVELOPMENT.md). Existing future roadmap retained.

## Lifestyle & Environmental Intelligence (v1.7.0 release candidate)

Owner-approved implementation on dedicated branch `codex/wearcast-1.7.0` (Build 21): Daily Lifestyle & Exposure intelligence, pollutant-specific Environmental Advisories, Protective Equipment Intelligence, Outdoor Activity Advisor & Better Outdoor Window, native graphical Weather Details (Compact/Visual/Professional with Source+ pinned last), Environmental Alerts, 19 native widgets, and 404 KWGT variables with 33 templates. [Specification](docs/V1.7.0_LIFESTYLE_ENVIRONMENTAL_INTELLIGENCE_SPEC.md) · [Traceability & scientific register](docs/V1.7.0_TRACEABILITY_MATRIX.md) · [Verification tracker](docs/V1.7.0_DEVELOPMENT.md) · [Future Google Play checklist (planning only)](docs/V1.7.0_GOOGLE_PLAY_READINESS.md). Google Play, Samsung Galaxy Store, and F-Droid publication remain explicitly deferred. Earlier v1.7+ GPX route-weather and later roadmap items remain preserved for future planning.
