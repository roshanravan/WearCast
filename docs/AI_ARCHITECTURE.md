# AI Intelligence Center architecture

This is a design proposal. The [provider matrix](AI_PROVIDER_MATRIX.md) explains what the APIs document. The [released feature matrix](V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) defines current application behavior.

```mermaid
flowchart LR
    UI["Settings and task toggles"] --> P["Task, consent and spend policy"]
    D["Deterministic engine and official warnings"] --> S["Final recommendation and protection checks"]
    L["Local data projection"] --> P
    P --> A["Typed provider adapter"]
    K["Keystore-backed credential vault"] --> A
    A --> V["Schema, provenance and bounds validation"]
    V --> R["Review suggestions"]
    R --> S
```

## Settings and request lifecycle

| Surface | Design |
| --- | --- |
| Global and per-task settings | AI starts off. Enable specific tasks, select a provider and model per task, and allow a manual model ID or approved endpoint. Disable globally and cancel pending AI work. |
| Provider configuration | Multiple independent accounts, masked credentials, named configurations, and explicitly scoped endpoints. Discover models where supported, then run a minimal synthetic, consented connection test. Store capabilities by provider, endpoint, model and date. |
| Capability selection | Negotiate input modalities, schema, response size, data geography, transient errors and metering. A capability remains unknown until verified. Use fixtures for tests, never actual wardrobe or family data. |
| Billing and fallback | Offer free-only, paid-allowed or local-only. Default to routes with no charge only where free eligibility can be enforced. Require explicit per-fallback authorization if the alternate route may charge or changes data handling. Local-only rejects cloud-backed routes. |
| Usage and errors | Display provider, model, timestamp, request count, cost estimate when supported and whether the provider reported actual usage. Keep payloads out of history. Local caps apply to this installation, while provider-wide budgets require provider controls. Bound retries, honor quota/backoff, and never retry a potentially billable ambiguous request automatically. |
| Reset | Delete credentials and local history independently. Revoke provider credentials at the provider. Show setup, privacy and limitations in provider-specific tutorials after validation. |

Required billing notice:

> WearCast is free. Optional third-party AI services may charge for API usage according to their own pricing policies. Any applicable charges are the responsibility of the user.

## Boundaries and acceptance

- Keep the existing rule-based engine, offline OCR, manual wardrobe and local packing independent. Pass the minimum approved task payload. A future Ask WearCast request receives typed snapshots with location/time ranges and source/freshness, and known wardrobe record IDs. Treat missing values as unknown, and treat user-provided product text and model output as untrusted.
- Keep model output advisory. Validate against a schema and known IDs, label uncertain fields and retain human review. A deterministic gate retains official severe warnings, necessary protection and confirmed values. No model claims about waterproofing, insulation or certifications become facts without evidence.
- Store user-provided secrets with Keystore-backed encryption. Use short-lived federated credentials or an owner-controlled gateway where a provider forbids client-side keys. Pin credential use to the configured endpoint identity, and deny ambient credentials, unsafe redirects and insecure network routes. Local servers need explicit trust and must prove the model runs locally. Do not enable cleartext globally.
- Benchmark offline models for incremental app size, model-license compatibility, RAM, native 16 KiB alignment, battery and latency. Exercise network failure, region restrictions, no-key mode, hardware without AICore, unsupported schemas and limits.
- Keep edition differences explicit. Hosted integration in a FOSS release requires separate dependency, licensing, privacy and store review. Any closed runtime or weight license requires review before redistribution. See [privacy rules](PRIVACY_AND_AI.md).

## Sequencing

Use one typed adapter contract with vendor-specific normalization, narrow task capabilities and fixture-driven contract tests. Compare hosted direct APIs, routers and local adapters on both safety and cost. Prefer adding adapters incrementally, since billing, data processing and image support differ even when protocols look alike. Defer conversational and styling tasks until source grounding and output review pass. [Roadmap](../ROADMAP.md)

| Option | Strength | Cost or risk |
| --- | --- | --- |
| Direct vendor adapters | Expose native features, errors and explicit route identity. | Maintenance grows with each vendor. Some providers require authentication unsuitable for an app-held permanent key. |
| OpenAI-compatible transport | Reuse common request handling for self-hosted and compatible routes. | Capability parity is unreliable. Keep the adapter contract typed and probe features before use. |
| Multi-provider routers | Offer broader model discovery and fewer separate accounts. | Route cost and upstream data handling vary. Require explicit routing constraints, and block unsupported privacy guarantees. |
| Local server or on-device models | Can keep data local and avoid metered inference. | LAN exposure, memory, battery, model-license and unsupported hardware require separate acceptance. |

Keep usage estimates specific to the chosen task, model, route and currency. When input/output units and rates are known, sum those charges and disclose any request, image, tool or regional fees. If the service provides billed usage, distinguish it from the estimate. A per-device cap limits requests issued on that device and cannot cap usage by other clients on the same account.

## SmartScan 2.0 development

See the [provider audit and implementation tracker](SMARTSCAN_2_DEVELOPMENT.md) for the shared visual inference schema, conservative parsing and updated image payload handling. Discovery is distinct from authenticated vision testing.

### SmartScan research route (development)

The [SmartScan acceptance tracker](SMARTSCAN_2_DEVELOPMENT.md) covers separate text-only and multi-image contracts, optional OpenAI web search, SearXNG public-product research and field attribution. The search adapter uses a separate explicit authorization and only returns source links for independent retrieval. Do not interpret model discovery or synthetic payload tests as live provider acceptance.

The independent research selector and Gemini grounded viewer are documented in the [SmartScan follow-up tracker](SMARTSCAN_2_DEVELOPMENT.md#independent-research-and-diagnostics-checkpoint). Ordered fallback uses only the explicitly selected and configured routes permitted by the current consent. The provider result view for Google grounding is isolated from structured product import and wardrobe persistence, in accordance with the documented grounding usage restrictions.
