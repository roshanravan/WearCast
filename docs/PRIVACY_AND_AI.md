# Privacy requirements for optional AI

The AI Intelligence Center keeps up to 20 recent recognition outcomes on the device. Each entry has a timestamp, provider, route mode, and result. SmartScan 2.0 additionally records the HTTP error code when available. It contains no API key, endpoint, model, image, prompt or response text. Clear the history in AI settings. The separate local attempt counter tracks the app's cap. The provider supplies authoritative billing and quota information.

The released app’s data handling is documented in the [privacy policy](../PRIVACY.md). This design applies to future authorized AI features. WearCast remains free, open source, ad-free and account-free, with a fully functional non-AI core. A user may choose local processing or pay their selected provider directly. WearCast will not fund API traffic or require a shared backend.

| Data | Handling |
| --- | --- |
| Credentials | Encrypt with Android Keystore-backed keys; exclude from Android backup and standard WearCast exports. The optional complete settings export in v1.6.4 encrypts credentials with a user-defined password and restores them into the destination vault after authentication and explicit selection. Never include keys in diagnostics, screenshots, commits or crash reports. [Secure backup](SECURE_SETTINGS_BACKUP.md) |
| Garment images | Select explicitly, preview recipient and task, strip metadata and minimize size. Ask for authorization before external transmission. Avoid background uploads, broad storage access and unapproved fallback. |
| Wardrobe, family and location | Prefer derived weather windows and the selected profile’s relevant garments. Keep names, precise coordinates and other household data out unless essential and separately approved. |
| Results | Label provider suggestions and provenance. Preserve original user-confirmed fields until reviewed. Use local storage for reviewed data and allow deletion of local AI usage history. |
| Pricing and policy | Identify provider, route and new processor before fallback. Do not promise continued free service or retention terms. Surface vendor terms and a dated disclosure during setup. |

Test credential deletion, logs, screenshots, diagnostics, backups, cancellation, device transfer, endpoint changes and no-consent paths using synthetic inputs. Disable AI immediately when the user opts out. Weather, wardrobe management and planner functionality continue locally or through their existing weather services. [Architecture](AI_ARCHITECTURE.md)
