# Website 2.0 feature coverage

Public claims use the official **v1.6.7 GitHub build (19)**. Use the [master registry](MASTER_FEATURE_REGISTRY.md) for implementation and acceptance evidence, the [release notes](RELEASE_NOTES_1.6.7.md) for Personal Clothing & Style Intelligence, and the [roadmap](../ROADMAP.md) for future scope. A named Android feature and a browser illustration carry different evidence.

The v1.6.3 SmartScan 2.0 release adds a substantially enhanced editor, research routing and text/multiple-photo recognition. The [SmartScan guide](SMARTSCAN_2_USER_GUIDE.md) and [release notes](RELEASE_NOTES_1.6.3.md) document these changes. Existing gallery ordering and assets remain intact. The website discovers the official APK and release notes from GitHub's latest stable release and uses the [accepted APK checksum](V1.6.3_ACCEPTED_APK_SHA256.txt).

| Website area | Stable scope and boundaries | Authoritative evidence |
| --- | --- | --- |
| Weather and locations | Ten weather choices, individual Open-Meteo models, direct eligible NWS, fallback, comparisons, cache freshness, local-time planning, UV, AQI and eligible warnings. Saved-city actions and export are v1.6.2. | [Weather Intelligence](WEATHER_INTELLIGENCE.md) · [Settings](V1.6.2_SETTINGS.md) |
| Clothing and comfort | Current layers, transitions, carry cues, activity gear and profile sensitivity. Browser examples are simplified simulations. | [How it works](HOW_IT_WORKS.md) · [v1.6 guide](V1.6.0_USER_GUIDE.md) |
| Wardrobe and recognition | Local profiles, photos, saved outfits, matching, SmartScan OCR and editable import drafts. Optional provider recognition is experimental and may require credentials or incur fees. | [Wardrobe](WARDROBE_USER_GUIDE.md) · [AI privacy](PRIVACY_AND_AI.md) |
| Activities and travel | All 13 registered profiles and variants, activity windows, vehicle setup and multi-stop packing. Route weather is future scope. | [Activities](activities/README.md) · [Travel](SCENARIOS.md) |
| Personalization and notifications | Home layout, three navigation styles, setup, appearance, typography, Live, Notification Studio, quiet hours and weather-change alerts. Delivery depends on Android. | [Experience release](RELEASE_NOTES_1.6.1.md) · [Settings](SETTINGS.md) |
| Widgets and KWGT | 18 native layouts including nine weather-only choices. Three KWGT city slots, 392 variable definitions, 31 editor templates and cached opt-in sync. KWGT is a separate receiver. Portfolio mockups are not launcher verification. | [Widget guide](WIDGET_GUIDE.md) · [KWGT guide](KUSTOM_INTEGRATION_GUIDE.md) |
| Personal comfort | Profile preferences, advanced coverage, strict matching, clothing families, Today’s Vibe, aesthetics, moods, fabric reference, color palettes and confirmed convenience preferences | [Personal Clothing & Style Intelligence](PERSONAL_CLOTHING_INTELLIGENCE.md) · [Tutorial](PERSONAL_STYLE.md) |
| Security and downloads | Account-free core, private credentials, voluntary support, official GitHub signature, verified updater, Obtainium and separate wardrobe backup. Standard settings JSON excludes keys. v1.6.4 adds authenticated encrypted export including API credentials and selective restore. [Secure backup guide](SECURE_SETTINGS_BACKUP.md). | [Privacy](../PRIVACY.md) · [Release verification](V1.6.2_SETTINGS.md) |
| Gallery and community | Versioned originals, fixture provenance, creator story and Sia attribution. Form-factor images retain their original evidence labels. | [Screenshot archive](SCREENSHOT_ARCHIVE.md) · [Creator story](../README.md#why-i-created-wearcast) |

## Showcase build and review

Run `python tools/build_showcase.py <output-directory>` and serve that directory over HTTP. The build reads the stable Android provider, activity, layout and KWGT registries, and checks that the versioned image sources exist. Site-only changes publish with the Pages workflow. The public canonical address is [roshanravan.omg.lol/WearCast](https://roshanravan.omg.lol/WearCast/).

Website 2.0 reuses 34 previously captured screenshots. The Foldables and tablets group includes labeled v1.5.0 emulator archives. The archived weather comparison and rendered KWGT examples retain their original edition and build captions. No new application screenshots were needed for this redesign. The social sharing graphic is a derivative made from two genuine v1.6.2 captures.

## Public deployment verification

The [Website 2.0 deployment](https://github.com/roshanravan/WearCast/actions/runs/50185343090) passed. Browser checks covered gallery filters, focus return, keyboard controls, clipboard, documentation search, theme selection, wardrobe and comfort simulations, notification and dashboard previews, and KWGT slot 3 with Fahrenheit. Responsive checks covered 390, 768 and 1366 pixel viewports. Separate runs verified no-JavaScript content, reduced motion and full-resolution zoom. No physical form-factor or screen reader session was performed for the website.

All 34 deployed previews returned successfully, along with the social image, robots file and sitemap. The initial first-party HTML, CSS, JavaScript, manifest, icon and hero image total about 81 KiB before compression. Deferred gallery thumbnails total about 1.06 MiB. Stable release discovery continues to show v1.6.2.

New [Advanced Weather guide](ADVANCED_WEATHER.md), [all 121 field records](V1.6.6_FIELD_DISPOSITION.csv), [provider audit](V1.6.6_PROVIDER_CAPABILITIES.csv), [formula reference](V1.6.6_KWGT_REFERENCE.md) and [targeted captures](screenshots/v1.6.6/README.md) support the current website. The gallery retains all prior captures in order, with new weather screenshots appended.

The v1.6.7 showcase adds only three materially changed [style and comfort captures](screenshots/v1.6.7/README.md); the 40 earlier entries and their ordering are preserved. The guide covers all seven approved proposals and retains the weather and KWGT registry.

The [v1.6.7 deployment](https://github.com/roshanravan/WearCast/actions/runs/50348624261) and live browser checks at 390 and 1440 pixels passed. All 43 previews returned HTTP 200, the live latest stable links point to v1.6.7, and the displayed SHA-256 matches the verified production APK.

The v1.6.8 clothing audit adds text-based examples and an updated style article. All 43 existing gallery entries, captures, order, animations and formula contracts are retained. [Examples](V1.6.8_PERSONALIZATION_EXAMPLES.md).

The [v1.6.8 deployment](https://github.com/roshanravan/WearCast/actions/runs/50357848014) passed; live 390 and 1440 px browser checks confirmed stable v1.6.8 download, checksum and formula copying. All 43 previews returned HTTP 200.

The v1.7.0 stable release adds Daily Lifestyle & Exposure (with preset icons), Environmental Intelligence, Protective Gear, Better Outdoor Window, and native graphical Weather Details (Compact/Visual/Professional with Source+ pinned last), plus 11 targeted [v1.7.0 emulator captures](screenshots/v1.7.0/README.md) appended after all 43 preserved historical previews (54 total), 19 native widget layouts, 404 KWGT city-slot variable definitions, and 33 templates. The [v1.7.0 deployment](https://github.com/roshanravan/WearCast/actions/runs/51877317919) and [documentation validation](https://github.com/roshanravan/WearCast/actions/runs/51877317867) passed, and live `https://roshanravan.omg.lol/WearCast/` plus v1.7.0 preview assets returned HTTP 200 with zero overflow at 390 and 1440 px.

The website-only v1.7.0 modernization adds a ten-category intelligence index, graphical Weather Details guide, latest-release gallery view and verifiable native-engine demos. [Implementation and verification review](WEBSITE_MODERNIZATION_REVIEW.md).

The homepage uses a [three-device hero showcase](WEBSITE_HERO_SHOWCASE.md) built from versioned gallery entries. Keep its preview derivatives and provenance synchronized with the selected gallery entries. Changes to the hero do not require regathering the gallery.
