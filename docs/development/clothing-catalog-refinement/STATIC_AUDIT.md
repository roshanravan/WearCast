# Read-only baseline audit — 2026-12-18

Source: released v1.6.6; original audit performed by reading bundled JSON, Kotlin source and existing tests. No Android runtime rerun, external product validation or code changes were performed. Reconfirm all counts and behavior when beginning authorized work.

## Inventory

797 unique catalog IDs. Category counts: base 196; middle 52; outer 93; lower 146; footwear 85; socks 26; accessory 99; equipment 100. Style metadata exists for 508 records. Affinity is all/shared 365, women 117, men 26; 289 records have no style metadata. This includes specialized legacy garments and 100 equipment records, not 289 proven defects. Motorcycling has 181 existing dedicated records.

| Category | Shared | Women | Men | No style metadata |
| --- | ---: | ---: | ---: | ---: |
| Base | 90 | 76 | 10 | 20 |
| Middle | 37 | 2 | 2 | 11 |
| Outer | 56 | 3 | 5 | 29 |
| Lower | 77 | 35 | 8 | 26 |
| Footwear | 51 | 0 | 1 | 33 |
| Socks | 12 | 0 | 0 | 14 |
| Accessory | 42 | 1 | 0 | 56 |
| Equipment | 0 | 0 | 0 | 100 |
| Total | 365 | 117 | 26 | 289 |

Season tags within the 508 style records (overlap across seasons; not distinct counts): spring 458, summer 350, autumn 418, winter 311. Existing catalog covers all seasons but the current personalized recommendation path mainly uses spring and summer eligibility. The 483 additions are principally style-only; current catalog tests intentionally check that style-only IDs have no legacy activity uses and their legacy thermal/protection properties are unknown. A style name alone does not justify changing those properties.

## Observed issues and reproduction

| Finding | Evidence | Significance |
| --- | --- | --- |
| Affinity is advisory, not a filter | PersonalStyle.personalize scores an affinity match +8 and shared +4 (unless all styles). It does not exclude opposite-affinity items in its candidate filter. Custom include adds +150; style/coverage/favorite scores can outrank affinity. | High: explicit strict matching is absent. Not proof of every possible runtime outfit. |
| Men's/Modest at 28 C example | Static reproduction of the existing candidate predicate on catalog JSON: 158 primary-slot candidates, 76 shared, 69 women, 13 men. This is candidate eligibility, not a selected outfit or Android test result. | High: opposite-affinity candidates can compete. |
| Conservative fallback bypasses style | PersonalStyle.personalize returns baseline for cold comfort below 15 C, unsafe/uncertain context, and most specialized activities; weather rules select the original IDs. | High: terminology and fit preference are not reflected in many conditions. Keep protective rules intact. |
| Thermal leggings | thermal-leggings is LOWER, style affinity all, slot lower_primary, weather cold, insulation warm, layering null. Engine adds this ID when freezing; ordinary trousers also remain. style-long-underwear-bottoms already exists as shared optional underwear. | Medium: valid shared thermal garment, ambiguous layering/label—not inherently a gender bug. Clarify both roles without merging distinct records blindly. |
| Thermal top | thermal-top has shared affinity, base layering, upper_primary and the alias Women's thermal base-layer top. | Medium: add neutral and men's aliases; review intended layer slot semantics. |
| Name/cut evidence | Current coverage helper uses ID substrings and a small set of explicit IDs, with some user-confirmed sleeve/hem fields. | High: add structured known/unknown/partial coverage and preserve confirmation rules. |
| Shared footwear and underwear | Shared tags include ballet flats, dress flats, pumps, stiletto pumps, boxer briefs, bikini briefs, and various other types. | Medium: inspect typical presentation and actual fit variants; shared may be intentional. Do not automatically gender-restrict from names. |
| Candidate footwear and styles | Current personalized footwear uses a name whitelist and existing everyday/context and season filters. | Medium: review validated role/family-based matching; do not automatically recommend unsuitable footwear or underlayers as primary items. |
| Test coverage | CatalogTest iterates all style/affinity presets for determinism, primary slots and everyday context, preserves safety and checks sample men/office and women/evening outputs. It does not assert exclusion of oppositely tagged garments or cold-weather preference naming. | High: add explicit behavioral tests for proposed matching modes and surface parity. |

## Review boundaries

Examples such as skirts, kilts, tunics, heels, swimwear and underwear may have cultural, individual or construction-specific meaning. Mark proposed affinities as defaults or suitability tags rather than claims about who is allowed to wear an item. Use a reasoned review and explicit ambiguity state rather than assuming identity. Keep the full master catalog browsable.

Primary upstream evidence: [catalog asset](../../../app/src/main/assets/catalog.json), [recommendation rules](../../../app/src/main/java/com/wearcast/app/ClothingCatalog.kt), [style ranking](../../../app/src/main/java/com/wearcast/app/PersonalStyle.kt), [tests](../../../app/src/test/java/com/wearcast/app/CatalogTest.kt), [catalog audit](../../CATALOG.md), [historical guide](../../PERSONAL_STYLE.md).
