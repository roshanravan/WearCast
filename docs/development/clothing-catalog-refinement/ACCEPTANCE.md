# v1.6.7 proposed acceptance gates

All checks are pending. This document describes gates after a separate owner authorization; it does not authorize implementation or publishing. Test a fixed source revision and archive actual results, commands, environment and limitations. Do not mark planned checks as passed.

| Gate | Required checks |
| --- | --- |
| Inventory & schema | Re-run existing catalog generation and audit; confirm all 797 baseline IDs remain resolvable and references remain meaningful, uniqueness, backward JSON decoding, new metadata validation, explicit unknowns and no accidental ID churn. Produce reproducible before/after catalog counts and gap/decision report; show real additions vs labels or enrichments. |
| Preferences | Test men's/women's/universal/all/custom, Flexible vs Strict, default/unset and upgrade profile migration; strict cannot select ineligible ordinary garments due to style, ownership, coverage score or favorites; explicit custom overrides have documented precedence. Manual browse/import unrestricted. |
| Layers & thermal naming | Reproduce v1.6.6 screenshot scenario (4 C measured, near/below 0 C apparent/temperature) with frozen synthetic data; test both sides of freezing and 15/26 C transitions and verify correct thermal layer role, ordinary trousers preserved, clear display name and correct primary-slot count. Verify one-piece garments and sets/overlays, underwear, shoes, socks. |
| Weather safety | Re-run baseline cold/heat, rain/snow, wind/gust, UV, visibility, freezing rain, stale/unknown/partial forecasts and temperature swings. Maintain original essential PPE and precaution advice across all 13 profiles/50 variants. Never substitute an unverified lighter or protective item. |
| Coverage & fit | Verify all five presets and all existing body-region controls independently of presentation, explicit/unknown/partial values, user overrides, all four seasons and varied climates. Strict coverage requires positive evidence; no false certainty from aliases or generic materials. |
| Recognition | Exact and partial names, known manufacturer descriptions, synonyms, ambiguous terms, collision with motorcycle gear, text/OCR/URL/import/edit review, canonical IDs and user-entered names. No provider API keys or live paid calls needed for acceptance. |
| Wardrobe & cross-surface | Profile privacy/isolation, ready/favorite/laundry/unavailable and custom names, saved outfits, missing items, travel packing, Home/Plan Your Day/Activities, notifications, native widgets and existing KWGT clothing outputs. Assert comparable context produces the same semantic layer and appropriate presentation; preserve default vs selected profile policy. |
| Backup/migration | Verify in-place migration from v1.6.6 and earlier supported fixtures with same signer when a signed candidate is independently authorized. Standard and encrypted settings transfer, profile/wardrobe import/export and old aliases; retain credentials securely without exposure; preserve widgets and all preferences. |
| UI/accessibility | Existing compact settings, TalkBack, large text, small/wide screens, foldable/tablet layouts through emulators where available, light/dark/AMOLED/system, no new compulsory settings prompts. No UI redesign beyond material settings/outfit changes. |
| Regression & performance | Re-run relevant JVM/Android tests, lint, release build and existing full-release pipeline tests. Compare deterministic outcomes, cold start/catalog load and recommendation time; no new network requests, API costs or large unneeded asset growth. |
| Evidence & documentation | Record final counts, alias/coverage audit, tests pass/fail, omitted work and physical/store gaps honestly. Update docs and website only for verified shipped changes, only authentic captures of substantially changed screens; preserve existing gallery. |
| Release gate | No release, signing, tag or store submission during this documentation-only scope. Later full stable GitHub release requires owner's separate authorization, mandatory checks green, production signing verification, version/tag/asset/checksum verification and website/changelog consistency. F-Droid, Play and other stores remain separately decided. |

Minimum test matrix covers presentation × matching mode × coverage preset × representative weather/activity contexts. Use pairwise/targeted scenarios for the extended dimensions plus exhaustive all-activity protection regressions. Do not claim laboratory validation of physiological comfort or protective equipment. Failure must prevent the affected feature from shipping or be explicitly deferred with a safe default and evidence.

## Style & Mood Intelligence addendum — pending tests

| Gate | Required result after separate execution authorization |
| --- | --- |
| Vocabulary | Validate exactly one canonical concept ID per registry entry, aliases/related mappings, no broken links to the 16 legacy style IDs, and explicit reviewed/deferred status; no inert selectable concepts. All candidate suggestions retained in research docs, not necessarily shipped. |
| Neutral baseline | With feature absent/automatic and intensity zero, reproduce baseline recommendation behavior, saved profile settings and existing protective equipment. No added prompts or mandatory aesthetic on upgrade. |
| Ranking | Exercise every shipped aesthetic/mood in representative dry mild/hot conditions; meaningful changes where validated garment alternatives exist, deterministic ties, bounded weighting, multiple-style normalization and honest no-match fallback. |
| Protection and preference | Test all 13 profiles/50 activity variants, cold/heat, rain/snow, high UV, missing and stale weather; no style override to required protection, apparent temperature or sensitivity. Strict presentation and coverage preserved even with Sexy/Bold or high intensity. Unknown garment color/material/coverage not promoted as fact. |
| State and privacy | Current/temporary vs default profile, local-date reset, explicit clearing, backup/migration only of durable choices, no unrequested mood broadcasting, lock screen/notifications or KWGT export, no AI/cloud calls, no profile emotion inference. |
| UI and interactions | Small optional Today's Vibe control, searchable labels, available/unsupported choice feedback, accessibility, theme and adaptive layout; existing Home, Occasion and Personal comfort preserved. |
| Documentation and scope | Actual implementation/disposition report and changed-screen-only captures if later published; broader brainstorm remains under review and unimplemented without separate decision. |

## Seven selected proposals: additional gates

| Gate | Required result after separate owner execution authorization |
| --- | --- |
| Computed seed review | Match baseline 797 IDs or reconcile any source change; use candidate table + review dispositions (including 17 non-material notes/16 records, five collisions, 20 possible gaps); no guessed property values or false family equivalence. All new metadata optional and backward-compatible. |
| Fabric | Reference includes distinctions between fiber, fill, construction, finish and visual descriptor; actual care/composition not derived from hints; label evidence retained. No cloud or embedded third-party dataset. |
| Convenience | Controls work only on known eligible properties/roles; unknown neutral, confirmed conflict handled without weakening required equipment, existing fewer-layers/fit/care and availability preserved. No new rule editor. |
| Color | Normalize explicit aliases, distinguish generic/confirmed/unreported colors, known palettes optional and preference only; unknown does not earn color matches and no outfit becomes inappropriate due to color. Color text accessible with no reliance on swatch alone. |
| Compatibility | Port 20 proposed rules as relevant; validate upper/lower primary, thermals, overlays, one-piece, shell/insulation, footwear and essential/protective equipment through real app tests. |
| Priority & confidence | Original essential/conditional semantics preserved; recommended/optional label and compact reason correct; uncertain weather or evidence not translated to false probability or safety assertion. |
| Ranking reference | 22 pure synthetic cases passed the pre-development reference JS, NOT Kotlin/runtime. Port equivalent behavior to actual source, expand to all shipped options and weather/activities, assert installed build outputs and regression. |
| Scope | No new alternative-outfit generator, environment model, expanded gap system, body-zone comfort, lifecycle history or rules editor. Existing behavior preserved. |
