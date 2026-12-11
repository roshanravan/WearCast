# WearCast v1.5 media library

The files in this directory are draft promotional compositions. Original unedited captures, installed APK hashes and device/configuration details are kept in the [screenshot archive](../../screenshots/v1.5/development/README.md). The website, social and store uploads await release approval and edition-specific final acceptance.

| Draft export | Placement |
| --- | --- |
| [Overview](draft/github-overview.png) | 1280 × 640 repository social preview and developer website hero |
| [Feature graphic](draft/store-feature.png) | 1024 × 500 general promotional layout using the GitHub draft |
| [F-Droid feature graphic](draft/foss-feature.png) | 1024 × 500 with the actual FOSS edition |
| [Samsung banner](draft/samsung-banner.png) | 1600 × 900 with the actual Samsung edition, staged for placement review |
| [Weather](draft/weather-intelligence.png) | 1600 × 900 forecast and clothing overview |
| [Wardrobe and SmartScan](draft/wardrobe-smartscan.png) | 1600 × 900 local wardrobe overview |
| [Motorcycling](draft/motorcycling.png) | 1600 × 900 ride planner overview |
| [Travel packing](draft/travel-packing.png) | 1600 × 900 trip setup and checklist |
| [Kustom widgets](draft/widget-showcase.png) | 1600 × 900 launcher and KWGT demonstration |
| [Native widgets](draft/native-widgets.png) | 1600 × 900 comparison of actual Minimal, Detailed Dashboard and Hiking widgets in one launcher slot. Development preview with launcher icons visible. |
| [Appearance](draft/appearance.png) | 1600 × 900 comparison of Light, Dark and AMOLED black |
| [Help & Support](draft/help-support.png) | 1600 × 900 support and optional diagnostics |
| [Unfolded dashboard](draft/foldable.png) | 1600 × 900 public APK on an unfolded Android emulator, suitable for GitHub documentation and promotional review |

Use the 16:9 art as a starting point for YouTube, Reddit, Discord and general social posts. Check the actual placement, cropping and upload limits before publishing. Samsung describes 4–8 screenshots as PNG or JPG, dimensions of 320–3840 px, and up to 2:1 aspect ratio. Keep the originals and use correctly sized derivatives when a tall capture needs padding. F-Droid accepts PNG and JPEG in supported Fastlane image directories. The GitHub preview is under its recommended 1 MB. Recheck current Play requirements if submission resumes. [Samsung image fields](https://developer.samsung.com/galaxy-store/galaxy-store-developer-api/content-publish-api/reference.html#screenshots-parameters) · [F-Droid image metadata](https://f-droid.org/docs/All_About_Descriptions_Graphics_and_Screenshots/) · [GitHub social preview](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/customizing-your-repositorys-social-media-preview) · [Google Play preview assets](https://support.google.com/googleplay/android-developer/answer/9866151) · [YouTube thumbnails](https://support.google.com/youtube/answer/72431).

For accepted edition-specific store captures, start with Today and a representative outfit, then Activities, Wardrobe/SmartScan and packing. Use the remaining slots for relevant launcher widgets, forecast comparison and tablet or foldable layouts. Keep optional cloud screens out of FOSS listing images.

Edit [campaign.html](campaign.html) to regenerate the compositions. Open it locally in Chromium with the `panel` query parameter set to `overview`, `foss`, `samsung`, `weather`, `wardrobe`, `motorcycle`, `packing`, `widgets`, `native`, `themes`, `support` or `foldable`. Render at the dimensions in the table and check the resulting image for cropped text, app controls and private information.
