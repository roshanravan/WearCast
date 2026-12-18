# Codex implementation-ready R&D pack — v1.6.7

Prepared 2026-12-18 from catalog blob `bbb5a52cb3148e8adf660da532a8c2d1e49a1faf` (797 records; main `d605bef228ebd5392dc408d746d360623b49be25`, v1.6.6 baseline). This is documentation, static computation, reusable seed data and reference fixtures only. No production implementation or release authorization. Do not treat generated family/affinity hints as prevalidated runtime properties. Recheck current source blob before reuse; preserve historical IDs. See [scope and execution guide](../CODEX_IMPLEMENTATION_GUIDE.md).

## Token-efficient reading order

1. Read this compact summary, then the [implementation guide](../CODEX_IMPLEMENTATION_GUIDE.md) and [acceptance tracker](../ACCEPTANCE.md). Use existing Kotlin decision points and catalog tooling.
2. Consume machine-readable tables by script, indexed lookup by ID, or filtering subsets. Do not paste all 797 rows into the model context, re-read the full catalog to rediscover counts, or re-research already cited general concepts. Inspect only flagged records, representative examples and unresolved decisions. Reconcile any source change first.
3. Use the seed dictionaries and reference tests as starting contracts, not automatic production imports. Use generated diffs/reports and validate each applied mapping with existing source and constraints. No mandatory fixed catalog count. Preserve all older entries. 
4. Run the existing tests and fixture expansion in the actual Android repo after separate authorization. No live API use, new provider, catalog-wide guessed properties or image generation for this phase.

## Computed facts

- 797 unique IDs; 591 comfort, 133 conditional and 73 essential records. 508 with style metadata; 365 shared, 117 women, 26 men, 289 unclassified (many existing activity/gear items).
- 101 coarse family **candidate groupings** from category/subcategory and conservative category-bound name patterns, not 101 proven interchangeable families. The candidate table includes every ID. 297 records flagged for retained baseline activity/protection review (heuristic guardrail, not count of PPE).
- 347 everyday ordinary garment rows with one or more candidate aesthetic associations (660 associations across 33 candidate aesthetics). This is simple candidate generation based on names and prior style tags; some looks have sparse, imperfect coverage. Only vetted mappings may ship. Others explicitly remain unknown. No true color, composition, weather performance or universal taste is inferred.
- 770 records lack explicit legacy `layering`; many instead have style slots or pre-existing activity rules. Proposed display-layer clarifications for thermal-top, thermal-leggings and moto-thermal-riding-leggings are review notes, not license to change functional layer requirements. Protect actual baseline outfits.
- Legacy non-null field counts: insulation 18, breathability 9, moisture 6, wind 2, water 9, layering 27, UV 1, UPF 0, quick_drying 1, reflectivity 2, traction 1. These sparse fields cannot support automatic weather-equivalence classification of additional items.
- 17 non-material caution strings in 16 items' `style.material_hints` identified. Move/represent these as guidance with preserved semantics only after reviewing schema/legacy compatibility; don't treat them as textile types.
- Five normalized name/alias collisions: insulated winter boots, reflective vest, headlamp, spare dry clothing and balaclava. Ordinary/protective variants remain distinct.
- 20 potential construction/fit/material variants compared against the current catalog; exact names absent, nearby IDs verified. They are **not** 20 mandatory new IDs; use a family, alias or confirmed attribute when sufficient.

## Files

| File | Use |
| --- | --- |
| [CATALOG_AUDIT_SUMMARY.json](CATALOG_AUDIT_SUMMARY.json) | Small aggregate baseline and coverage counts; examine first. |
| [CATALOG_REVIEW_797.csv](CATALOG_REVIEW_797.csv) | 797 individually indexed rows, existing attributes, review flags and candidate classification. |
| [AESTHETIC_CANDIDATES.csv](AESTHETIC_CANDIDATES.csv) | 347 proposed ordinary garment→aesthetic candidate rows, review required; full [original vocabulary](../STYLE_MOOD_VOCABULARY.csv). |
| [MATERIAL_HINT_REVIEW.csv](MATERIAL_HINT_REVIEW.csv) | 17 exact caution-note values, 16 affected IDs. |
| [GAP_CANDIDATE_SEED.csv](GAP_CANDIDATE_SEED.csv) | 20 focused potential variants and nearby valid IDs; no forced additions. |
| [FABRIC_REFERENCE_SEED.csv](FABRIC_REFERENCE_SEED.csv) | 30 distinct fiber/fill/construction/appearance reference entries; aliases, educational tendencies and explicit limits. |
| [CONVENIENCE_PREFERENCES.csv](CONVENIENCE_PREFERENCES.csv) | 12 candidate controls, required evidence and safe ranking semantics. |
| [COLOR_FAMILIES.csv](COLOR_FAMILIES.csv) | 23 coarse color concepts including multi/unknown; illustrative sRGB swatches only. |
| [COLOR_PALETTES.json](COLOR_PALETTES.json) | Seven optional editorial color palettes. |
| [LAYER_COMPATIBILITY_RULES.csv](LAYER_COMPATIBILITY_RULES.csv) | 20 role/combination hard rules and guardrails to translate to native Kotlin. |
| [RANKING_REFERENCE_FIXTURES.json](RANKING_REFERENCE_FIXTURES.json) | 22 synthetic acceptance cases for proposed ordering/filtering; all referenced IDs exist. |
| [rank_reference.mjs](rank_reference.mjs) | Executable pure reference ordering implementation; not a production recommendation engine; actual weather/coverage eligibility supplied by fixture. |
| [generate_review.mjs](generate_review.mjs) | Reproducible read-only source catalog computation; writes only to a fresh review directory; no dependencies. |

### Verified pre-development computation

Local Node v24.24.0 ran the documentation-only generator against the real source catalog bytes and reported the exact Git blob SHA above, 797 records, 347 aesthetic candidate rows and 17 note values. CSV output counts including headers: 798, 348 and 18 respectively. The pure reference ranking script passed all 22 synthetic fixture checks. These are **not** Kotlin implementation, Android app tests, validated outfit predictions, physical-device tests, or release evidence. Before using fixtures, revisit the exact required profile/default behavior, guard baseline weather decisions and adapt code to native types; test equivalent actual app outcomes and all pre-existing tests.

From repo root (manual development tools; not an instruction to execute before owner approves):

```sh
node docs/development/clothing-catalog-refinement/research-pack/generate_review.mjs app/src/main/assets/catalog.json /tmp/wearcast-catalog-review-new
node docs/development/clothing-catalog-refinement/research-pack/rank_reference.mjs
```

Use a fresh output directory. The filename CATALOG_REVIEW_797.csv records this baseline; if source gains rows, validate count in summary and explain the change, not silently compare against 797. No script writes to production assets.

## Reference research (design and educational context, not copied datasets)

| ID | Reference | Application |
| --- | --- | --- |
| UGA_FIBER | [University of Georgia Extension: Fiber Types](https://site.extension.uga.edu/textiles/textile-basics/fiber-types/) | Broad fiber taxonomy and qualitative tendencies. |
| GWU_FIBER | [The George Washington University Museum and The Textile Museum: Fiber](https://museum.gwu.edu/fiber) | Common fibers, general characteristics and limitations. |
| MET_PLANT | [Metropolitan Museum of Art: Plant Fibers](https://www.metmuseum.org/exhibitions/listings/2016/plant-fibers/exhibition-themes) | Plant fiber families and influence of construction/processing. |
| EU_FIBER | [EU Annex I textile fiber names](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=celex%3A32011R1007) | Fiber terminology reference only, not a compliance claim or legal advice. |
| TAMU_FIBER | [Texas A&M AgriLife Extension fiber/material reference](https://d24-h.tamu.edu/files/2023/02/D2D-Performance-Properties-in-Fibers-and-Fabrics-Copy.pdf) | Qualitative textile identification; garment care is not inferred from fiber. |
| FTC_FIBER | [FTC apparel and labeling](https://www.ftc.gov/news-events/topics/tools-consumers/apparel-labeling) | Treat composition and care as label/product evidence, do not invent percentages or material certification. |
| FTC_CARE | [FTC care labeling rule](https://www.ftc.gov/legal-library/browse/rules/care-labeling-textile-wearing-apparel-certain-piece-goods-text) | Use actual care labels for specific garment care; this pack makes no legal compliance or washer instructions claim. |
| REI_LAYER | [REI layering basics](https://www.rei.com/learn/expert-advice/layering-basics.html) | Distinguish moisture/next-to-skin, insulation and weather shell functions in design. Not a physiological or safety certification. |
| W3C_COLOR | [CSS Color 4](https://www.w3.org/TR/css-color-4/) | Standard representation of named/quantified color. Our seven palettes and swatches are original editorial choices, not an objective coordination model. |
| FASHION_VOCAB | [Prior style research and sources](../STYLE_MOOD_RESEARCH_AND_SPEC.md#1-research-and-design-conclusions) | Distinct garment attributes, aesthetics, concept labels and controlled aliases. |

The seed rows are conservative original summaries or explicitly marked candidate mappings. Some materials are present only as generic reference names; construction terminology is not proof of actual performance. No external data, imagery, product database or model copied. Do not claim specific thermal ratings, medical appropriateness, washing instructions, allergen safety, UPF, waterproofness or PPE standards from these entries. 
