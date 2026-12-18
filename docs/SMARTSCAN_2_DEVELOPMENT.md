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
