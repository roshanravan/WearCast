# WearCast master roadmap

[WearCast v1.6.4](https://github.com/roshanravan/WearCast/releases/tag/v1.6.4) is the stable public GitHub baseline. The milestones below are approved for planning and research. Implementation, paid infrastructure, ports and publication require separate authorization.

## Released baseline

- v1.3.0 established saved cities, independent forecast caches, outdoor planning and nine native widgets. v1.3.1 refreshed the visual system.
- v1.4.0 introduced selectable Open-Meteo models, eligible NOAA/NWS forecasts and warnings, independent fallback, comparison and ensemble spread.
- v1.6.0 adds current-time clothing, daily transitions, carry and safety guidance, WearCast Live, Smart Clothing Alerts and typography controls. [Release notes](docs/RELEASE_NOTES_1.6.0.md)
- v1.5.0 added local wardrobe profiles and outfits, offline SmartScan, packing, comfort feedback, motorcycling, an opt-in Kustom bridge, support and GitHub update discovery. Its OpenRouter preview still uses the release's restricted routing. [Release history](docs/RELEASE_HISTORY.md) · [v1.5 evidence](docs/V1.5_RELEASE_READINESS.md)

| Phase | Planning focus |
| --- | --- |
| [v1.5.1](docs/roadmap/V1.5.1.md) | Optional multi-provider AI, SmartScan refinement, application-wide UI modernization, independent Wardrobe and Travel screens, searchable Settings, KWGT Studio and widget portability, compatibility and distribution gates. [GitHub release readiness](docs/V1.5.1_GITHUB_RELEASE_READINESS.md) · [Comprehensive scorecard](docs/V1.5.1_SCORECARD.md). |
| [v1.6.0](docs/roadmap/V1.6.0.md) | Weather-adaptive clothing and equipment, current and daily context, WearCast Live, widgets and typography. [GitHub acceptance and deferred distribution](docs/V1.6.0_DEVELOPMENT.md). |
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

## Next release — Personal Style & Comfort (proposed v1.6.5)

**Owner-approved implementation and full stable GitHub release.** Optional profile-specific clothing preferences (unisex, men's, women's, all, custom), multi-style selection, five coverage presets and advanced region coverage, fit/fabric preferences, and a much broader all-season local garment catalog; deterministic selection, preservation of safety and existing data, integration into wardrobe, travel, timeline, widgets/notifications and KWGT. Codex may expand and refine the seed catalog as needed. No personal device connection or owner-side test is necessary; automated and emulator release acceptance applies with honest disclosure of unverified physical/store scope. Existing v1.7+ roadmap is not displaced; choose actual next available release tag at execution.

[Owner-approved implementation plan](docs/development/personal-style-comfort/DEVELOPMENT_PLAN.md) · [Catalog seed and merge guide](docs/development/personal-style-comfort/CATALOG_SEED_GUIDE.md). Seed: 505 candidates including 25 legacy-ID enrichments (not yet integrated). Update only screenshots affected by the new Personal comfort settings, preserve unrelated imagery, update changelog, guides, release notes, GitHub and website at publication.
