# Personal Style & Comfort: catalog seed and import contract

This is the owner-approved next-release input for Codex, not the runtime catalog and not a scientific/medical clothing database. See [implementation plan](DEVELOPMENT_PLAN.md). All names and text are original generic garment taxonomy; no retailer data, images, trademarks, or product performance measurements are included. The two manufacturer's names in the plan are explicitly regression test inputs from owner. Use existing licenses and attribution practices. 

## Seed contents

| File | Records |
|---|---:|
| catalog_tops.csv | 203 |
| catalog_bottoms_and_one_piece.csv | 195 |
| catalog_footwear_and_accessories.csv | 107 |
| Total | 505 |

480 new candidate ids, 25 enrichments to existing catalog ids. 362 shared/suitable for all affinities, 115 women's-fashion-associated candidates, 28 men's-fashion-associated candidates. These affinity tags are suggestions, not restrictions, and unisex/shared categories apply to both men's and women's choices. Actual runtime total will depend on merge and further expansion; theoretical maximum of this seed alone is 314 + 480 = 794 before synonym/cut deduplication. Do not treat that count as a release quota. One generic Balaclava label overlaps existing motorcycle-specific `moto-balaclava`; retain the context distinction. Existing catalog includes 314 items and specialized footwear, equipment, and activity protection; do NOT import the seed instead of it.

## Columns

UTF-8 CSV with headers. Values in semicolon-separated columns are lists. Quoted values follow normal CSV escaping. Review all records; process as data only.

| Column | Interpretation |
|---|---|
| id | Proposed stable slug. An existing ID is always an enrichment (never replace it). For a new canonical equivalent map seed ID to existing one rather than invent duplicates. |
| operation | add_candidate or enrich_existing; determines merge workflow. |
| name | Generic item label, editable for canonical naming; aliases support alternate regional spellings and manufacturer text recognition. |
| category | Existing enum or proposed FULL_BODY. Requires backward-compatible category/slot model (see plan), not blindly parsed by schema 1. |
| subcategory | Proposed semantic family; map to existing category/subcategory where appropriate. |
| slots | Nominal outfit requirements occupied, semicolon-delimited. `component_set` must resolve constituent pieces before use. `upper_overlay` requires an independent compatible primary top. `swim`, `swim_upper`, `swim_lower` and optional underlayer slots cannot fulfill everyday primary slots. |
| coverage | Nominal garment-region hint or variable, **not verified exact skin coverage**. Use only within intended role and actual cut; many seed groups intentionally variable. Confirm or derive individual type-specific region vectors during merge. For literal region hints, do not assume entire region covered; convert to full/partial/open/unknown per actual garment construction. |
| season | Search/ranking hints spring, summer, autumn, winter (not month/date or fixed climate). Region, wind, temperature, precipitation, intended use and actual properties trump season. |
| weight | Qualitative candidate hint light, light_medium, medium, medium_heavy, heavy, variable; not actual GSM, insulation/clo, performance specification or measured comfort range. |
| material_hints | Common possible materials; not factual composition of any specific garment. Never copy into recognized owned item as verified material. |
| affinity | all, men, women, a weak presentation/ranking hint only. Never hard filter wardrobe browsing, manual entry or user preferences; no gender inference. |
| styles | Multi-tag stable style ids matching plan; optional future ids may be added after validation. |
| aliases | Search synonyms, not automatic ownership/equipment/protection evidence. |
| context | everyday, optional_underlayer, swimming_only, resort_only, sleep_lounge_only. Clothing may have multiple suitable occasions after review. Never suggest swimsuit as everyday primary outfit, pajamas as office attire, or underwear alone outside intentional context. |
| notes | Ambiguity, mapping, safety, layering or context review guidance. |

## Runtime model and validation
Prefer immutable versioned catalog asset/data schema, deterministic local parser, distinct preference model. Preserve old stable IDs and category decoding (including old export/backup formats), explicit unknowns and activity use mappings. Extend `CatalogItem` typed metadata rather than overloading free-form existing properties; ensure unknown future data handled safely and backward-compatible migration. Derive concise label/localizable keys. Distinguish:
- Garment type and optional variant attributes: fit, sleeve length (sleeveless/short/elbow/three-quarter/long/unknown), hem (short/knee/midi/ankle/floor/unknown), closure and neckline, back and torso coverage, loose/fitted, fabric and fabric weight, layers and slots, body regions with full/partial/open/unknown; warmth/insulation qualitative and separately validated; weather suitability and restrictions; style affinity; occasion and activity eligibility; aliases.
- For seed rows with ambiguous coverage, supply verified generic type rules only when the named cut implies the region (e.g. sleeveless exposes arms, crop may expose midriff, high neck generally covers more neckline, long sleeve covers forearms, full-length trousers usually cover legs); still mark ambiguous cuts and partial coverage. Do not claim exposed body percentages. An actual owned garment's user-confirmed attributes take precedence over generic type defaults; strict region preferences require positive coverage evidence from garment type or confirmed attributes, not ambiguous classification. Compose overlapping layer coverage; allow optional secure fallback for strict requirements.
- Coverage fine-grain region set: neckline, shoulders, upper arms, forearms, midriff, upper back, lower back, pelvis, upper thighs, lower thighs, knees, calves/lower legs, ankles, feet, head/hair. Unknown by default for unexamined region. Partial does not satisfy strict covered. Accessory coverage (scarf/headwear/boots) may supplement clothing where appropriate, not substitute incompatible layers. User may choose optional head/hair preferences; do not gate gender or infer culture.
- Waterproof, wind resistance, breathability, moisture, reflective/traction, insulation, UV/UPF and PPE certification remain independent attributes with provenance and existing conservative verification. Generic fashion rainwear or material can be a candidate, NOT a verified protective substitute. Label explicit uncertainty.
- User-specific aliases/cut fields are not new canonical types by default. Merge aliases carefully: e.g., blazer and suit jacket may be distinct cuts/occasion; generic dress trousers vs men's suit trousers may share canonical id; fashion biker jacket must not map to motorcycle PPE; half-zip sweatshirt vs knit sweater recognized separately; cotton alone not a warmth rating.
- Add missing internationally useful styles, genders/presentations, seasonal lightweight/heavy variants, accessories, hosiery and climate-specific practical choices. Review the seed's traditional references respectfully; never infer identity from garment. Avoid unnecessary brand-specific rows and unsupported claims. Consider women-oriented and men-oriented seasonal capsule combinations, but use shared garment ids wherever type is shared. Include localized display text as project supports.

## Minimum audit report
Produce an actual source-to-runtime mapping with add/enrich/merge/skip decisions and rationale, baseline ids preserved, count by category and style affinity, season notes, duplicate alias ambiguity and correction, schema/compatibility/migration tests, explicit unknowns, full-body/part layering tests, and evidence that every activity variant's required categories and essential gear still work. Include stale documentation correction. Test cold/heat/wet/wind and missing forecast conditions, including women/men/shared, wardrobe gaps, travel, widgets/notifications. Report actual final numbers and tests rather than promising all coverage from a spreadsheet. 
