# Hybrid wardrobe architecture

Research date: **December 10, 2026**. Proposed architecture for the combined wardrobe and SmartScan brief. The core wardrobe works without accounts, keys, AI, network access or a WearCast-hosted service.

## One draft across entry routes

Every entry method produces candidate fields for a local draft. Continue Quick Add from a photo, attach a label crop, accept a template, edit two fields, and save once. The photo, label, receipt, URL and provider outputs are evidence sources, not competing item databases. A batch contains individually reviewable drafts. Review can accept selected items only.

```mermaid
flowchart LR
    C[Catalog and manual] --> I[Local draft inbox]
    P[Photo, OCR and barcode] --> I
    V[Voice, text and imports] --> I
    A[Optional local or external AI] --> I
    I --> S[Validate and reconcile field evidence]
    S --> M[Catalog match and possible duplicates]
    M --> U[Review and confirm once]
    U --> W[Local wardrobe database]
    W --> R[Deterministic outfit matcher]
```

## Interfaces and schemas

- **Input adapters** return isolated evidence records, with origin, consent ID when applicable, timestamp, attachment reference and raw span or crop coordinates. Receipt lines and URLs are never instructions to the app.
- **Provider plugins** declare support for category hints, multiple regions, OCR, images, local-only processing and native JSON schema. Use a contract such as `capabilities(config)`, `classify(request, budget, consent)` and `cancel(job)`. Provider discovery reconciles live authenticated account/model metadata with a pinned allowlist and a known schema version. Missing capabilities are unknown or disabled. A returned string saying “free” cannot authorize a route.
- **Draft schema** has a version, draft ID, profile, candidate items with region IDs, identity and property candidates, evidence references and warnings. Use finite confidence only for display or calibration, never as proof. Stable garment categories and catalog IDs come from local mapping. Keep free text separate from enums and units.
- **Validation** checks supported version, item counts, field types, length, units, allowed value ranges, normalized bounding boxes and evidence links. Reject unexpected properties and untrusted markup. Ignore provider-returned URLs and instructions. Parse in a bounded sandbox with no tools or follow-up requests. An adapter can return “unknown” and candidate alternatives. Standardize failure reason, retry status and offline availability.
- **Reconciliation** maintains concurrent candidates, including conflicts and confirmation state. It neither promotes an AI guess to fact nor silently overwrites a previously confirmed field. A user's manual statement remains labeled user-supplied. “User-confirmed” distinguishes user intent from objective technical proof. [Storage schema](WARDROBE_DATABASE_ARCHITECTURE.md)

| Provenance | What it can support | What it cannot establish by itself |
| --- | --- | --- |
| Visual observation or region | Color, pattern, category candidates, number and position of objects | Materials, insulation value, waterproofing, certification or fit |
| Label OCR and crop | Visible brand, size system, fiber percentages or printed specification candidates | Correct parse or attribution to the whole garment rather than a lining |
| Manufacturer evidence | Explicit specification for the verified variant and version, with page/date | A similarly named size, model or year without an identity match |
| Catalog default | Generic qualitative use and likely layer | Actual technical performance of the owned item |
| AI inference | Suggested category, color, relative style or useful search terms | Verified property, protective rating or automatic overwrite |
| User confirmation | Accepted value, origin and intention | Certification beyond the evidence the user confirmed |
| Unknown | Triggers manual entry, generic guidance or omission | A negative or zero reading |

### Conflicts, duplicates and jobs

For an exact product variant, show manufacturer and label discrepancies side by side and retain both origins. A label composition claim is scoped to the printed panel. Rank verified same-variant evidence ahead of defaults and guesses. A reviewed field is stable until edited. Example draft item `d-7/r-1` may have catalog candidate `waterproof-shell`, visual color navy, confirmed label fiber polyester, and an **unknown** waterproof rating. If the matching manufacturer page confirms this exact variant and cites a rating, show an explicit confirm choice.

Check exact stable IDs and hashes for imports, normalized barcode plus variant for product identity, and perceptual image hashes or title/category similarity only as potential duplicates. Two identical socks or jackets can be distinct owned items. Ask to keep both, merge evidence, or discard. Never merge profiles or availability implicitly.

Batch jobs use bounded one-at-a-time inference initially, maximum image count and byte limits, resumable local checkpoints, deliberate pause and cancellation, and per-item commits. Crop relevant regions, downsample and re-encode selected photographs without metadata before any approved analysis. Originals can stay local, and temporary crops are deleted by policy. No automatic uploads, fetches, paid fallbacks or device background scans.

Optional remote keys are Keystore-encrypted, excluded from backup and bound to endpoint, mode and permitted routes. Hosted providers get only the chosen cropped image and minimal task text. Do not transmit exact locations, family profile details or unrelated wardrobe assets. [Entry methods](SMARTSCAN_ENTRY_METHODS.md) · [Credential storage](https://developer.android.com/privacy-and-security/keystore)
