# Proposed catalog/engine contract

Target: v1.6.7 incremental refinement; document only, pending separate execution authorization. Names below are conceptual, not mandatory Kotlin/JSON field spellings. Codex should fit changes to the actual existing schema and generator.

## Catalog and families

| Dimension | Requirements |
| --- | --- |
| Identity | Immutable existing catalog ID; one normalized canonical garment type; optional family ID; actual construction/fit differences as variants. Avoid duplicate records for labels. |
| Presentation | Reviewed men's/women's/shared affinities or explicit unknown/not applicable; optional multiple appropriate presentations; broad equipment remains universal when evidenced. |
| Display name and aliases | Default display label and optional preference-sensitive label; recognize common regions, spelling variants, garment descriptions and unambiguous aliases; no change to user-entered product names. |
| Layer and slots | Underwear, thermal base, primary upper/lower, middle, outer, outer lower, socks, footwear, accessories, equipment, one-piece/overlay/set roles; context excludes sleepwear/swimwear/underwear-only from ordinary primary slots. Distinguish multiple legitimate layers from duplicate primary garments. |
| Season and climate | Spring/summer/autumn/winter tags and condition-based suitability (heat, humidity, transitional, cold, dry and wet). No fixed calendar-month assumptions or unverified numeric temperature/insulation claims. |
| Fit and fabrication | Optional fit/cut and fabric hints, breathable/quick-drying/warmth attributes with evidence state; material hints are possibilities, not known product composition. Avoid catalog-wide invented thermal/protection values. |
| Coverage | Explicit region coverage map supporting covered/partial/exposed/unknown; include existing 15 region keys; provenance for each confirmed attribute and support reviewed garment-specific overrides; unknown never satisfies strict coverage. |
| Occasion and activity | Retain 16 styles, all existing occasion/activity values, formal/work/athletic/leisure context, essential/conditional/comfort role. Preserve 50 variants and protective-item definitions. |
| Provenance | Original generic catalog text, documented reason and source where a property is known, user-confirmed product facts separate, optional AI inference flagged unverified. Preserve original attribution and license boundaries. |

Example family: thermal lower-body insulation. Existing thermal-leggings is a shared thermal layer; review whether to update layer slot or use family/alternate display label. Men's presentation may display "Thermal base-layer bottoms (Long Johns)", women's may display "Thermal leggings (base layer)", universal may display "Thermal base-layer bottoms". These are naming proposals, not new IDs or proof of identical fit. Existing long-underwear-bottoms remains a separate ID unless a carefully verified family mapping preserves semantics. Do not blanket rename all leggings. Men's and women's undergarment cuts and sizing can be distinct when relevant.

Other names: trousers/pants, sweater/jumper, sneakers/trainers, windbreaker/windcheater, long underwear/long Johns. Tank top/vest and regional terms may be ambiguous; do not silently pick the wrong construction or protective equipment on partial match. Add aliases with ambiguity handling and conservative recognition tests. Leave every historical ID resolvable; preserve alias collisions where needed and require explicit review instead of guessing.

## Preference matching

- Keep the existing presentation choices: men's, women's, universal/unisex, all styles, custom.
- Flexible mode = preference ranking like v1.6.6; retain default for upgraded users and migration from older profiles. Strict mode = use explicitly eligible selected/shared garments, omit other presentation-specific ordinary clothing unless an explicit custom override applies; never hide essential protective gear. Universal strict should mean reviewed shared/universal ordinary garments; All clothing remains unrestricted. Custom should respect explicit include/avoid plus documented fallback behavior. User may choose either mode. Unknown ordinary clothing cannot silently count as a strict match; show an honest generic or unavailable-match explanation when necessary. All types remain available in manual entry, Quick Add, inventory search and SmartScan review.
- Do not infer gender, anatomy, temperature tolerance or material allergies from style selection. Keep body coverage, fit, comfort feedback and occasion separate. Preserve old default behavior if the preference is unset.
- Pipeline: determine weather/activity layer and equipment requirements first; constrain candidate presentation/coverage/role; rank only verified equivalent weather-appropriate options; preserve generic protective layer if no valid candidate. For cold weather, do not merely remove fail-safe fallback or permit thin, fashion, sleepwear or unverified variants to displace insulation. Prefer equivalent warm garments where supported and context-aware naming of shared protection otherwise.
- Existing current-time/daily/forecast and travel timing logic, stale-data behavior, official warnings, affordability/privacy and apparent-temperature input remain unchanged. Do not double-apply wind chill/heat index or invent a gender-specific comfort shift.
- If evidence is insufficient to confirm fit, coverage, weather protection or thermal equivalence, retain the baseline and clearly distinguish the unconfirmed alternative. Do not claim a product meets a protective standard by its name or inferred fabric.

## Focused expansion backlog

Audit actual records and fill only verified gaps: men's and women's everyday/office/formal garments; seasonal variants and lightweight/full-coverage/modest summer choices; transition and winter layering; rain and wind layers; culturally diverse everyday/formal clothing; adaptive/accessibility/seated-cut clothing, maternity and optional underwear; sports/swim/sleep/loungewear where appropriate; footwear and socks; travel and outdoor equipment. Keep specialized categories conditional or manual where the engine is not ready. Avoid claiming garment certification and avoid expanding the route planner or motorcycling physics. A category may already exist; enrich it rather than duplicate it.

Report counts by category, affinity, season, role and coverage state; list reviewed unchanged, enriched, canonical-family-linked, aliases added, genuinely new and deferred items. Suggested long-term 1,200–1,500 range is nonbinding. Prioritize accurate, tested enrichment over size.

## UI and cross-surface behavior

Use compact existing Personal comfort UI for Flexible/Strict preference, per profile. Explain that flexible may suggest other styles; strict restricts ordinary choices but keeps required equipment. No forced setup for upgrades. Group full outfit by meaningful layer, making thermal underlayers distinct from trousers; keep Home clothing-first and compact. Existing dashboard modes, alerts, native widgets and KWGT should show consistent labels with appropriate abbreviated text. Existing KWGT variable names, slot semantics, units, templates, sharing privacy and defaults remain compatible. No new variables are necessary just to change display terminology. Widgets, notifications and KWGT should continue their documented profile policy. Update settings backup and wardrobe/profile export using established credential protection; no data loss.

## Additive aesthetic/vibe metadata

The owner requested planning for independent fashion aesthetics and temporary moods; see [Style & Mood research/specification](STYLE_MOOD_RESEARCH_AND_SPEC.md) and [candidate vocabulary](STYLE_MOOD_VOCABULARY.csv). Add optional reviewed visual-affinity descriptors linked to stable garment IDs, independent of existing style/occasion, physical attributes, gender-associated preference and body coverage. No generic attribute may imply actual owned garment color, material or protection. Only validated mood/aesthetic options and bounded ranking with baseline preservation may ship after authorization. Broader brainstorming remains [open for review](BRAINSTORM_REVIEW.md).

## Approved complementary features — integrated contract

See [consolidated implementation guide](CODEX_IMPLEMENTATION_GUIDE.md) and [research pack](research-pack/README.md) for owner-approved clothing families, educational fabrics, style/mood, compatible outfit layers, opt-in convenience, coarse color coordination and qualitative recommendation priority. Keep actual garment facts separate from generic references; never use candidate family, material or color as evidence of protection. Preserve every public catalog ID and enforce weather/coverage eligibility before rank. The other partial/deferred brainstorm proposals are not authorized.
