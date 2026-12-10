# Local wardrobe database architecture

Research date: **December 10, 2026**. Proposed for approval.

## Storage decision

| Option | Strength | Cost |
| --- | --- | --- |
| AndroidX Room over SQLite | Verified queries, explicit relationships and migration tests. Fits locally queried inventories, availability and outfits. | Adds dependencies and code generation. Pin a stable Room line compatible with WearCast’s Kotlin 2.0.21 and Android 10 build. Review resolved dependencies for each distribution. |
| Direct SQLite | Small platform-only dependency surface. Full query and indexing control. | More handwritten constraints, migrations, cursor mapping and concurrency tests. |
| JSON or DataStore | Good for small configuration flags, not a relational item store. | Whole-document updates, joins and model drift become difficult as photos, fields and outfits grow. |

Use Room for wardrobe relationships, app-private files for images and SharedPreferences or DataStore for small UI choices. Keep the packaged master catalog immutable. Images, database rows and exports belong to the user. [Room](https://developer.android.com/training/data-storage/room) · [Migrations](https://developer.android.com/training/data-storage/room/migrating-db-versions) · [App-specific storage](https://developer.android.com/training/data-storage/app-specific)

## Proposed schema

| Entity | Fields and constraints |
| --- | --- |
| Profile | UUID primary key, display name, created timestamp, active flag. One local profile initially. No login identity. |
| UserCategory | UUID, profile FK, name and optional canonical category. Unique profile/name key. Null canonical category remains usable for organization. |
| OwnedItem | UUID, profile FK, nullable catalog ID (logical foreign key only), captured catalog version and category, user category FK, title, optional brand, size, colors, favorite, availability, created and modified timestamps. Availability is READY, LAUNDRY, UNAVAILABLE, or ARCHIVED. |
| ItemProperty | Item FK, property code, versioned typed value, unit, source, confirmation flag, observation time and optional evidence FK. Composite key item/property. Nullable value or absent row represents unknown. Separate observed label text from the normalized value. |
| Photo | UUID, item FK, private relative path, MIME type, dimensions, content hash, created time and purpose (garment or label). No original URI or geolocation retained after managed import. |
| ItemActivity | Item FK and stable activity/variant identifiers, optional allow/avoid. Composite key item and activity. |
| Outfit / OutfitItem | Outfit UUID, profile FK, name, purpose, optional seasons/activities and ordered slots. Link item UUIDs. If an item is deleted, retain only an explicit empty slot where useful. |
| ComfortEvent | UUID, profile FK, outfit and item references where retained, coarse activity/exertion and weather bands, timestamp, comfort rating and optional local note. |
| DeletionJob | Relative file token and attempt state. Allows retry after a crash between committing database deletion and deleting a photo. Never store keys or an external URL. |

Use composite parent/profile keys for cross-table references where needed and enforce isolation in DAO queries. Index profile, catalog ID, canonical category, availability and outfit. Cascade only profile-owned records. Photos and archives use canonical paths rooted in app storage.

```mermaid
erDiagram
    PROFILE ||--o{ OWNED_ITEM : owns
    PROFILE ||--o{ USER_CATEGORY : names
    PROFILE ||--o{ OUTFIT : saves
    OWNED_ITEM ||--o{ ITEM_PROPERTY : records
    OWNED_ITEM ||--o{ PHOTO : includes
    OWNED_ITEM ||--o{ ITEM_ACTIVITY : permits
    OUTFIT ||--o{ OUTFIT_ITEM : contains
    OWNED_ITEM o|--o{ OUTFIT_ITEM : fills
    PROFILE ||--o{ COMFORT_EVENT : logs
```

### Sample records

| Owned item | Template link | State and evidence |
| --- | --- | --- |
| `item-31`, Navy rain shell | `waterproof-shell` | READY. Polyester shell from user-confirmed OCR reading. Waterproof rating unknown. Favorite. |
| `item-54`, Grey trail boots | `hiking-boots` | LAUNDRY. Explicit user preference for Hiking. Do not propose until available. |
| `item-77`, Bike tool roll | None | READY. Custom Accessories category. Canonical equipment category confirmed manually. |
| `outfit-8`, Wet commute | Not applicable | Slot outer links to item-31. Future lower-body slot can be marked as a wardrobe gap. |

Stable item IDs always survive catalog changes. Store resolved defaults as a captured snapshot with provenance. Catalog renames or deprecations can offer an explicit template review but cannot overwrite personal fields, photos, availability or matching overrides. Unit and property vocabularies have versions separate from the Room schema. Migrate with exported schemas and fixture upgrades. Reject newer unknown backup schema versions rather than silently dropping fields.

## Photos, backup and deletion

Make all images optional. Use Android Photo Picker or Storage Access Framework fallback on older devices and a system camera intent with a time-limited FileProvider URI. Copy the selected photo into sandbox storage, decode with dimension limits, re-encode a size-bounded copy without EXIF, and save a thumbnail. Prefer photographs of the garment alone. Save label photos only by explicit choice, with an OCR draft separate from saved item data. Temp writes, final rename and staged deletion need crash-recovery tests. [Photo picker](https://developer.android.com/training/data-storage/shared/photo-picker) · [FileProvider](https://developer.android.com/reference/androidx/core/content/FileProvider)

Because WearCast currently disables Android backup, provide an explicit user-controlled export via the document picker. Use a versioned manifest, JSON records and optionally image entries with hashes. Keep the default export restricted to user-selected profiles, and offer a no-photo mode. Clearly identify an unencrypted export. If encrypted exports are approved, use a reviewed passphrase-based authenticated format and a documented recovery model. Device-bound keys cannot be used to decrypt backups on another device. Exclude API keys, location caches, raw OCR drafts and debug files. [Storage Access Framework](https://developer.android.com/training/data-storage/shared/documents-files) · [Keystore](https://developer.android.com/privacy-and-security/keystore)

Stage restore in a private temp directory. Enforce entry count, maximum uncompressed size and no traversal, symlinks or unexpected paths. Validate schema, hashes, image types, profile ownership and references before a single database transaction. Preview conflicts. Use stable UUIDs plus record hashes for idempotency. Preserve both copies under a new UUID on a meaningful conflict unless the user selects replace. Clear temp files and support interrupted-restore recovery.

Deleting a photo, item or profile removes its records and schedules associated files for cleanup. A delete-all action removes the local database, asset files, draft data and any optional keys. Copies exported to another app remain under the user's control. SQLite disk reclamation and flash behavior vary, so deletion is not a guarantee of forensic erasure.
