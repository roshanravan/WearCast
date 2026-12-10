# Wardrobe future roadmap

Research date: **December 10, 2026**. Versions are proposed sequencing rather than commitments.

| Stage | Proposed scope | Dependency or gate |
| --- | --- | --- |
| **v1.5.0** | Optional single-profile local wardrobe, Quick Add, manual categories, item editing, favorites, availability/laundry, matching and explicit gaps. User-initiated export/restore. Optional managed photos after storage validation. | Approval of schema, migration and matcher. Baseline weather and widget parity. |
| **v1.6.0** | Saved outfits, activity equipment collections, multiple family wardrobes, seasons and wardrobe statistics. Simple deterministic packing suggestions and user-visible comfort feedback. | Prove profile isolation and controlled sharing. Packing must handle uncertainty, laundry and availability across trip days. Restrict statistics to local aggregate data. |
| **v1.6.x pilot** | Offline label OCR and barcode parsing where source distribution permits. Optional category recognition with abstention and a batch review queue. | Mobile performance, field correction time, verified asset licenses and no dependency on cloud availability. Barcode lookup is separate and opt-in. |
| **Later** | Lightweight local comfort learning, color coordination, batch classification, optional user-configured AI and encrypted synchronization. | Benchmark usefulness first. Sync needs an explicit cost, threat, cross-device key and conflict design. No provider-funded or mandatory cloud infrastructure is assumed. |

Saved outfits should reference item IDs and surface missing items after deletion. Multiple profiles should be local labels and opt-in rather than account identities. Color coordination should be an aesthetic preference independent of protective gear decisions. Statistics may count categories or recurring gaps without uploading usage. Encrypted synchronization can be evaluated through user-controlled files or a service the user explicitly configures; it should never be required to back up or use the wardrobe.
