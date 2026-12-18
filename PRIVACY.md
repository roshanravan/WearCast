# Privacy policy

WearCast does not implement accounts, advertising or analytics. Preferences, saved places, last known coordinates and cached forecasts are stored in local app storage. Uninstalling clears this storage.

Weather and air quality requests send coordinates to Open-Meteo. Place searches send typed queries to Open-Meteo and, where available, Android Geocoder. These services may receive network metadata such as IP addresses. Their own privacy policies apply. Update checks contact GitHub. Sharing uses Android's share sheet at your request.

Approximate location permission is optional; manual city selection is available. Notification permission is optional. Daily notifications use the default city or last known live coordinates. Configured widgets can refresh forecasts in the background using those saved coordinates or a selected city. No background location permission is requested.

Disable permissions in Android Settings, disable notifications in WearCast, or clear app data to remove stored information. See https://open-meteo.com/en/terms and https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement.

WearCast is developed by Farshid Roshanravan (`roshanravan`). For support or privacy requests, contact [roshanravan@omg.lol](mailto:roshanravan@omg.lol). Use private email for questions involving personal data. The [public issue tracker](https://github.com/roshanravan/WearCast/issues) is available for general bugs and feature requests.

## Secure settings backup and restore (v1.6.4)

Standard settings exports exclude API credentials. At your request, complete encrypted settings backups include configured API keys and preferences protected locally using AES-256-GCM and a password derived through PBKDF2-HMAC-SHA256. WearCast does not store or recover the password, upload the backup, or send API requests during export or restore. Choose your own file destination and protect the backup and password. Imported credentials are encrypted using the destination Android Keystore; existing credentials are replaced only with explicit approval. A standard or encrypted file may contain private configuration and location information, and files saved outside WearCast remain under the destination's own privacy and retention policy. [Secure backup guide](docs/SECURE_SETTINGS_BACKUP.md)

## Optional weather sources in v1.4

When used, Open-Meteo and NOAA/NWS receive coordinates or derived regional grid identifiers, plus standard connection metadata. NOAA/NWS weather and warning requests are based on eligibility and app settings. Forecast preferences and caches remain on the device. No personal provider keys or paid backends are included.

## v1.5 development preview

Wardrobe data includes garment details, availability, saved outfits, local profile names and any photos you choose to add. WearCast uses these records for inventory management and owned-item recommendations. The app stores them on the device. It delegates optional photo capture to the device camera and opens the system picker for chosen images and backup files. Its inventory export writes garment and outfit records, plus optional photos and selected profile preferences, to the destination you choose, which can be a cloud-backed location. Exports and files you share are managed outside WearCast and remain until you delete them there.

The GitHub edition checks GitHub for release updates when enabled. Galaxy Store and F-Droid builds receive updates through their distribution channels. Weather, search and update services may independently retain connection data according to their policies. WearCast retains locally saved records until you remove them, clear app data or uninstall. You can review and edit saved records in the app, revoke optional permissions in Android settings and contact the developer about privacy questions. Material privacy changes will be described in the affected release notes and the app’s privacy screen.

Saved travel checklists include trip dates, saved destination names, selected traveler nicknames and packing items. The planner calculates them on the device using cached city forecasts. You can remove saved checklists, export them to a chosen location or share them through Android. Optional planner comfort feedback stores clothing selections, groups of forecast conditions and comfort responses on the device, separately per profile. You can disable new reports or reset the saved history in Activities. Activity defaults and named motorcycle setups also stay on the device. These features send none of those records to WearCast or an AI provider.

The optional KWGT bridge sends selected fields from cached city forecasts and general advice to the installed KWGT app. The v1.5.1 development version adds cache-only automatic synchronization during setup, foreground resume, forecast refresh and after Android starts. You can switch automatic synchronization off. The connection test sends a fixed status message. A separate preview and one-time confirmation can send up to eight favorite wardrobe item names. No profile names, photographs or keys are sent to KWGT. WearCast can request clearing shared values. KWGT manages its own storage and display.

Local SmartScan reads clothing labels and receipts on the device. It only proposes clothing rows from a receipt and does not intentionally retain the receipt or its payment details. Voice entry requests microphone permission only when used and uses the installed Android on-device recognition service. WearCast does not store audio. A manufacturer import sends a request to the public site selected by the user, without URL query parameters or wardrobe data.

In development editions with OpenRouter, the optional visual recognition feature sends one explicitly selected photo and a generic recognition prompt to OpenRouter after confirmation. The photo is normalized to strip source image metadata. The app does not send receipts, wardrobe inventory or profile details. OpenRouter still receives connection metadata and the user-supplied API key. The key is stored encrypted using Android Keystore and can be deleted from the app. Requests restrict routing to free structured-output models, deny data collection and request zero-data-retention endpoints. The provider's own privacy terms apply. [OpenRouter privacy policy](https://openrouter.ai/privacy)

Help & Support prepares drafts on the device. Diagnostics are off by default and contain only app, device, display, theme and unit information. The app does not collect logs or retrieve saved personal records for a draft. You can select a screenshot yourself. Your email client receives the attachment only when you open a draft with it. GitHub Issues are public and accept screenshots you attach there yourself. Opening Ko-fi takes you to a third-party website. WearCast does not process payments. [Support guide](docs/V1.5_HELP_SUPPORT.md).
