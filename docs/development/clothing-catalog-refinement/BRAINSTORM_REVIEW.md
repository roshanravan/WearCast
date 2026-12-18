# Personal Clothing Intelligence — owner decision register (open)

Updated 2026-12-18. This is an **unfinished brainstorming register**, not a release plan. The owner requested Style & Mood Intelligence to be incorporated into the proposed v1.6.7 planning scope; the owner is still reviewing the preceding broader brainstorm. Nothing here authorizes implementation, a version bump or release. Do not merge unrelated candidates into v1.6.7 by default, commit runtime changes, or assign future milestones until explicitly approved.

## Already in proposed v1.6.7 planning scope (execution not authorized)

- Existing [catalog/refinement workstreams](DEVELOPMENT_PLAN.md): audit, canonical garment families, fit/presentation metadata, aliases, structured coverage, layering distinction, strict/flexible matching and bounded weather-safe personalization, evidence-aware gaps and regression.
- [Style & Mood Intelligence](STYLE_MOOD_RESEARCH_AND_SPEC.md): separate aesthetic/vibe registry, optional temporary Today's Vibe, preference/intensity controls, deterministic ranking and limited contextual matching. Proposed detailed labels and UI are still reviewable. Use existing catalog where possible, and document tested feature coverage.
- Preserve existing app, profiles, wardrobe, weather sources, all 18 widgets, KWGT, settings, safety and privacy. No publication until separately authorized.

## Additional ideas still awaiting decisions

| ID | Candidate | Intended improvement | Boundary / decision still needed |
| --- | --- | --- | --- |
| BRAIN-01 | More detailed clothing families, materials/construction variants | Enrich shared catalog without duplicates | Basic families already in v1.6.7; broad new systems or variants beyond focused gap audit still under review. |
| BRAIN-02 | Dedicated fabric reference / materials intelligence | Composition vs construction, drape, moisture, drying, insulation, weave and lining | No new measured ratings from generic fabric, distinguish actual label evidence; reference sources and license needed. |
| BRAIN-03 | Alternative outfit intelligence | Multiple complete alternatives (casual, office, sporty, occasion) and "try another" | Exact count, wardrobe filtering and output UI undecided. Not a full generator in v1.6.7. |
| BRAIN-04 | Additional practical style combinations | Classic, Old Money, Streetwear, Luxury Casual, Preppy, Business Formal, Bohemian, Minimalist, Techwear, Vintage, Gorpcore, Traditional, Athleisure, Motorcycle Casual, Resort Wear | Relevant aesthetic suggestions included in Style & Mood vocabulary; broader fashion/dress-code system remains pending. |
| BRAIN-05 | Environment-aware clothing | Office, home, public transit, driving, outdoor work, shopping, restaurant, beach, indoor heating/cooling and changing exposure | User-selectable context and time, no assumed indoor temperature or GPS tracking; decide how to represent mixed itinerary. |
| BRAIN-06 | Independent body comfort zones | Warm/normal/cold hands, feet, head/ears, upper body, legs and neck | Optional personal feedback, no physiology claims or overrides of protection. |
| BRAIN-07 | Full clothing compatibility engine | Layer bulk, fit overlaps, fabric/garment combinations, separate insulation/shell, one-piece rules, weather and activity footwear; gear compatibility | Basic semantic layer roles already in v1.6.7; deeper construction/garment matching requires evidence and separate scope. |
| BRAIN-08 | Convenience preferences | Pockets, fewer layers, wrinkle resistance, drying, machine washing, no dry clean, nonrestrictive cuts, walking/travel, removable layers | Use verified garment properties, keep preferences distinct from safety/hard constraints. |
| BRAIN-09 | Deterministic color coordination | Neutral/earth/smart casual/monochrome/pastel palettes; preferences and excluded colors; wardrobe coordination | Basic color cues in Style & Mood are optional tags; full palette/color pairing engine pending. Unknown actual color stays unknown. |
| BRAIN-10 | Wardrobe lifecycle | Times worn, last worn, season, laundry, condition, saved combinations, optional estimated cost per wear, storage, travel/packing and care | Decide tracking/consent and storage; no automatic logging of wearing or expenditure. |
| BRAIN-11 | Recommendation priority | Essential/conditional/optional cues with reasons and evidence confidence | Do not weaken existing essentials; decide UI and terminology. |
| BRAIN-12 | Wardrobe gap analysis | Distinguish weather/activity essentials, seasonal gaps, versatile items, redundancy and owned substitutes | No shopping pressure, no false guarantees about equipment. Decide how this relates to existing missing-item suggestions. |
| BRAIN-13 | Personal clothing rule editor | Never recommend sandals, weekend jeans, carry layer, office days, avoid wool, loose humid-day fits, earlier gloves, owned-first | Typed local rules, conflict and precedence semantics, reset and validation; no arbitrary scripting. |
| BRAIN-14 | Broader outfit/style expansion | Cultural and traditional, adaptive/accessibility, maternity, formality, travel, leisure, specialized sports and climates | Focused verified gaps already permitted in catalog plan after execution authorization; broad dedicated systems remain candidates. |

All rows above are **Under owner review**, not approved for execution. The previously discussed 1,200–1,500 catalog range remains a long-term aspiration, not a patch release requirement. The v1.7 and later roadmap and independent F-Droid/Google Play/Samsung decisions remain unchanged. Keep the review open and append future suggestions/owner selections rather than silently removing or converting unselected ideas.

## Owner decision update — seven included, six excluded (2026-12-18)

The original 13-proposal decision is now recorded exactly: **include 1, 2, 4, 7, 8, 9, 11**. This supersedes the earlier blanket "Under owner review" statement for those seven. They map to BRAIN-01,02,04,07,08,09,11. Approve bounded versions as specified in the [controlling implementation guide](CODEX_IMPLEMENTATION_GUIDE.md) and [research pack](research-pack/README.md); all still pending separate execution authorization. BRAIN-03,05,12 (partially recommended, not selected) and BRAIN-06,10,13 (deferred) remain outside v1.6.7. BRAIN-14 is an additional broad gap-expansion review item; bounded verified catalog gaps are covered by #1, broad expansion remains undecided. Keep remaining proposals available for a separate owner decision without moving them into the later roadmap or starting them.
