# SmartScan 2.0 development and checkpoints

Branch starts from stable v1.6.2 application source and its Website 2.0 documentation. Publication is unauthorized.

## Audited causes

- Existing shared visual schema requests only name and color. Adapters cannot populate additional fields from this schema.
- Unknown categories fall back to BASE, including conventional sweatshirts. Exact catalog name matching alone does not classify common product names.
- Existing product retrieval uses public JSON-LD, rejects ambiguous product objects, but maps only a subset of product characteristics. A bare product name never performs a lookup.
- The editor expands every field together, including traction and technical attributes irrelevant to many garments.
- Bitmap decoding applies EXIF transforms and strips metadata using JPEG. The original implementation rejects any normalized JPEG above one MB instead of attempting lower quality or resolution.
- Provider model enumeration establishes availability or generation support, but does not establish vision or structured-output support on most providers. Existing free-only OpenRouter filtering is stricter.
- Existing strict one-object response assumptions may reject a provider response with several content parts. Small output budgets can also cause incomplete structured responses. This is a compatibility risk requiring fixture/live testing; no actual failed account response was supplied.

## Provider audit

| Provider | Existing endpoint family | Authentication | Limit |
| --- | --- | --- | --- |
| Gemini | generateContent with inline JPEG | x-goog-api-key | generateContent model discovery alone cannot establish vision |
| OpenAI | Responses, input_image and strict schema | Bearer | Account/model vision and structured output access must be verified |
| Grok | Responses | Bearer | Model capability may vary |
| Claude | Messages, base64 image blocks | x-api-key and anthropic-version | Model must support structured output |
| OpenRouter | Chat Completions, image URL | Bearer | Free routes must meet image and schema requirements; separate paid consent |
| Groq, Mistral, Together | Chat Completions | Bearer | Provider-specific models and structured output vary |
| Custom HTTPS and local HTTPS | Compatible Chat Completions | Optional local key, user-supplied endpoint | Endpoint trust and model compatibility are external |

No authenticated provider calls or private photos have been used. Provider format references: [Gemini structured outputs](https://ai.google.dev/gemini-api/docs/structured-output), [Gemini image inputs](https://ai.google.dev/gemini-api/docs/image-understanding), [OpenAI image inputs](https://platform.openai.com/docs/guides/images-vision).

## Product evidence

Columbia's published [style 1411621 page](https://www.columbia.com/p/mens-hart-mountain-ii-half-zip-1411621.html) lists a cotton/polyester 60/40 sueded fleece, 280 gsm weight, medium warmth and regular fit. Treat style-specific claims as applicable only to an exact match. Tommy Hilfiger product names without a verified style or source are ambiguous. Do not assign exact materials or a manufacturer identifier.

## Checkpoint policy

Track local implementation and synthetic fixture results separately from live provider and physical acceptance. Preserve garment storage, safety logic, FOSS restrictions and release identities. Do not merge/tag/sign/publish without owner authorization.

## Implementation and acceptance tracker

| Scope | Implementation | Evidence / remaining work |
| --- | --- | --- |
| Name, text, pasted specifications | Offline classification and conservative field suggestions | Columbia and Tommy Hilfiger fixture cases; explicit external search handoff by name; no automatic internet search |
| Product URL | Existing HTTPS structured product import, extended identifiers and explicit additional properties | Synthetic structured metadata fixtures; sites without permitted structured metadata still require manual specifications |
| Visual recognition | Expanded shared schema and provenance, model filtering, revised token budgets and bounded JPEG compression | Synthetic adapter contracts; live vision results remain unverified for every account/model pair |
| Garment editor | Full-screen layout, collapsible property groups, category-aware display, selection review and explicit category confirmation | Compilation, lint and Android 15 emulator accessibility-tree walkthrough passed for text review and save; broader physical and keyboard testing pending |
| Multi-image processing | Existing offline OCR batch; optional cloud recognition accepts one selected photo and optional text per request | Combined photo plus optional product description now implemented across adapters; multi-view cloud fusion remains open |
| Product provenance | Existing wardrobe field source, URL and date persisted; explicit pasted specifications and visual suggestions distinguished | Bounded local cache for 12 structured product entries with original source date, 14-day validity and explicit clear action; field-level confidence remains open |
| Recommendation safety | Identified category feeds existing matching; inferred fields retain their source | Existing deterministic safety rules remain authoritative; additional verified-property matching rules remain open |
| Diagnostics | Sanitized provider history distinguishes authentication, billing, quota, incompatible request, malformed response and network failures; clarified model-discovery boundary | Stage-specific export and authenticated account diagnostics remain open |
| Model capabilities | Obvious audio, embedding and image-generation IDs filtered; OpenRouter free eligibility retained | Provider-specific documented capability metadata, verified recommendations, optional web retrieval and separate text tests remain open |

### Owner and external acceptance

Live image and model tests need the owner's chosen account, a nonprivate test image and explicit consent for any billable request. Use a synthetic garment photo first. Do not include credentials or photographs in diagnostics. No production publication is authorized by this branch.

## Local build verification

GitHub release unit tests: 100 passed, zero failures or skips. FOSS debug unit tests: 79 passed, zero failures or skips. GitHub release unsigned assembly, FOSS debug assembly and GitHub release lint succeeded. Documentation reference checker verified 1,195 local links and the creator story. An Android 15 emulator walkthrough passed for the garment editor. Authenticated service tests remain pending.

Combined photo and product description consent is bound to the selected route, model, photo and exact text. Changing any of these requires fresh consent. Description text is transient and excluded from request history. The deterministic parser continues rejecting technical specifications proposed solely by visual AI.

### Android 15 editor walkthrough

A read-only x86-64 Android 15 emulator (1080 × 2400, density 420) installed the FOSS debug candidate. The first run exposed a clipped Save button below the navigation bar. After bounding editor height to the available screen, the Save label was completely visible at y=2249–2302. The synthetic Columbia name produced the Middle category, half-zip subtype, partial closure, brand and model. Selecting all and applying the suggestions saved the garment successfully. This was a development emulator with synthetic data, not physical-device or production-signed acceptance.

The optional external product-name search hands the entered name to the user's Android search application after a direct tap. WearCast does not obtain search results automatically. The product cache stores only the structured source and retrieved fields. Selecting the cached entry does not initiate network access and retains its original retrieval date. A new network import independently checks site access rules.

A subsequent FOSS debug emulator walkthrough verified the ambiguous Tommy Hilfiger name. The review suggested Middle, sweatshirt, crew neck, described midweight and the explicitly entered brand, with no product style or material claim. The unchanged raw [development screenshot](screenshots/development/smartscan-2.0/text-autofill-review.png) uses synthetic input, Android 15 x86-64 at 1080 × 2400 and has SHA-256 2501713b143eb99b01696230368ed89af6bc24e55637b0fd9c0855e693c541ab. It records the offline review, without attempting live AI recognition.
## Follow-up implementation — in-app product research and multiple inputs

| Priority | Current implementation | Acceptance evidence still required |
| --- | --- | --- |
| Product-name research | Enter a name and configured public HTTPS SearXNG JSON search endpoint; the results are displayed in WearCast. Selecting a result directly retrieves its structured product data. | A live account-free/user-hosted search endpoint and representative manufacturer pages must be tested. |
| Manufacturer specifications | Unique JSON-LD record, explicit garment type, insulation and numeric fabric weights with units; conflicting product objects are rejected. | Sites that block automated retrieval, require JavaScript or omit structured data still require user-supplied specifications. |
| AI AutoFill | Text-only, image-only, combined description and image, and up to three views of the same garment. Shared schema and conservative parser exclude unsupported technical claims. | Actual provider/model and user account validation. |
| Optional AI web search | OpenAI Responses web-search tool using configured model and personal saved key, enabled paid mode and explicit per-query billing consent. Citation URLs are offered for independent manufacturer-page retrieval. | Live web-search account acceptance. Gemini grounding documentation reviewed; no Gemini search adapter yet. |
| Gemini/OpenAI recognition | Separate text and multi-image payload tests plus existing single-image tests; Gemini multipart handling and Responses structured output. | Live nonprivate sample, account access, model support and provider rate limits. |
| Evidence | Field-level source type, qualitative evidence labels and original product URL/date when applying a field; manually editing it removes product attribution. | Cross-device backup and physical accessibility walkthrough. |
| Recommendations | Matching sourced, explicitly equivalent warmth and subtype/construction may suggest an owned comfort layer while retaining the catalog recommendation. No safety certification or weather protection substitution. | Additional real-world comfort acceptance. |
| Model recommendations | Provider-specific capability guidance in the model selector, based on documented input/output requirements; no automatic model selection. | Model availability and account-level validation. |

### Research and privacy decisions

SearXNG is open-source and its [JSON search API](https://docs.searxng.org/dev/search_api.html) does not inherently require a paid key. A self-managed instance can supply this route; many public servers disable JSON, and WearCast does not choose a third-party endpoint on behalf of the user. An explicit search sends only the entered product name to the configured server. Manufacturer requests use public HTTPS, bounded responses, no credentials, no redirects, public-address DNS filtering and robots access checks. The source may be a retailer, so the user checks the exact variant and origin before accepting fields.

[OpenAI web search](https://platform.openai.com/docs/guides/tools-web-search) offers citation annotations and may cost money. [Gemini grounding](https://ai.google.dev/gemini-api/docs/google-search) also supports search, with different citation and billing contracts. Generated prose and hrefs in model output are never manufacturer facts; only structured source data retrieved separately may carry the published-product provenance. A citation is a candidate URL, not confirmation of a product or its specifications. No authenticated live requests or paid calls were made.

Model recommendations remain conditional on the current provider catalog: [Gemini model catalog](https://ai.google.dev/gemini-api/docs/models), [Gemini Hydrogen capabilities](https://ai.google.dev/gemini-api/docs/models/gemini-4-hydrogen), [OpenAI model catalog](https://platform.openai.com/docs/models), [Claude model catalog](https://platform.claude.com/docs/en/models/overview), [Groq vision](https://console.groq.com/docs/vision). OpenRouter metadata is used for live free-route eligibility; other model names are candidates rather than guarantees. Deprecation and entitlements can change, so no fixed model is silently selected.

Confidence is qualitative provenance, not a calibrated probability. A published claim may still be inaccurate or refer to the wrong variant. An AI interpretation remains unverified even after it is proposed for review. The offline core never needs a search account, internet connection, AI credentials or a paid request for name classification and manual entry.

For the two priority providers, documented examples to try when listed by the user's account are Gemini 4 Hydrogen (gemini-4-hydrogen) and GPT-6.1 Terra (gpt-6.1-terra). Both provider pages document image input and structured output, and the latter documents Responses web search. These are conditional candidates, not tested choices or automatic defaults. Earlier GPT-4.1 mini and GPT-5 mini pages report retirement/deprecation, so those identifiers should not be selected by default. Verify pricing and actual availability before running any request. [Gemini Hydrogen model](https://ai.google.dev/gemini-api/docs/models/gemini-4-hydrogen) · [OpenAI Terra model](https://platform.openai.com/docs/models/gpt-6.1-terra).

### Follow-up verification

The GitHub release suite passed 107 tests and the FOSS debug suite passed 81 tests, with zero failures, errors or skips. GitHub unsigned release assembly, FOSS debug assembly, GitHub debug assembly and GitHub release lint succeeded. Separate fixture tests inspect Gemini and OpenAI text-only request bodies and their two-image JPEG parts, reject unsupported technical claims, and restrict OpenAI web-search results to citation annotations. Product tests inspect candidate HTTPS URLs, encoded query parameters, conflicting structured product variants and numeric fabric weights with units. The recommendation test verifies that published comfort claims cannot satisfy waterproof requirements.

Android 15 x86-64 read-only emulator health was verified with Android Settings and UiAutomation before installing the GitHub debug build. The garment editor opened the in-app product research dialog and displayed the name, SearXNG endpoint, search and direct-product retrieval controls. An explicit public Columbia product URL was attempted; WearCast correctly showed its connection-failure state. Both Columbia and example.com failed name resolution in the same emulator, so this does not establish manufacturer incompatibility or successful live retrieval. Authenticated search and recognition tests were not attempted. The optional AI dialog opened without submitting a request.
The same emulator showed the three-photo picker, optional text description, model guidance and review action. No credential was entered and no AI request was submitted.

## Independent research and diagnostics checkpoint

Research provider selection is stored separately from the garment recognition provider. Offline text is the default, direct URL and SearXNG are available in the free core, and the GitHub edition offers independently configured OpenAI and Gemini research models using the encrypted provider credential vault. Automatic fallback requires an ordered list of explicitly selected, configured routes and one confirmation identifying every destination and possible charge. It stops on the first usable result, attempts each route at most once, and shows sanitized outcomes. It never silently adds a paid or external route.

Gemini uses the documented Interactions Google Search tool with stateless request settings and an explicit API revision. Google requires displaying the grounded response alongside its associated search suggestions, and restricts using the grounded links for automated crawling or database collection. WearCast displays Gemini research in an isolated transient viewer with user-clicked external links, and does not forward those links or grounded prose into manufacturer import or the wardrobe database. OpenAI and SearXNG display candidate product links for explicit independent source retrieval. See [Gemini grounding terms](https://ai.google.dev/gemini-api/terms#grounding-with-google-search), [Google Search grounding documentation](https://ai.google.dev/gemini-api/docs/google-search), and [OpenAI web search](https://platform.openai.com/docs/guides/tools-web-search).

The recognition diagnostics dialog supports text, single-photo, and multiple-photo requests with the same route-specific consent and existing credential storage. Temporary diagnostic provider/model selections do not alter saved recognition defaults. Structured response review is transient. Product research has separate authentication/model-list checks and sanitized per-route outcomes. Authenticated cloud acceptance requires the owner's configured physical device and approval of possible costs.

### Live public manufacturer evidence

The Windows host resolved both Columbia and example.com and fetched Columbia robots.txt successfully. A bounded 1,000,000-byte page request stopped at the old size limit. A four-megabyte request retrieved the complete public page (HTTP 200, 1,548,267 bytes), SHA-256 7d5d034b44e8463a2fa800111d200cf3b6896a6eeaea1b141d4eef5832b0507f. The raw capture is local and excluded from Git. The page uses a canonical ProductGroup with style 1411621 and 114 size/color variants, plus explicitly labelled materials and specification tables. This exposed two importer gaps. The implementation now accepts a canonical, unambiguous color/size style group, reads explicitly labelled shared fields, rejects conflicting values and avoids child variant identifiers. It also expands the bounded page limit to four MB.

The application's first independent host network test correctly refused initial retrieval according to its existing robots parser, which incorrectly treated a wildcard rule beginning slash-star as a universal slash prefix. Corrected wildcard and end-anchor matching and matching-agent/most-specific rule handling according to [RFC 9309](https://www.rfc-editor.org/rfc/rfc9309). The subsequent test exercised the actual application HTTPS importer on the Windows JVM and passed. It retrieved style 1411621, the stated material and 280 gsm, and identified Middle, without selecting a SKU. The separately captured full HTML was also parsed successfully by both GitHub and FOSS tests. Source: [Columbia manufacturer style](https://www.columbia.com/p/mens-hart-mountain-ii-half-zip-1411621.html).

Tommy Hilfiger has several similar crewneck listings, including [Essential Crewneck style XM06106](https://usa.tommy.com/en/essential-crewneck-sweatshirt/XM06106.html). The named generic sweatshirt does not establish a unique style. Tommy's robots.txt returned HTTP 403 from the host; the app must fail closed and not attempt product retrieval. Offline text suggests Middle, crew neck and described midweight while leaving exact material and manufacturer identifiers unset.

The reconfigured Android 15 emulator still failed DNS for Columbia and example.com despite using the host DNS address. Its Settings and UiAutomation health check passed and the GitHub debug build installed. The successful independent host importer establishes live manufacturer HTTP and parsing evidence; physical Android network retrieval remains a separate gate.

### Physical acceptance

See [private physical acceptance and cost-limited test procedure](SMARTSCAN_2_PHYSICAL_ACCEPTANCE.md). Production signing, in-place owner-device acceptance and authenticated provider requests require owner action and separate explicit authorization. No credential or paid API was used in independent tests.

### Editor acceptance and release candidate boundary

The Android 15 debug walkthrough verified the independent research selector, offline Tommy Hilfiger suggestions, explicit middle-layer selection and the garment review. The review initially left an existing placeholder name unchanged; name acceptance is now an explicit option, selected by default only for an empty or placeholder name. Existing names are retained unless selected by the reviewer. The product cache also retains bounded nontechnical descriptive properties and their original provenance.

The actual parsed Columbia HTTP capture was serialized through the app's product cache and replayed on the read-only Android 15 debug emulator. The editor showed the proposed published style title, Middle category, and material with source attribution. Selecting and applying the suggestions populated the name, category and material fields; the unsaved garment was discarded. This is a cache-to-editor acceptance walkthrough, separate from the successful host live HTTP importer. The previous Tommy walkthrough identified an ambiguous sweatshirt without inventing properties and no garment was saved.

Local suite evidence before final candidate freeze: GitHub 114 passed and FOSS 85 passed, zero failed. Each routine suite intentionally skipped the separate network test to avoid repeat manufacturer calls. The opt-in host live Columbia test passed independently after correcting wildcard matching. The latest editor and cache changes were also exercised by the two routine suites; the separate host network request is not repeated automatically. The unsigned candidate's exact revision, package and SHA-256 will be recorded in its local private artifact directory.

## Production-signed ARM64 acceptance checkpoint (2026-12-17)

The owner explicitly approved the private signed candidate and eight maximum inference/search requests, plus one model-list check per provider. Source revision `62e526a18fd8d636ef274a95ec65a1878d408c79`, version 1.6.2 (14), package `com.wearcast.app`, min SDK 29, target SDK 35. APK SHA-256 `666e2b930f08c14da2cd440105e3e6137cb94acbe2c19e0414ceb6ff95e47db2`. APK Signature Scheme v2, one signer, certificate SHA-256 `478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb`; 16 KiB ZIP alignment verified. The Galaxy S25 Ultra SM-S938U1 (Android API 37) accepted the in-place install without uninstall or clearing data. First-install timestamp was unchanged. Personal data preservation still requires owner confirmation. Both existing provider credentials worked for model discovery through WearCast's vault without extraction.

| Physical acceptance case | Model | Result |
| --- | --- | --- |
| OpenAI authentication/model discovery | Account model list | Passed; 30 discovered models displayed. |
| Gemini authentication/model discovery | Account model list | Passed; 30 discovered models displayed. |
| OpenAI text recognition | `gpt-4o` | Passed; real structured response parsed. Tommy Hilfiger sweatshirt, Middle category, brand, long sleeve, crewneck and described midweight. No wardrobe entry saved. |
| Gemini text recognition | `gemini-2.5-flash` | Failed: request or model rejected in sanitized recognition history. Actual provider reason is not established. No retry. |
| OpenAI web research | `gpt-4o` | Passed; live Columbia manufacturer citation and other candidate links shown. |
| Manufacturer source retrieval | Columbia style 1411621 | Passed on physical ARM64 device via explicit official citation selection. Actual review showed Middle, brand, style, regular fit, long sleeve, medium warmth, 280 gsm and 60% cotton / 40% polyester sueded fleece. |
| Garment editor population | Published Columbia source | Passed for name, manually confirmed Middle category, material and 280 gsm. Published source URL/date visible for material and weight. Test garment discarded without saving. |
| Gemini Google Search grounding | `gemini-3-flash-preview` | Failed with rate or quota limit in the actual research UI. No grounding output, no retry. |
| Single-photo and multiple-photo recognition | Both providers | Pending owner selection of the two dedicated public garment-only test photographs. The Android photo picker did not expose the test album through accessibility automation. No personal images selected. |

Four of the eight approved inference/search attempts were submitted (two recognition, two search). Both separate model-list checks are exhausted. Four image requests remain available under the approved budget, contingent on deliberate selection of the nonprivate fixtures. The two visual fixtures are publicly listed product-only front and back photos for a Columbia half-zip from [Merchology](https://www.merchology.com/products/212475-columbia-black-half-zip). The physical public manufacturer cache may now contain the test style. Temporary research model values were cleared and offline text restored. The test garment was discarded. No API keys, provider response bodies or photos were copied into Git or this report. No public release is authorized or published.

### Follow-up diagnostic investigation (2026-12-17)

The physical text-recognition history classified Gemini's earlier rejection under HTTP 400, 404, 415 or 422. The frozen candidate stored the category but discarded the exact HTTP code, so it is impossible to identify the previous status or provider error details from this record alone. Google's [Gemini 2.5 Flash model page](https://ai.google.dev/gemini-api/docs/models/gemini-2.5-flash) and [deprecation schedule](https://ai.google.dev/gemini-api/docs/deprecations) confirm the model used was deprecated effective December 1, 2026 and API traffic is supposed to route to Gemini 3.5 Flash-Lite. Model listing does not establish inference entitlement. A deprecated route, account/model eligibility, or request format rejection remains possible. The existing GenerateContent URL, API key header and JSON schema were reviewed against the [API reference](https://ai.google.dev/api/generate-content) and [structured output documentation](https://ai.google.dev/gemini-api/docs/structured-output); no definite request-format defect was established.

The Gemini Interactions Google Search attempt definitely returned HTTP 429 because that is the only status mapped to this failure category. The [API error reference](https://aistudio.google.com/docs/api-errors) and [rate limits](https://ai.google.dev/gemini-api/docs/rate-limits) distinguish project/model and tool-specific limits, including input tokens, daily request counts, preview restrictions and billing-based limits. The exact exhausted metric is unknown. The owner can review AI Studio project [rate limits](https://aistudio.google.com/rate-limit) and usage/billing for the request time. No additional diagnostic API calls or retries are needed to establish these boundaries.

A development-only diagnostic correction preserves the numeric HTTP status alongside the existing bounded anonymous recognition history, distinguishes HTTP 404 from malformed request cases, and displays HTTP status on product-research failures. Existing history remains readable without inventing missing codes. Provider error bodies, credentials, prompts and photos are still excluded. GitHub release unit tests: 113 passed, 2 intentionally skipped, zero failures/errors. GitHub release lint succeeded and 1,201 documentation links were verified. The private physical candidate remains unchanged while its authorized tests continue.

OpenAI single-photo and two-photo recognition both passed using `gpt-4o` through the owner-selected public fixture images. The single photo returned Middle, Columbia, half-zip pullover, long sleeve, stand collar, half-zip and black. The multi-photo request returned one Middle sweatshirt, Columbia, long sleeve, high collar, zip and black. Neither result saved a garment. Six of eight approved inference/search requests have now been used, with two Gemini photo cases remaining.

Gemini single-photo recognition passed on the same signed phone build with `gemini-3.5-flash-lite`, the documented replacement for the deprecated 2.5 Flash route. It produced a structured Middle pullover, Columbia, solid black, long sleeve, mock neck, half-zip and knit construction. The candidate parsed the result successfully without saving a garment. This establishes a working Gemini image/structured response contract and a usable model for this account, but does not retrospectively identify the earlier text rejection or validate Google Search grounding. The model selector's development guidance now identifies this working current model and warns that discovery can include deprecated IDs. The source candidate assembled successfully, with the GitHub release unit suite and lint passing after the diagnostic and guidance changes. Seven of eight authorized inference/search requests used; the final Gemini two-photo test requires both designated photos.

### Final authorized physical inference results

The eighth and final inference/search attempt passed on the production-signed Galaxy S25 Ultra candidate. Gemini `gemini-3.5-flash-lite` accepted both public garment views in a single request, returning one structured Middle pullover with Columbia brand, solid black, long sleeve, mock neck and half-zip. This completes the real single- and multiple-photo acceptance cases for both providers. The final request ledger is eight inference/search attempts (four per provider), two model-list checks, zero retries. Six inference/search attempts returned usable results; the earlier Gemini text and grounding attempts remain failed.

All recognition testing used the temporary diagnostic route and model controls, leaving the original enabled state, saved provider, saved model and credentials unchanged. The newly introduced research route was restored to Offline text and temporary research model entries cleared. The actual attempt counts and history remain intact. Both test images and their empty dedicated folder were removed from the phone after closing the transient result. No test garments were saved or personal photos sent. The owner has not yet explicitly confirmed all personal data preservation after the upgrade, and this remains an owner acceptance item. A later private acceptance request (with separate approval) could test Gemini text and Google Search using a current supported model and verified account quota; the exact earlier text HTTP status is irrecoverable from the frozen app history. No unauthorized retry or publication was performed.

## v1.6.3 final release candidate (versionCode 15)

The owner approved two additional potentially billable Gemini requests and subsequently authorized private production signing, the official stable GitHub release after mandatory checks and no further billable requests. Both additional requests were made in the previously signed physical build using `gemini-3.5-flash-lite`. Text recognition passed: Columbia Hart Mountain II Half-Zip, Middle, pullover, brand, mock neck, half-zip and knit. Google Search grounding again returned HTTP 429. Google documents [search tool billing eligibility](https://aistudio.google.com/docs/models/gemini-3.5-flash-lite) as requiring an eligible paid API tier even when the model supports ordinary free recognition. The exact exhausted project metric remains unknown. This optional provider limitation is explicitly nonblocking for publication. Ten total inference/search requests and two earlier discovery checks are exhausted. No retries, no private photos or keys. The temporary research model was cleared, Offline text restored, unsaved editor discarded and WearCast returned to Home.

The candidate adds privacy-safe classification of structured provider error codes and quota identifiers: authentication, billing, model availability, invalid request, explicit quota exhaustion, explicit throttling, and ambiguous 429 when no distinguishing signal is supplied. The body is bounded to 16 KiB and used transiently for classification; only sanitized categories and HTTP statuses reach history or UI. Legacy error categories remain readable. No raw messages, secrets or provider response bodies are persisted. Gemini's current model guidance includes the verified 3.5 Flash-Lite and paid-tier search requirement.

Local final-source checks: GitHub release 114 passed, 2 opt-in skipped, zero errors or failures; FOSS debug 84 passed, 2 opt-in skipped, zero errors or failures. GitHub release lint and unsigned assembly, GitHub debug with instrumentation APK, and FOSS debug assembly passed. The unsigned candidate checks confirm package com.wearcast.app, v1.6.3 (15), min 29, target 35, all four ABI directories, ZIP 16 KiB alignment and checked ARM64/x86-64 native segment alignment. Local Windows emulator hardware launch failed before boot because WHPX partition setup was denied, and the software alternative reported unsupported CPU emulation. The independent hosted runtime matrix and signed Android 16 16 KiB nine-baseline upgrade matrix are the next candidate acceptance evidence. The owner authorized use of the existing permanent GitHub signing secrets. No new gallery capture is required; all 34 paths and 45 KWGT formulas validated with the existing showcase build.

The owner confirmed that the existing saved cities, wardrobe, settings and profiles are intact after the earlier in-place physical upgrade. This is owner confirmation without accessing personal records.

### Mandatory release acceptance evidence

Frozen application revision `b0550c1b0a4844e4a23a90c7b4470d612246ea65`. The [private hosted production acceptance](https://github.com/roshanravan/WearCast/actions/runs/50211942713) passed, with the permanent v2 production certificate SHA-256 `478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb`, one signer, verified native/ZIP 16 KiB alignment and [accepted APK digest](V1.6.3_ACCEPTED_APK_SHA256.txt). Android 16 16 KiB Settings/UiAutomation was healthy, fresh install passed and all nine official baselines from v1.0.0 through v1.6.2 passed signed in-place upgrades, preserving first install time, synthetic cities and Celsius preference. The four newest baselines preserved synthetic wardrobe and outfits. The [independent runtime matrix](https://github.com/roshanravan/WearCast/actions/runs/50211942624) passed Android 29, Android 35 Google Play 16 KiB and Android 36 Google APIs 16 KiB (32 instrumentation tests per profile plus targeted checks). The legacy Android 35 Google APIs 16 KiB image crashed in Android system_server (SIGSEGV in a system binder thread; UiAutomation disconnect received DeadSystemException). That failed image remains recorded; no WearCast native crash was established and both independently required 16 KiB profiles succeeded. The [normal hosted build, lint and unit check](https://github.com/roshanravan/WearCast/actions/runs/50211942567) passed. No further API request or screenshot capture is required for release.

## Public release verification

GitHub published [v1.6.3](https://github.com/roshanravan/WearCast/releases/tag/v1.6.3) on December 17, 2026 (America/New_York). The [production tag workflow](https://github.com/roshanravan/WearCast/actions/runs/50213153643) successfully published the signed APK and `SHA256SUMS.txt`. A fresh public download verified the same accepted SHA-256, permanent v2 certificate, one signer, com.wearcast.app versionCode 15/versionName 1.6.3, min 29/target 35 and 16 KiB ZIP and native alignment. The public GitHub API confirms latest stable, non-draft, non-prerelease and both assets. The [Pages deployment](https://github.com/roshanravan/WearCast/actions/runs/50213124724) passed. Public repository, notes, guide and both website addresses returned HTTP 200. All 34 existing gallery previews returned HTTP 200, the site retained its 45 formulas, and the accepted digest is present in the deployed showcase registry. No screenshot binary changed.

The first post-publication Android 15 discovery automation timed out waiting for the updater's status label after clicking Check for updates. Its public APK verification step passed. The updater result and Obtainium acceptance are not established by that failed UI run. The connected owner phone was no longer attached. A follow-up independent Android 10 workflow now scrolls the dialog and records sanitized visible statuses, and attempts Obtainium even if WearCast discovery cannot be confirmed.

The [Android 10 follow-up](https://github.com/roshanravan/WearCast/actions/runs/50214407832) confirmed the official v1.6.2 in-app updater discovered the stable public v1.6.3 release. Obtainium's initial Add App control was unavailable on that emulator, so that part was not validated. A separate Android 15 Obtainium check uses its [documented source-add deep link](https://wiki.obtainium.imranr.dev/deep_links/) and records the visible result. The APK, signing and release remain verified.
