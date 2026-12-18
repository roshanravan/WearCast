# WearCast v1.6.4 — Secure Backup & Restore

Stable GitHub release, versionCode 16. [Signed APK](https://github.com/roshanravan/WearCast/releases/download/v1.6.4/WearCast-v1.6.4.apk) · [SHA-256](https://github.com/roshanravan/WearCast/releases/download/v1.6.4/SHA256SUMS.txt). WearCast adds password-protected settings migration across devices while preserving the existing free, account-free and ad-free core.

- **Standard export** keeps the existing readable settings JSON without API credentials.
- **Complete encrypted export** includes saved AI keys, models, custom endpoints and research/fallback settings in a portable authenticated encrypted file.
- **Import and restore** supports standard and encrypted backups, including previous settings exports. Select the settings groups you want and explicitly approve replacement of existing credentials. Missing keys are preserved.
- Encryption uses AES-256-GCM with PBKDF2-HMAC-SHA256 (600,000 iterations), a fresh salt and nonce, and a user-defined password. The password cannot be recovered by WearCast. Imported keys are protected using the destination Android Keystore.
- The existing wardrobe/inventory backups remain separate. FOSS builds do not restore cloud AI functionality.

The signed candidate passed fresh install and all ten official-baseline upgrade cases on Android 16 16 KiB, with settings and applicable wardrobe/outfit data preserved. Independent emulators passed the synthetic encrypted export and cross-device import, credential preservation/replacement, and the backup UI smoke check. No physical device or live AI request was used. [Signed verification](https://github.com/roshanravan/WearCast/actions/runs/50219358111) · [Portable backup verification](https://github.com/roshanravan/WearCast/actions/runs/50219358179).

[Secure backup and restore guide](SECURE_SETTINGS_BACKUP.md) · [Changelog](../CHANGELOG.md) · [Privacy policy](../PRIVACY.md).
