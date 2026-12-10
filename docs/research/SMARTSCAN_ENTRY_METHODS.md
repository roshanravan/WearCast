# SmartScan entry methods

Research date: **December 10, 2026**. Each route feeds the same local wardrobe draft and confirmation flow.

| Route | Proposed interaction | Evidence and guardrails |
| --- | --- | --- |
| Quick Add | Pick a catalog template, keep default title or edit it, save. | Template snapshot with provenance. No photo or questionnaire required. |
| Manual | Type an item name, choose or create a category, save. | Unknown properties stay unknown. Optional details appear below the saveable minimum. |
| Camera and gallery | Take a garment photo or pick one or more. Crop, rotate and attach locally. | Use system camera intent and Photo Picker. Avoid broad storage permissions and retain no EXIF location. |
| Offline single item | Suggest one category and alternatives from the chosen crop. | Calibrated abstention. Wrong or unknown items go back to Quick Add. Do not infer technical claims. |
| Multiple items in one photo | Detect or let the user draw boxes, then select separate drafts for each garment. | Start with manual crop regions before adding object detection. Suppress duplicates across overlapping boxes. Keep uncertain detections editable and preserve independent items. |
| Batch wardrobe entry | Queue chosen photos or templates, present a review list, confirm items individually or a deliberately selected set. | Pause, resume and cancel locally. No background captures, provider requests or bulk commits without review. |
| Label OCR | Crop text and confirm mapped fiber, size, brand, style or care fields. | Attach text spans and scope (shell vs lining). Separate OCR from care-pictogram detection. |
| Barcode / QR | Decode locally, accept ID into draft. Offer product search only when requested. | QR data are untrusted text. No auto-open, callbacks or scraping. UPCs can represent a family rather than the item variant. |
| Voice | Push to speak, show transcript and parse category/color before review. | On-device availability must be verified; platform recognition can use a remote service. Avoid always-listening flows. Voice disabled when local availability cannot be established for the offline path. |
| Natural-language description | “Blue rain shell, medium” becomes three proposed fields using catalog aliases, color and size dictionaries. | Start with deterministic parsing. Negative phrases and unknown units remain raw text, not matched specs. |
| Product URL | Paste a public product URL; show a local link card without a fetch by default. Optional approved import reads only known structured fields such as Product JSON-LD. | Require permitted site terms and user action. Use a bounded allowlisted HTTPS fetch without cookies, credentials, browser automation or paywall bypass. Recheck redirects, deny private hosts, cap content size and do not execute returned scripts. |
| Manufacturer data | Match exact brand, model, SKU, size and regional variant before proposing specifications. | Store source URL, verification date, reported unit and product variant. Avoid rehosting source descriptions or pictures unless rights permit it. |
| Receipt | Local OCR on a user crop gives candidate item labels and quantities. Pick which lines to add. | Discard card numbers, contact info, loyalty IDs and unrelated lines. Receipt labels and SKU abbreviations are clues, not garment specifications. No remote uploads by default. |
| CSV and JSON | Import into a preview queue or export the selected profile. Use a versioned schema with definite units. | Cap rows, file sizes and archive expansion. Reject path traversal and unknown schema. Protect spreadsheet exports from formula injection. Confirm conflicts and show failures before commit. |

[Photo Picker](https://developer.android.com/training/data-storage/shared/photo-picker) · [Camera intents](https://developer.android.com/media/camera/camera-intents) · [On-device speech and fallback](https://developer.android.com/reference/android/speech/SpeechRecognizer) · [Offline speech candidate](https://github.com/ggml-org/whisper.cpp) · [Product schema](https://schema.org/Product) · [ML Kit OCR](https://developers.google.com/ml-kit/vision/text-recognition/v2/android) · [ZXing](https://github.com/zxing/zxing)

## Example interactions

- **Rain shell:** choose photo → select catalog shell suggested from shape → crop label → approve polyester for shell layer → leave waterproof rating unknown → Save. If the user later pastes an eligible manufacturer URL, it adds a separate verifiable candidate without overwriting the existing item.
- **Bike storage:** choose one photo with helmet, jersey and tool roll → draw or confirm three regions → select helmet template and two other matches → skip an unresolved fourth object → review and save only the selected drafts.
- **Trip packing:** import a local inventory CSV → preview duplicates → assign availability → run the deterministic packing checklist for the destination forecast. No garment photo is sent.
- **Voice fallback:** local recognition unavailable → type “black hiking boots” → the parser proposes color and category while keeping traction, insulation and waterproofing unknown.

[Unified Add Item mockup](wardrobe-mockups/05-hybrid.svg) · [Draft architecture](HYBRID_WARDROBE_ARCHITECTURE.md)
