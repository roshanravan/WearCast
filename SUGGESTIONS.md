# Suggestions for owner approval

| Proposal | Rationale | Cost and tradeoffs |
| --- | --- | --- |
| Private wardrobe database | Match generic outfit needs to owned items via stable master catalog IDs. | Medium. Add Room only when the first wardrobe workflow is approved. Keep nullable catalog links, private photos, availability and separate user preference data. |
| Camera and label input | Reduce manual wardrobe entry while keeping item properties reviewable. | Medium to high. Use Android Photo Picker and an on-device classifier or label OCR first. Track each property as unknown, estimated or user-verified. Exact material, waterproofing and insulation require label or user evidence. |
| Optional AI providers | Offer richer photo suggestions for users who opt in. | High. Add an adapter per approved provider and explicit consent before each upload. Use Android Keystore-backed credential storage, redact metadata and retain local functionality. Provider terms and costs require review. |
| Export and deletion | Give wardrobe users control over their records and photos. | Medium. Design a versioned export manifest, opt-in backup and cascading deletion. Imported IDs need conflict resolution and old-version handling. |
| Packing, families and comfort feedback | Reuse owned items and personal preferences across trip dates, profiles and activity plans. | Medium. Requires wardrobe availability, profile isolation and practical UX validation. |
| Wear OS, KWGT/KLWP and alternate stores | Bring fast outfit summaries to additional surfaces and expand distribution. | Medium to high. Evaluate launcher integrations, Play versus F-Droid reproducibility, signing continuity and background refresh behavior separately. |

The current interface boundary is ClothingCatalog → RecommendationEngine → Outfit. A future wardrobe matcher can consume stable IDs and categories from Outfit and report selected owned items or missing gear. Store wardrobe data independently so catalog upgrades cannot delete user entries. Keep local classification, OCR and optional cloud adapters behind a confirmation step before persisting suggested properties.
