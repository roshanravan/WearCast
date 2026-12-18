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
