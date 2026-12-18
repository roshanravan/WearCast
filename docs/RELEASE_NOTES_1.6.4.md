# WearCast v1.6.4 — Secure Backup & Restore

Candidate versionCode 16. WearCast adds password-protected settings migration across devices while preserving the existing free, account-free and ad-free core.

- **Standard export** keeps the existing readable settings JSON without API credentials.
- **Complete encrypted export** includes saved AI keys, models, custom endpoints and research/fallback settings in a portable authenticated encrypted file.
- **Import and restore** supports standard and encrypted backups, including previous settings exports. Select the settings groups you want and explicitly approve replacement of existing credentials. Missing keys are preserved.
- Encryption uses AES-256-GCM with PBKDF2-HMAC-SHA256 (600,000 iterations), a fresh salt and nonce, and a user-defined password. The password cannot be recovered by WearCast. Imported keys are protected using the destination Android Keystore.
- The existing wardrobe/inventory backups remain separate. FOSS builds do not restore cloud AI functionality.

[Secure backup and restore guide](SECURE_SETTINGS_BACKUP.md) · [Changelog](../CHANGELOG.md) · [Privacy policy](../PRIVACY.md).
