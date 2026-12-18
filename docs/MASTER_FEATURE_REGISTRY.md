# WearCast master feature registry

The [JSON registry](MASTER_FEATURE_REGISTRY.json) is authoritative for each record’s authorization, priority, dependencies, implementation, testing, documentation, physical acceptance, distribution implications, acceptance criteria, blockers and evidence. This table is its browsing index. Preserve IDs when moving scope or dates. Related subtasks share a durable workstream record until they need independent acceptance.

Released means published in the stated scope. Verification applies to the referenced test and environment. Physical and store acceptance have separate gates. Allowed statuses are Proposed, Approved, Researching, Planned, In development, Partially implemented, Implemented, Testing, Verified, Released, Deferred and Blocked. A target is a planning milestone. Unscheduled work remains in the [deferred register](DEFERRED_FEATURES.md).

| ID | Feature | Target or follow-up | Implementation | Testing | Docs | Evidence |
| --- | --- | --- | --- | --- | --- | --- |
| `SET-EXPORT` | Standard settings export, authenticated encrypted backup including credentials, selective restore | v1.6.2 / v1.6.4 | Released | Verified | Verified | [Backup evidence](V1.6.4_DEVELOPMENT.md) |
| `WX-LOC` | Saved cities, live approximate location, default, reorder and separate caches | v1.3.0 | Released | Verified | Verified | [Record source](GETTING_STARTED.md) |
| `WX-NOW` | Today, apparent temperature, hourly, seven days, periods, AQI and UV | v1.3.0 | Released | Verified | Verified | [Record source](USER_GUIDE.md) |
| `WX-SOURCE` | Ten choices, per-city overrides, independent fallback and labels | v1.4.0 | Released | Verified | Verified | [Record source](WEATHER_INTELLIGENCE.md) |
| `WX-COMPARE` | Paired forecast comparison, ECMWF spread and optional official NWS alerts | v1.4.0 | Released | Verified | Verified | [Record source](WEATHER_INTELLIGENCE.md) |
| `WX-RESEARCH` | Additional regional providers and measured accuracy | Beyond v2.0.0 | Deferred | Researching | Implemented | [Record source](research/MULTI_SOURCE_WEATHER_AUDIT.md) |
| `REC-STYLE` | Profile styles, coverage, occasions and 797 catalog types | v1.6.5 | Released | Automated | Verified | [Evidence](V1.6.5_DEVELOPMENT.md) |
| `REC-ENGINE` | Deterministic clothing and gear rules, catalog variants and safety | v1.5.0 | Released | Verified | Verified | [Record source](V1.5_RELEASE_READINESS.md) |
| `REC-ACTIVITY` | 13 activities, subtype, time, exertion, duration and window planner | v1.5.0 | Released | Verified | Verified | [Record source](V1.5_RELEASE_READINESS.md) |
| `MOTO-CORE` | 15 motorcycle variants, named setups, protective gear and preparation | v1.5.0 | Released | Verified | Verified | [Record source](MOTORCYCLING_GUIDE.md) |
| `WD-ITEMS` | Local database, manual and Quick Add, ownership, favorites, laundry, quantities, notes, filtering and outfits | v1.5.0 | Released | Verified | Verified | [Record source](WARDROBE_USER_GUIDE.md) |
| `WD-PROFILE` | Private household profiles, sensitivity and planner defaults | v1.5.0 | Released | Verified | Verified | [Record source](WARDROBE_USER_GUIDE.md) |
| `WD-TRANSFER` | Legacy and current JSON restoration, optional photos/settings and inventory CSV | v1.5.0 | Released | Verified | Verified | [Record source](WARDROBE_USER_GUIDE.md) |
| `WD-MATCH` | Owned suggestions, conservative equivalent matching and equipment gaps | v1.5.0 | Released | Verified | Verified | [Record source](V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) |
| `WD-SOURCE` | Per-field source, corrections and unknown values | v1.5.0 | Released | Verified | Verified | [Record source](V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) |
| `SCAN-MEDIA` | Camera/gallery intake, corrected orientation, private storage and photo deletion | v1.5.1 | Released | Testing | Implemented | [Record source](V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) |
| `SCAN-OCR` | Offline English labels, receipts and on-device batch review | v1.5.1 | Released | Testing | Implemented | [Record source](V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) |
| `SCAN-CODE` | Offline QR and EAN decoding | v1.5.1 | Released | Testing | Implemented | [Record source](V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) |
| `SCAN-SPEECH` | Android on-device voice entry when supported | v1.5.1 | Released | Testing | Implemented | [Record source](V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) |
| `SCAN-IMPORT` | Structured single-product HTTPS import and apparel receipt parsing | v1.5.1 / v1.6.3 | Released | Testing | Verified | [Physical evidence](SMARTSCAN_2_DEVELOPMENT.md) |
| `AI-ROUTER` | Opt-in OpenRouter experimental vision with free-route restrictions | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) |
| `AI-GEMINI` | Gemini integration; SmartScan 2.0 recognition verified, grounding optional | v1.5.1 / v1.6.3 | Released | Testing | Verified | [Physical evidence](SMARTSCAN_2_DEVELOPMENT.md) |
| `AI-GROQ` | Groq integration | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](AI_PROVIDER_MATRIX.md) |
| `COMFORT-LOCAL` | Five-level resettable per-profile feedback and optional layer tips | v1.5.1 | Released | Testing | Implemented | [Record source](WARDROBE_USER_GUIDE.md) |
| `TRIP-CORE` | Multi-stop packing, profiles, variants, laundry, quantities and editable export | v1.5.1 | Released | Testing | Implemented | [Record source](V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) |
| `UI-STYLE` | Dashboard, detail, units and six effective appearance examples | v1.5.1 | Released | Testing | Implemented | [Record source](SETTINGS.md) |
| `WGT-CORE` | Nine real native layouts and per-instance settings | v1.5.1 | Released | Testing | Verified | [Record source](WIDGET_GUIDE.md) |
| `WGT-KWGT` | KWGT Studio, automatic cache synchronization, formula builder and 16 templates | v1.5.1 | Partially implemented | Testing | Verified | [Record source](KUSTOM_INTEGRATION_GUIDE.md) |
| `WGT-PRESET` | Portable export and import of Kustom prototypes | v1.5.1 | Blocked | Blocked | Implemented | [Record source](KUSTOM_INTEGRATION_GUIDE.md) |
| `SUP-HELP` | Help, bug reports, feedback, opt-in diagnostics and Ko-fi | v1.5.0 | Released | Verified | Verified | [Record source](V1.5_HELP_SUPPORT.md) |
| `UPD-CHECK` | Stable GitHub discovery, checksum, signed APK checks, preferences and history | v1.5.0 | Released | Verified | Verified | [Record source](APP_UPDATE_MANAGER.md) |
| `UPD-HANDOFF` | Verified in-app download, continuation and Android installer handoff | v1.5.1 | Implemented | Testing | Implemented | [Record source](APP_UPDATE_MANAGER.md) |
| `UPD-SILENT` | Preview channels and reduced-interaction installation | Beyond v2.0.0 | Deferred | Planned | Implemented | [Record source](V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) |
| `QA-MIGRATION` | Production signer, all official baseline upgrades and same-signer switches | v1.5.0 | Verified | Verified | Verified | [Record source](V1.5_TEST_REPORT.md) |
| `QA-DEVICE` | Physical S25 Ultra, Z Fold and tablet checklists prepared; ARM64 and 16 KiB One UI acceptance pending | v1.5.1 | Blocked | Blocked | Implemented | [Record source](distribution/PHYSICAL_DEVICE_ACCEPTANCE.md) |
| `QA-PERF` | Startup, memory, background network and battery checks | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](V1.5_TEST_REPORT.md) |
| `DOC-VISUAL` | Screenshot inventory, tutorial and marketing coverage across release states | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](V1.5_VISUAL_PRODUCTION.md) |
| `DIST-GITHUB` | Official GitHub APK, SHA-256, verified release and Obtainium | v1.5.0 | Released | Verified | Verified | [Record source](V1.5_RELEASE_READINESS.md) |
| `DIST-SAMSUNG` | Galaxy Store binary, metadata and physical acceptance | v1.5.1 | Partially implemented | Blocked | Implemented | [Record source](distribution/samsung/SUBMISSION.md) |
| `DIST-FDROID` | Exact Linux recipe, developer signature replay and F-Droid listing | v1.5.1 | Blocked | Blocked | Implemented | [Record source](distribution/fdroid/SUBMISSION.md) |
| `DIST-PLAY` | Deferred Play listing and unsigned AAB readiness | Unscheduled | Deferred | Testing | Implemented | [Record source](distribution/google-play/SUBMISSION.md) |
| `DIST-IZZY` | IzzyOnDroid eligibility and future packaging | v1.5.1 | Deferred | Researching | Implemented | [Record source](distribution/READINESS.md) |
| `PLAN-AI` | AI Intelligence Center, multi-provider adapter architecture, Gemini, Groq and OpenRouter, custom OpenAI-compatible endpoints and verified hosted expansion | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](roadmap/V1.5.1.md) |
| `PLAN-SCAN` | Advanced garment images, batch review, multilingual OCR, voice-to-wardrobe, barcode and QR product lookup, manufacturer import, receipts and provenance | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](roadmap/V1.5.1.md) |
| `PLAN-UI` | Dashboard, weather and outfit cards, wardrobe grid/list, garment artwork, SmartScan, activity and motorcycle planners, packing, settings and navigation | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](roadmap/V1.5.1.md) |
| `PLAN-WIDGET` | Nine native widgets, portable KWGT presets, customization and reliability | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](roadmap/V1.5.1.md) |
| `PLAN-COMPAT` | In-app updater handoff, performance, battery, defect fixes, settings and database migration | v1.5.1 | Planned | Planned | Researching | [Record source](roadmap/V1.5.1.md) |
| `PLAN-DIST` | Linux F-Droid signed replay, Samsung package, continued GitHub releases, IzzyOnDroid eligibility and future Play readiness | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](roadmap/V1.5.1.md) |
| `PLAN-ASK` | Ask WearCast using active forecast windows, saved locations, wardrobe, availability, favorites, activities, feedback, travel and preferences | v1.6.0 | Planned | Planned | Researching | [Record source](roadmap/V1.6.0.md) |
| `PLAN-STYLE` | Personal Stylist for color, occasion and preferences, owned alternatives, inventory gaps, saved outfits, organization and seasons | v1.6.0 | Planned | Planned | Researching | [Record source](roadmap/V1.6.0.md) |
| `PLAN-SHARED` | Shared and private household garments, duplicate detection, search, categorization, richer fields, outfit history and laundry | v1.6.0 | Planned | Planned | Researching | [Record source](roadmap/V1.6.0.md) |
| `PLAN-LOCAL` | Offline visual recognition, Gemini Nano, Ollama and LM Studio, and compact classifiers | v1.6.0 | Planned | Planned | Researching | [Record source](roadmap/V1.6.0.md) |
| `PLAN-COMFORT` | Adaptive sensitivity per activity, seasonal preferences, transparent feedback and reset | v1.6.0 | Planned | Planned | Researching | [Record source](roadmap/V1.6.0.md) |
| `PLAN-ROUTE` | GPX, route segments and ETA, elevation, wind, rain, temperature, daylight, visibility, alerts and uncertainty for cycling, hiking, running and motorcycling | v1.7.0 | Planned | Planned | Researching | [Record source](roadmap/V1.7.0.md) |
| `PLAN-MOTO` | Route-aware motorcycle weather, airflow, shielding, heating, stops, elevation, luggage, packing and validated protective equipment | v1.7.0 | Planned | Planned | Researching | [Record source](roadmap/V1.7.0.md) |
| `PLAN-PACK` | Climate normals, itinerary schedules, reusable outfits, laundry, households, luggage, AI and route-aware editable packing | v1.7.0 | Planned | Planned | Researching | [Record source](roadmap/V1.7.0.md) |
| `PLAN-CAL` | Optional Android calendar for meetings, events, travel and exercise | v1.7.0 | Planned | Planned | Researching | [Record source](roadmap/V1.7.0.md) |
| `PLAN-AUTO` | Tasker, Android broadcasts, documented integrations, shortcuts and Quick Settings tiles | v1.8.0 | Planned | Planned | Researching | [Record source](roadmap/V1.8.0.md) |
| `PLAN-REMIND` | Contextual weather and clothing reminders with intelligent scheduling | v1.8.0 | Planned | Planned | Researching | [Record source](roadmap/V1.8.0.md) |
| `PLAN-KUSTOM` | Expanded KWGT, KLWP and KLCK, portable preset collections, justified native layouts and compatible app integrations | v1.8.0 | Planned | Planned | Researching | [Record source](roadmap/V1.8.0.md) |
| `PLAN-WATCH` | Wear OS companion, weather, apparent temperature, clothing, preparation, alerts, complications, tiles and appearance | v2.0.0 | Planned | Planned | Researching | [Record source](roadmap/V2.0.0.md) |
| `PLAN-SYNC` | Optional encrypted wardrobe, settings and family sync, local transfer and backups | v2.0.0 | Planned | Planned | Researching | [Record source](roadmap/V2.0.0.md) |
| `PLAN-PORT` | iPhone/iPad, shared logic and data formats, desktop and web feasibility | v2.0.0 | Planned | Planned | Researching | [Record source](roadmap/V2.0.0.md) |
| `AI-OPENAI` | OpenAI recognition and web research | v1.5.1 / v1.6.3 | Released | Verified | Verified | [Physical evidence](SMARTSCAN_2_DEVELOPMENT.md) |
| `AI-CLAUDE` | Anthropic Claude | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-GROK` | xAI Grok | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-DEEPSEEK` | DeepSeek | v1.5.1 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-MISTRAL` | Mistral AI | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-HF` | Hugging Face | v1.5.1 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-TOGETHER` | Together AI | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-FIREWORKS` | Fireworks AI | v1.5.1 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-NIM` | NVIDIA NIM | v1.5.1 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-PERPLEXITY` | Perplexity | v1.5.1 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-COHERE` | Cohere | v1.5.1 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-CEREBRAS` | Cerebras | v1.5.1 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-AZURE` | Azure OpenAI | v1.5.1 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-BEDROCK` | Amazon Bedrock | v1.5.1 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-VERTEX` | Vertex AI | v1.5.1 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-OLLAMA` | Ollama | v1.6.0 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-LMSTUDIO` | LM Studio | v1.6.0 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-LOCALAI` | LocalAI | v1.6.0 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-LLAMACPP` | llama.cpp server | v1.6.0 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-NANO` | Gemini Nano | v1.6.0 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-ONDEVICE` | Compatible on-device models | v1.6.0 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-CUSTOM` | Custom OpenAI-compatible endpoints | v1.5.1 | Partially implemented | Testing | Implemented | [Record source](AI_PROVIDER_MATRIX.md) |
| `AI-OTHER` | Other hosted providers and protocols | v1.5.1 | Proposed | Planned | Researching | [Record source](AI_PROVIDER_MATRIX.md) |

The [GitHub release assessment](V1.5.1_GITHUB_RELEASE_READINESS.md) classifies release safety without changing the status or scope of these registry entries.

## v1.6.0 weather-adaptive clothing scope

| ID | Scope | Target | Implementation | Verification | Documentation | Evidence |
| --- | --- | --- | --- | --- | --- | --- |
| `V160-NOW` | Current weather selection and deterministic clothing advice | v1.6.0 | Development build | Timestamp and stale-data tests pass. Final activity walkthrough pending | Development guide | [Dashboard behavior](V1.6.0_DEVELOPMENT.md#current-dashboard-behavior) |
| `V160-PREP` | Carry cues, protection, timeline and transitions | v1.6.0 | Development build | Forecast, DST and protection fixtures. Final timeline and hazards review pending | Development guide | [Rule coverage](V1.6.0_DEVELOPMENT.md#initial-weather-rule-coverage) |
| `V160-SURFACES` | Current and daily advice across dashboard, native widgets, KWGT and Live | v1.6.0 | Development build | Native widget and KWGT agreed on a matched Android 15 fixture. Live and physical acceptance open | Development guide | [Acceptance matrix](V1.6.0_DEVELOPMENT.md) |
| `V160-LIVE` | Opt-in WearCast Live and Smart Clothing Alerts | v1.6.0 | Development build | Private notification and quiet-hours tests. Physical and reboot acceptance open | Development guide | [Acceptance matrix](V1.6.0_DEVELOPMENT.md) |
| `UX-161` | Home, setup, navigation, personalization and Notification Studio | v1.6.1 | Released | Automated checks passed, physical acceptance deferred | Release guide | [Acceptance](development/experience-personalization/ACCEPTANCE.md) |
| `REC-PERSONAL-STYLE` | Deterministic preference-aware outfit selection, coverage, styles, occasion, fit, and fabric; retain safety and legacy defaults | Next release (proposed v1.6.5) | Approved | Planned | Implemented (plan) | [Development plan](development/personal-style-comfort/DEVELOPMENT_PLAN.md) |
| `CAT-PERSONAL-STYLE` | Expanded all-season men's, women's and shared clothing catalog, aliases, region coverage and full-body slots | Next release (proposed v1.6.5) | Approved | Planned | Implemented (plan) | [Development plan](development/personal-style-comfort/DEVELOPMENT_PLAN.md) |
| `SET-PERSONAL-STYLE` | Optional profile-specific style and coverage settings, onboarding, migration, backup/restore and targeted settings screenshots | Next release (proposed v1.6.5) | Approved | Planned | Implemented (plan) | [Development plan](development/personal-style-comfort/DEVELOPMENT_PLAN.md) |
| `WX-ADVANCED` | Existing-source advanced weather measurements, optional data groups and normalized provenance, caching and derived weather calculations | v1.6.6 | Released | Verified | Implemented | [Acceptance tracker](V1.6.6_DEVELOPMENT.md) |
| `WX-AIR-ASTRO` | Advanced CAMS air quality and regional pollen, offline validated solar/lunar calculations | v1.6.6 | Released | Verified | Implemented | [Acceptance tracker](V1.6.6_DEVELOPMENT.md) |
| `UX-WX-DETAIL` | Clothing-first Home with optional configurable Weather Snapshot, professional Weather Details and existing dashboard settings | v1.6.6 | Released | Verified | Implemented | [Acceptance tracker](V1.6.6_DEVELOPMENT.md) |
| `WGT-WX-CUSTOM` | Native weather-only, weather intelligence and custom weather widget layouts with independent config | v1.6.6 | Released | Verified | Implemented | [Acceptance tracker](V1.6.6_DEVELOPMENT.md) |
| `KWGT-WX-EXPAND` | Additive KWGT weather-only variables, bounded forecast, Studio/templates, online formula builder parity | v1.6.6 | Released | Verified | Implemented | [Acceptance tracker](V1.6.6_DEVELOPMENT.md) |

See [v1.6.2 settings and Locations evidence](V1.6.2_SETTINGS.md) for the saved-city redesign and settings export, including the AI credential boundary.

## SmartScan 2.0 development

The [SmartScan 2.0 tracker](SMARTSCAN_2_DEVELOPMENT.md) extends garment identification, AI schema, provenance and editor usability. Existing registry IDs and historical acceptance evidence remain applicable.

## v1.6.7 clothing catalog refinement (development)

| ID | Scope | Target | Implementation | Verification | Documentation | Evidence |
| --- | --- | --- | --- | --- | --- | --- |
| `CAT-REFINE-167` | Stable-ID audit, families, metadata, coverage, layering and aliases | v1.6.7 | Released | Verified | Implemented | [Catalog/engine specification](development/clothing-catalog-refinement/CATALOG_AND_ENGINE_SPEC.md) |
| `REC-MATCH-167` | Strict/flexible presentation, weather-equivalent ranking and layer-specific terminology | v1.6.7 | Released | Verified | Implemented | [Development plan](development/clothing-catalog-refinement/DEVELOPMENT_PLAN.md) |
| `QA-CATALOG-167` | Catalog and engine regression, profile/wardrobe migration, output consistency | v1.6.7 | Released | Verified | Implemented | [Acceptance gates](development/clothing-catalog-refinement/ACCEPTANCE.md) |

Official stable v1.6.7 published after mandatory signed acceptance. [Acceptance evidence](V1.6.7_DEVELOPMENT.md) tracks verification separately.

### v1.6.7 Style & Mood Intelligence

| ID | Scope | Target | Implementation | Verification | Documentation | Evidence |
| --- | --- | --- | --- | --- | --- | --- |
| `REC-VIBE-167` | Optional Today’s Vibe, reviewed fashion aesthetics and temporary mood/intensity selection, bounded deterministic matching with safety and preferences preserved | v1.6.7 | Released | Verified | Implemented | [Research/specification](development/clothing-catalog-refinement/STYLE_MOOD_RESEARCH_AND_SPEC.md) |

The [candidate vocabulary](development/clothing-catalog-refinement/STYLE_MOOD_VOCABULARY.csv) is not a shipped registry. The [open brainstorm register](development/clothing-catalog-refinement/BRAINSTORM_REVIEW.md) records other ideas as awaiting owner decisions; do not schedule or implement them by implication.

### v1.6.7 — owner-selected seven proposals

| ID | Scope | Target | Implementation | Verification | Documentation | Evidence |
| --- | --- | --- | --- | --- | --- | --- |
| `CAT-FABRIC-FAMILY-167` | Garment families, fabric reference and evidence/provenance cleanup | v1.6.7 | Released | Verified | Implemented | [Research pack](development/clothing-catalog-refinement/research-pack/README.md) |
| `REC-COMPAT-167` | Layer compatibility, weather-equivalent matching, qualitative priority/confidence | v1.6.7 | Released | Verified | Implemented | [Implementation guide](development/clothing-catalog-refinement/CODEX_IMPLEMENTATION_GUIDE.md) |
| `REC-COLOR-CONVENIENCE-167` | Basic palette and convenience preferences | v1.6.7 | Released | Verified | Implemented | [Implementation guide](development/clothing-catalog-refinement/CODEX_IMPLEMENTATION_GUIDE.md) |

Existing REC-VIBE-167 and CAT-REFINE-167 remain within this maintenance update. Exactly 1, 2, 4, 7, 8, 9, 11 from the brainstorm are authorized for implementation; other proposals await future decisions. The owner separately authorized v1.6.7 publication after signed validation.

## v1.6.8 clothing personalization refinement

| ID | Feature | Target | Implementation | Testing | Documentation | Evidence |
| --- | --- | --- | --- | --- | --- | --- |
| `REC-PERSONALIZATION-168` | Shared terminology, reviewed cold ordinary alternatives, full catalog and option audit | v1.6.8 | Released | Verified (local, emulator, signed upgrades and public discovery) | Implemented | [Audit](V1.6.8_PERSONALIZATION_AUDIT.md) · [Acceptance](V1.6.8_DEVELOPMENT.md) |
