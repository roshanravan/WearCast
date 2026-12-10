# WearCast Kustom Data Bridge

Proposed contract v1. Read existing committed cache snapshots only. No added weather, provider, AI, or location requests.

```mermaid
flowchart LR
  A[Weather and recommendation cache] --> B[Consent and slot projection]
  B --> C[Deduplicate and coalesce]
  C --> D[Package-targeted Android broadcast]
  D --> E[Kustom formulas]
```

Use namespace `wearcast`, schema version `1`, bounded string values, stable field names and equal-length string arrays. Read a whole snapshot before projecting. Publish after meaningful cache/assignment changes and via manual refresh, coalescing changes and skipping unchanged output. Sequence and generation timestamps are diagnostics, not atomic delivery guarantees. UTC timestamps and explicit units are required, and absence uses an empty string with `_available=0` for optional fields. Clients should show stale or unavailable states without inferring zero. Keep indexed forecast days local to the slot's forecast zone and include local ISO dates. Cap payload and labels, normalize separators, and strip formula delimiters/control characters because Kustom can evaluate formulas embedded in broadcast values.

Assign stable `slot1`, `slot2` handles to saved cities. Presets select a slot independently via a local global variable. Reassign a deleted city explicitly rather than shifting slots. Withhold coordinates and stable location identifiers. Start with selected KWGT targets only after verifying actual package IDs for each distribution. Use exact package visibility queries if installed-app checks are needed. Verify signing lineage per distribution if shipping an identity check.

Sharing starts disabled. Separate toggles govern weather, activity, and personalized wardrobe labels, with a separate lock-screen gate. Publish only opted-in curated outputs and short labels. Exclude photos, credentials, tokens, raw history and unnecessary comfort data. Clear previously published slots and personal fields on revocation or reassignment where delivery is possible. Kustom or the launcher may retain prior values, screenshots, or exported presets. A public broadcast namespace is not authenticated. Keep safety-critical actions and alerts in WearCast.

Field definitions and formula examples are in [the proposed variable reference](KUSTOM_VARIABLE_REFERENCE.csv) and [the setup guide](KWGT_IMPLEMENTATION_GUIDE.md).
