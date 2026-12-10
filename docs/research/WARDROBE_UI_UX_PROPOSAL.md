# Wardrobe user experience proposal

Research date: **December 10, 2026**. Original mockups illustrate proposed screens and sample clothing. They are not app screenshots.

## Main entry

Add an optional Wardrobe destination alongside Today and Activities. A new user sees Quick Add and a brief explanation of local storage. Selecting a catalog card creates a draft with its title, category and inherited fields. A single Save action creates the owned item. Name and category are enough for manual entry. Fit, brand, photo, technical fields and personal overrides live in progressive disclosure. Need states say “In laundry” or “Wardrobe gap” rather than an icon alone.

| Flow | User interaction |
| --- | --- |
| Quick Add | Search existing templates by name, category or activity. Confirm title and category; photo and defaults review are optional. |
| Manual | Editable title and category. “Other” plus an optional user-defined category. Technical properties default to unknown. |
| Camera/gallery | Explicit Take photo or Choose photo, then crop or retake. A system picker avoids broad gallery permissions. Image analysis, when available, is an optional action. |
| Label | Dedicated crop with flash guidance. Keep recognized spans beside proposed values. Approve each important suggestion before saving. |
| Barcode/QR | Decode locally, show the identifier and let the user use it in their item record. Never open arbitrary QR payloads automatically. |
| Batch add | Prepare several drafts from templates or picked photos, then confirm each. Pause/resume locally and offer duplicate review. |
| Product lookup | Manual by default. An approved free lookup requires consent per destination and rights review for reusable descriptions/images. A code or brand is not a guaranteed product match. |

[Android Photo Picker](https://developer.android.com/training/data-storage/shared/photo-picker) · [Android camera intent](https://developer.android.com/media/camera/camera-intents)

## Original mockups

![Unified Add Item and evidence review](wardrobe-mockups/05-hybrid.svg)

![Wardrobe dashboard, categories, Quick Add and manual item details](wardrobe-mockups/01-entry.svg)

![Camera recognition, label scanning, item confirmation and batch/barcode entry](wardrobe-mockups/02-capture.svg)

![Personal outfits, activity outfits, wardrobe gaps, laundry and comfort feedback](wardrobe-mockups/03-outfits.svg)

![Backup, restore, optional AI consent and credential settings](wardrobe-mockups/04-control.svg)

## Interaction and accessibility

Use existing Material 3 teal colors and catalog icons. Preserve the light/dark/AMOLED/dynamic modes. Set a consistent reading order, meaningful labels for icon-only actions, no color-only warnings, and large touch targets. Keep photo previews out of the widget and notification by default. Avoid showing user titles or photos on a lock screen unless expressly enabled. Keep unsaved OCR/model output visually distinct from confirmed data and support Back without losing an intentional draft. An offline or unsupported AI state always leaves Quick Add and manual entry available. No modal should require a questionnaire to save an item.
