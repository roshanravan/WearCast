# WearCast v1.6.7 — Personal Clothing & Style Intelligence

**Status:** owner requested documentation and planning on 2026-12-18. **Implementation, version bump, signing, publication, release automation and store submission are not authorized by this document.** Await the owner's separate Codex instruction. Proposed target: the next incremental maintenance release, v1.6.7, if still available. Latest public baseline when prepared: v1.6.6 (build 18). Keep this focused on catalog quality and recommendation correctness, not a major UI or architecture rewrite. v1.7+ scope and distribution decisions are unchanged.

## 1. Read the evidence before modifying anything

- Baseline: [v1.6.6 catalog](../../../app/src/main/assets/catalog.json), [catalog audit](../../CATALOG.md), [personal style guide](../../PERSONAL_STYLE.md), [v1.6.5 evidence](../../V1.6.5_DEVELOPMENT.md), [v1.6.6 evidence](../../V1.6.6_DEVELOPMENT.md).
- Read [ClothingCatalog.kt](../../../app/src/main/java/com/wearcast/app/ClothingCatalog.kt), [PersonalStyle.kt](../../../app/src/main/java/com/wearcast/app/PersonalStyle.kt), [StyleControls.kt](../../../app/src/main/java/com/wearcast/app/StyleControls.kt), [CatalogTest.kt](../../../app/src/test/java/com/wearcast/app/CatalogTest.kt), the wardrobe and backup implementations, and all surfaces that consume Outfit.
- Read [STATIC_AUDIT.md](STATIC_AUDIT.md) and [CATALOG_AND_ENGINE_SPEC.md](CATALOG_AND_ENGINE_SPEC.md) for observed findings and proposed requirements. These are planning artifacts, not runtime certification or acceptance evidence.
- First produce an inventory/coverage gap report using the actual checked-out revision. Do not assume the catalog remains unchanged. Identify omissions, incorrect tags, alias collisions and records that can be enriched instead of duplicated. Separate actual defects, proposed improvements, and intentional universal records. Use the existing generator, audit scripts and seed mapping where possible.

## 2. Workstreams, in priority order

| ID | Work | Priority |
| --- | --- | --- |
| C167-01 | Audit every catalog record, stable ID, layer, affinity, context, slots, alias, season and available thermal/weather metadata; document unknowns and missing coverage | Required |
| C167-02 | Correct clothing classification and introduce canonical families, cut/fit variants and context-specific naming without creating redundant IDs | Required |
| C167-03 | Implement deterministic flexible versus strict matching for selected men's, women's, universal/unisex, all or custom clothing preferences; preserve current defaults on upgrade | Required |
| C167-04 | Introduce explicit region coverage and distinguish thermal underwear, base, regular, mid and outer layers; do not derive confirmed coverage solely from name substrings | Required |
| C167-05 | Extend preference-aware selection into cold/variable weather where verified equivalent layers are available; preserve protective rules and equipment | Required, bounded by evidence |
| C167-06 | Fill meaningful seasonal, cultural, formal, casual, active, sizing/fit, climate and wardrobe recognition gaps; validate synonyms and source provenance | Required focused improvements; broader expansion conditional |
| C167-07 | Keep outputs consistent across Home, Plan Your Day, forecasts, Activities, Travel, wardrobe, widgets, Live/alerts and KWGT; use compact existing UI | Required |
| C167-08 | Test schema compatibility, upgrades/backups, all activities and weather ranges, strict/flexible selection, accessibility and regressions | Required |
| C167-09 | Prepare actual catalog statistics, release evidence and documentation/website updates only for changes that ship | Required if later release authorized |
| C167-10 | Optional Style & Mood Intelligence: Today's Vibe, reviewed fashion aesthetic/mood vocabulary, independent intensity and deterministic safe ranking | Owner requested planning; execution pending, bounded by validated evidence |

The long-term 1,200–1,500 meaningful types/variants suggestion is **not a quota or acceptance gate**. A smaller, coherent, fully audited increment is preferable. Do not force a new catalog ID for every gender label, synonym, season, brand, color or material. Put unvalidated or large follow-ups in the deferred register with reasons. Do not silently expand this patch into v1.7 route/travel research or a store publishing project.

## 3. Design requirements

- Keep one shared offline master catalog. Gender-associated labels express requested clothing presentation and fit preferences, not a physiological prediction, identity inference, compulsory dress code or hard assumption about what people can own.
- Maintain all existing 797 IDs and semantics needed by older records; add a reviewed alias/compatibility mapping if any record is clarified. Preserve user-entered names and original IDs in saved wardrobe/outfit records, imports and exports.
- Use optional schema fields and bounded data additions; legacy missing and unknown values must decode safely. Explicitly separate broad neutral equipment from unreviewed clothing metadata.
- Keep temperature sensitivity, exertion, duration, apparent-temperature thresholds, official weather warnings and protective layers independent of selected presentation. Preserve weather-first selection and protective gear. No brand or model claim may imply protection, certification, UV rating, fabric composition or actual garment warmth without evidence.
- Prefer profile-specific display labels, semantic garment family links and explicit coverage metadata. Avoid stereotype-based restrictions; strict matching is user selected and custom include/avoid controls remain available. Existing users keep flexible matching unless explicitly changed.
- Retain offline recommendation and recognition capability. Optional SmartScan AI may help classify product records but is never needed to generate recommendations; user review and provenance remain mandatory. No new providers, API costs, mandatory cloud services or new connectivity/permissions.
- Respect existing navigation, dashboards, weather details, 18 widgets, current KWGT registry and templates, preferences, themes, notifications and existing account-free design.

## 4. Acceptance sequence

1. Baseline source audit and proposed normalized metadata, evidence, gap table and compatibility strategy.
2. Implement only bounded, testable work after owner authorization. Re-run catalog generation and audit, test ranking and schema behavior before integration.
3. Verify end-to-end shared engine outputs, data migration and relevant screenshots using automated/local/emulator tests; no personal-device connection is required for this planning document. Report physical/OEM checks separately as unverified if not run.
4. Complete [ACCEPTANCE.md](ACCEPTANCE.md) against a frozen candidate if and when implementation is authorized. Publish only if later explicitly authorized and all mandatory gates pass.
5. For an authorized stable release, keep the permanent signing identity, channel policy, versioned release notes and verified artifacts. Update GitHub README, changelog, catalog and user guide, website and formula documentation where affected. Use genuine captures of materially changed Personal comfort or outfit screens only; preserve unrelated screenshot gallery, history and creator story. Do not label the proposed scope as shipped.

No beta/test release, store submission or live website change follows merely from this planning commit.

## 5. Added planning scope: Style & Mood Intelligence

On 2026-12-18 the owner requested adding this idea to the proposed v1.6.7 plan, with further brainstorming still under review. Read [Style & Mood research and technical specification](STYLE_MOOD_RESEARCH_AND_SPEC.md) and [candidate vocabulary](STYLE_MOOD_VOCABULARY.csv). Keep the existing catalog work and incremental release boundary. Record other ideas in the [open brainstorming review register](BRAINSTORM_REVIEW.md); no other ideas are authorized by this addition. Do not start implementation or publishing until the owner provides the separate instruction.

## 6. Seven approved proposals and reusable R&D (2026-12-18)

The owner approved inclusion of the seven fully recommended proposals (#1 clothing families, #2 fabric intelligence, #4 expanded styles, #7 compatibility, #8 convenience, #9 color coordination, #11 confidence/priority). [Codex implementation guide](CODEX_IMPLEMENTATION_GUIDE.md) is the controlling consolidated instruction for later implementation. [Research pack](research-pack/README.md) contains 797 review rows, 347 aesthetic candidates, computed gap/attribute audit, seed dictionaries, compatibility rules and 22 verified synthetic reference checks. Use the reusable data rather than duplicating R&D. The three partially recommended proposals #3, #5 and #12 and the three deferred #6, #10 and #13 remain outside this patch. The existing Style & Mood planning remains in scope. No execution/publication or broader future/store decision is authorized by this documentation update.
