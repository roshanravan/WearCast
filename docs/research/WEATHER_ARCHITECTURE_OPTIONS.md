# Weather architecture options

Research date: December 10, 2026. Ratings are qualitative engineering estimates. No provider benchmark or load test has been conducted. [Provider comparison](WEATHER_PROVIDER_COMPARISON.md)


| Option | Architecture and compatibility | Reliability and accuracy evidence | Cost, privacy and operational implications |
| --- | --- | --- | --- |
| **A. Open-Meteo enhancement** | Keep Best Match as default. Add capability metadata and optionally a documented regional model or member range through the same adapter. Same caches and UI contracts can migrate incrementally. | Adds explanatory uncertainty when reliable. Cannot mitigate a shared API outage. Compare held-out region/season/lead strata and evaluate ensemble calibration before claiming improvement. | Low to medium development and maintenance. One primary request, optional on-demand extra requests. Same data recipient and licence family. Watch weighted quota costs and payload. |
| **B. Selectable providers** | Store a global or per-place preference and display capabilities before switching. Keep independent snapshots and retain a remembered fallback only with explicit consent. | Can diversify coverage or outages when the second platform is independent. Users can encounter inferior local coverage. Compare against the same observation and timestamp cohorts. | Medium to high. Normally one forecast request per refresh. Additional service terms, keys, vendor outages and attributions. Selected providers receive coordinates and network metadata. |
| **C. Automatic regional selection** | Route by geographic eligibility, product completeness, freshness and key presence. Use transparent reasons and a stable fallback order. | Can reduce coverage failures. Region alone does not prove regional skill. Benchmark independent observations and monitor fallback availability, age and model influence. | High. Normal cost one call, fallback can add calls. Requires coverage updates, rate-limit state and clear disclosures about all possible recipients. |
| **D. Multi-source comparison** | On request, fetch a second eligible forecast. Align intervals, units, elevations and issue times and display comparisons by source. | Makes disagreement visible but uses shared models in some cases. Validate disagreement against observed errors and avoid reporting an uncalibrated range as probability. | Medium to high. Comparison can double calls, payload and recipients. Keep out of routine widget refresh. Respect the most restrictive cache and display terms per source. |
| **E. Hybrid** | Primary and fallback forecast adapters, official alert feeds and separate AQ. Optional explicit model comparison. Central repository feeds all current app surfaces. | Best potential service continuity and broader product coverage. Forecast accuracy still needs independent evidence and alert coverage requires issuer-specific validation. | Highest maintenance and licensing burden. Separate budgets and expiry schedules for alerts, AQ and forecast. Data-recipient disclosure and purposeful opt-in are required. Backend features and costs require separate approval. |

## Fallback is an independent decision

A network or quota failure first returns the last eligible snapshot with its source and age. A fresh response with partial fields remains identifiable as partial. A secondary forecast may be fetched only when the user has approved that route, the primary is unusable and the regional product covers the requested interval. Retry-After applies independently by provider. A fallback result must pass the same field and timestamp checks as the primary. When no usable result exists, show unavailable and suspend favorable planner judgments.

```mermaid
flowchart LR
    A[Refresh requested] --> B[Check primary cache and expiry]
    B --> C[Eligible fresh snapshot]
    B --> D[Fetch selected source]
    D --> C
    D --> E[Retry policy and last known data]
    E --> F[Explicitly enabled regional fallback]
    E --> G[Stale or unavailable display]
    F --> C
    F --> G
```

## Why begin with A

A keeps a single normal-path forecast call and retains the existing recipient and default forecast. It provides an incremental way to validate timestamps, missing fields, caches and planner behavior. B can then address a demonstrated regional need. C increases maintenance and privacy obligations before its routing policy has evidence. D can explain differences but multiplies requests and may compare related models. E offers the broadest long-term coverage but adds the greatest operational and licensing load. [Proposed sequence and gates](V1.4_IMPLEMENTATION_PROPOSAL.md)
