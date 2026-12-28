# WearCast Website AI — Documentation Coverage Report

**Website:** `https://roshanravan.omg.lol/WearCast/`  
**Scope:** Website-only knowledge index (`site/concierge/knowledge-index.json`)  
**Scientific & Public Distribution Audit:** Every indexed document and dataset (`site/verified-fixtures.json` synthetic Android fixtures + public Open-Meteo/NOAA/EPA/EEA/NIOSH/Astronomy Engine references) is verified authorized for public website distribution. Zero private databases, restricted materials, credentials, personal data, or signing materials are included.

---

## 1. Summary Metrics (Before vs After Comprehensive Audit)

| Metric | Before | After |
| --- | ---: | ---: |
| Total Markdown files discovered in repository | 166 | 169 |
| Public-safe documentation files indexed | 20 | 52 |
| Curated product entries | 20 | 21 |
| Verified website demo fixture entries | 10 | 10 |
| Extracted documentation sections | 101 | 215 |
| **Total indexed knowledge entries** | **131** | **246** |
| Entries with extracted procedural step-by-step lists | 0 | 101 |
| Planned/deferred entries tagged `status: "planned"` | 0 | 17 |
| Index file size (uncompressed JSON) | 137,484 B | 326,642 B |
| Excluded repository Markdown files | 146 | 117 |

---

## 2. Knowledge Coverage by Feature Area

| Feature Category | Indexed Entries |
| --- | ---: |
| `onboarding` | 30 |
| `clothing` | 25 |
| `releases` | 21 |
| `widgets` | 19 |
| `install` | 18 |
| `weather` | 18 |
| `planned` | 17 |
| `environmental` | 14 |
| `activities` | 13 |
| `overview` | 13 |
| `wardrobe` | 13 |
| `lifestyle` | 11 |
| `privacy` | 11 |
| `personalization` | 10 |
| `support` | 8 |
| `demos` | 2 |
| `travel` | 2 |
| `about` | 1 |

---

## 3. Successfully Indexed Public Documentation (52 Files)

| File | Title | Category | Status | Sections |
| --- | --- | --- | --- | ---: |
| `docs/GETTING_STARTED.md` | Getting Started Guide | `onboarding` | released | 6 |
| `docs/USER_GUIDE.md` | WearCast User Guide | `onboarding` | released | 9 |
| `docs/V1.5_QUICK_START.md` | Illustrated Quick Start | `onboarding` | released | 9 |
| `docs/V1.5.1_USER_GUIDE.md` | v1.5.1 Illustrated Walkthrough | `onboarding` | released | 6 |
| `docs/V1.6.0_USER_GUIDE.md` | v1.6.0 Clothing & Live Walkthrough | `clothing` | released | 7 |
| `docs/HOW_IT_WORKS.md` | How WearCast Works | `clothing` | released | 3 |
| `docs/FEATURES.md` | Feature Encyclopedia | `overview` | released | 1 |
| `docs/APP_CAPABILITIES.md` | Verified App Capabilities | `overview` | released | 10 |
| `docs/WEATHER_INTELLIGENCE.md` | Weather Intelligence & Sources Guide | `weather` | released | 11 |
| `docs/ADVANCED_WEATHER.md` | Advanced Weather & Sun/Moon Guide | `weather` | released | 5 |
| `docs/CATALOG.md` | Clothing & Equipment Catalog Guide | `clothing` | released | 3 |
| `docs/PERSONAL_STYLE.md` | Personal Style & Comfort Tutorial | `clothing` | released | 4 |
| `docs/PERSONAL_CLOTHING_INTELLIGENCE.md` | Personal Clothing & Style Guide | `clothing` | released | 4 |
| `docs/V1.6.8_PERSONALIZATION_EXAMPLES.md` | 18 Practical Personalization Examples | `clothing` | released | 1 |
| `docs/V1.6.8_PERSONALIZATION_AUDIT.md` | Thermal Labels & Catalog Refinement | `clothing` | released | 1 |
| `docs/LIFESTYLE_ENVIRONMENTAL_INTELLIGENCE.md` | Lifestyle & Environmental Intelligence Guide | `environmental` | released | 8 |
| `docs/V1.7.0_PRACTICAL_EXAMPLES.md` | v1.7.0 Engine-Verified Practical Examples | `demos` | released | 1 |
| `docs/V1.7.0_TRACEABILITY_MATRIX.md` | Scientific Standards & Rule Traceability | `environmental` | released | 4 |
| `docs/activities/README.md` | Outdoor Activity Guide | `activities` | released | 3 |
| `docs/activities/CYCLING.md` | Cycling Ride Planning Tutorial | `activities` | released | 4 |
| `docs/MOTORCYCLING_GUIDE.md` | Motorcycling Intelligence Guide | `activities` | released | 3 |
| `docs/MOTORCYCLE_EQUIPMENT_REFERENCE.md` | Motorcycle Equipment Reference | `activities` | released | 1 |
| `docs/MOTORCYCLING_THERMAL_EXPOSURE.md` | Motorcycle Airflow & Thermal Exposure | `activities` | released | 1 |
| `docs/SCENARIOS.md` | Real-Life Scenarios & Travel Packing | `travel` | released | 1 |
| `docs/WARDROBE_USER_GUIDE.md` | My Wardrobe User Guide | `wardrobe` | released | 5 |
| `docs/SMARTSCAN_2_USER_GUIDE.md` | SmartScan 2.0 User Guide | `wardrobe` | released | 5 |
| `docs/AI_PROVIDER_MATRIX.md` | Optional AI Provider Capability Matrix | `wardrobe` | released | 2 |
| `docs/PRIVACY_AND_AI.md` | Privacy Requirements for Optional AI | `privacy` | released | 1 |
| `docs/SETTINGS.md` | WearCast Settings Reference | `personalization` | released | 5 |
| `docs/V1.6.2_SETTINGS.md` | Locations & Settings Export Guide | `personalization` | released | 4 |
| `docs/WIDGET_GUIDE.md` | Native Android Widgets Guide | `widgets` | released | 5 |
| `docs/KUSTOM_INTEGRATION_GUIDE.md` | KWGT Studio Integration Guide | `widgets` | released | 10 |
| `docs/KUSTOM_VARIABLE_REFERENCE.md` | KWGT Variable Reference | `widgets` | released | 2 |
| `docs/SECURE_SETTINGS_BACKUP.md` | Secure Settings Backup & Restore Guide | `privacy` | released | 3 |
| `docs/FAQ.md` | FAQ & Troubleshooting | `support` | released | 6 |
| `docs/INSTALL_TROUBLESHOOTING.md` | Installation Troubleshooting Guide | `install` | released | 3 |
| `docs/OBTAINIUM_SHIZUKU_GUIDE.md` | Obtainium & Shizuku Update Guide | `install` | released | 12 |
| `docs/APP_UPDATE_MANAGER.md` | GitHub App Update Manager Guide | `install` | released | 1 |
| `docs/V1.5_HELP_SUPPORT.md` | Help, Feedback & Diagnostics Guide | `support` | released | 1 |
| `PRIVACY.md` | WearCast Privacy Policy | `privacy` | released | 5 |
| `SECURITY.md` | Security Reporting Policy | `privacy` | released | 1 |
| `docs/RELEASE_NOTES_1.7.0.md` | Release Notes v1.7.0 | `releases` | released | 1 |
| `docs/RELEASE_NOTES_1.6.8.md` | Release Notes v1.6.8 | `releases` | released | 1 |
| `docs/RELEASE_NOTES_1.6.7.md` | Release Notes v1.6.7 | `releases` | released | 2 |
| `docs/RELEASE_NOTES_1.6.6.md` | Release Notes v1.6.6 | `releases` | released | 2 |
| `docs/RELEASE_NOTES_1.6.4.md` | Release Notes v1.6.4 | `releases` | released | 1 |
| `docs/RELEASE_NOTES_1.6.3.md` | Release Notes v1.6.3 | `releases` | released | 2 |
| `docs/RELEASE_NOTES_1.6.1.md` | Release Notes v1.6.1 | `releases` | released | 6 |
| `docs/RELEASE_NOTES_1.6.0.md` | Release Notes v1.6.0 | `releases` | released | 4 |
| `docs/RELEASE_HISTORY.md` | WearCast Release History | `releases` | released | 2 |
| `ROADMAP.md` | WearCast Public Roadmap (Planned) | `planned` | planned | 15 |
| `docs/DEFERRED_FEATURES.md` | Deferred & Planned Work | `planned` | planned | 2 |

---

## 4. Excluded Files & Reasons (117 Files)

Excluded files are intentionally withheld from the public website index to protect internal workflows, signing/distribution drafts, pre-implementation research, QA acceptance logs, and raw archive indexes.

| Exclusion Category / Reason | File Count | Representative Paths |
| --- | ---: | --- |
| Internal release-acceptance, QA scorecard, or implementation tracker | 28 | `DEVELOPMENT_CHECKPOINT.md`, `DISTRIBUTION_READINESS.md`, `docs/RELEASE_ACCEPTANCE.md` (+25 more) |
| Internal development specification, checkpoint, or owner decision register | 23 | `docs/development/advanced-weather-intelligence/ACCEPTANCE_RELEASE.md`, `docs/development/advanced-weather-intelligence/API_AND_DATA_ARCHITECTURE.md`, `docs/development/advanced-weather-intelligence/DEVELOPMENT_PLAN.md` (+20 more) |
| Internal audit, archive/website meta-doc, historical early release note, or raw 404-row table covered by KWGT Builder | 16 | `docs/AI_ARCHITECTURE.md`, `docs/DOCUMENTATION_AUDIT.md`, `docs/DOCUMENTATION_POLICY.md` (+13 more) |
| Internal store submission draft, signing pipeline documentation, or dependency dump | 14 | `docs/distribution/ACCEPTANCE.md`, `docs/distribution/DEPENDENCIES.md`, `docs/distribution/LISTING.md` (+11 more) |
| Screenshot/media provenance inventory (not end-user tutorial prose) | 13 | `docs/media/v1.5.1/README.md`, `docs/media/v1.5/README.md`, `docs/screenshots/v1.5.1/development/README.md` (+10 more) |
| Excluded from public website allowlist (internal or redundant) | 7 | `docs/INSTALL_COMPATIBILITY_V1.4.0.md`, `docs/RELEASE_NOTES_1.6.2.md`, `docs/RELEASE_NOTES_1.6.5.md` (+4 more) |
| Internal repository governance, contributor, or release-publishing workflow | 5 | `AGENTS.md`, `AI_DEVELOPMENT_PLAN.md`, `CONTRIBUTING.md` (+2 more) |
| Granular milestone draft superseded by ROADMAP.md and RELEASE_HISTORY.md | 5 | `docs/roadmap/V1.5.1.md`, `docs/roadmap/V1.6.0.md`, `docs/roadmap/V1.7.0.md` (+2 more) |
| Pre-implementation internal research and architectural proposal | 4 | `docs/research/MULTI_SOURCE_WEATHER_AUDIT.md`, `docs/research/V1.4_IMPLEMENTATION_PROPOSAL.md`, `docs/research/WEATHER_ARCHITECTURE_OPTIONS.md` (+1 more) |
| Raw version-by-version changelog covered cleanly by individual Release Notes & Release History | 1 | `CHANGELOG.md` |
| Root README overview already synthesized via curated website entries and individual linked guides | 1 | `README.md` |

---

## 5. Identified Gaps & Maintenance Notes

- **Full 404-field KWGT raw table (`docs/V1.6.6_KWGT_REFERENCE.md`):** Intentionally not dumped as 404 duplicate prose entries because the website already provides an interactive searchable **KWGT Formula Builder** (`#kwgt`) and `docs/KUSTOM_VARIABLE_REFERENCE.md` + `docs/KUSTOM_INTEGRATION_GUIDE.md` cover setup, slots, templates, and troubleshooting.
- **Single-activity dedicated tutorials beyond Cycling & Motorcycling:** WearCast documents all 13 outdoor activities in `docs/activities/README.md` plus dedicated tutorials for Cycling and Motorcycling; future activity-specific guides added under `docs/activities/` can be added directly to `PUBLIC_DOCS_ALLOWLIST`.
- **Automatic Regeneration:** Run `node site/concierge/build_knowledge_index.mjs` (or `--watch` during doc editing, and `--check` in CI/pre-deploy checks) to keep `knowledge-index.json`, `knowledge-manifest.json`, and this report synchronized automatically whenever documentation changes.
