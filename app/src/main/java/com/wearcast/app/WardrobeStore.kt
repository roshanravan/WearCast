package com.wearcast.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.BitmapFactory
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class WardrobeProfile(val id: String, val name: String)
internal data class SavedWardrobeOutfit(val id: String, val name: String, val itemIds: List<String>)

internal enum class GarmentAvailability { READY, LAUNDRY, UNAVAILABLE }

internal val garmentPropertyKeys = setOf("brand", "model", "subcategory", "material", "color", "pattern", "size",
    "season", "activities", "insulation", "water", "wind", "care", "barcode", "certification", "uv_rating",
    "upf", "breathability", "moisture", "quick_drying", "reflectivity", "traction", "hem", "sleeve", "collar", "closure", "construction", "fit",
    "fabric_weight", "warmth", "style_number", "sku", "variant", "category_hint",
    "pockets", "pocket_closure", "wrinkle_resistant", "delicate", "walking_friendly", "packable", "bulk")

internal data class WardrobeItem(
    val id: String = UUID.randomUUID().toString(),
    val profileId: String,
    val catalogId: String? = null,
    val name: String,
    val category: ClothingCategory,
    val availability: GarmentAvailability = GarmentAvailability.READY,
    val favorite: Boolean = false,
    val quantity: Int = 1,
    val fields: Map<String, String> = emptyMap()
) {
    init {
        require(UUID.fromString(id).toString() == id)
        require(profileId == WardrobeStore.DEFAULT_PROFILE || UUID.fromString(profileId).toString() == profileId)
        require(name.isNotBlank() && name.length <= 120)
        require(catalogId == null || catalogId.length <= 100 && catalogId.matches(Regex("[a-z0-9]+(-[a-z0-9]+)*")))
        require(quantity in 1..99)
        require(fields.size <= allowedFields.size && fields.all { (key, value) -> key in allowedFields && value.length <= 500 })
    }

    private companion object {
        val allowedFields = garmentPropertyKeys + garmentPropertyKeys.flatMap { listOf("${it}_source", "${it}_source_url", "${it}_source_date") } +
            setOf("description", "description_source", "source_url", "source_date", "name_source", "category_source")
    }
}

internal class WardrobeStore(context: Context, databaseName: String = "wardrobe.db") :
    SQLiteOpenHelper(context.applicationContext, databaseName, null, 3) {

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE profile (id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL)")
        db.execSQL("""
            CREATE TABLE garment (
                id TEXT PRIMARY KEY NOT NULL, profile_id TEXT NOT NULL REFERENCES profile(id) ON DELETE CASCADE,
                catalog_id TEXT, name TEXT NOT NULL, category TEXT NOT NULL, availability TEXT NOT NULL,
                favorite INTEGER NOT NULL CHECK(favorite IN (0, 1)), quantity INTEGER NOT NULL CHECK(quantity BETWEEN 1 AND 99),
                fields TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX garment_profile ON garment(profile_id, name)")
        db.execSQL("INSERT INTO profile(id, name) VALUES (?, ?)", arrayOf(DEFAULT_PROFILE, "My wardrobe"))
        createOutfits(db)
        createPhotos(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        check(oldVersion in 1..2 && newVersion == 3)
        if (oldVersion == 1) createOutfits(db)
        createPhotos(db)
    }

    private fun createPhotos(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE garment_photo (
            id TEXT PRIMARY KEY NOT NULL, garment_id TEXT NOT NULL REFERENCES garment(id) ON DELETE CASCADE,
            kind TEXT NOT NULL, jpeg BLOB NOT NULL
        )""")
        db.execSQL("CREATE INDEX garment_photo_item ON garment_photo(garment_id)")
    }

    fun photoLabels(profileId: String, itemId: String): List<Pair<String, String>> =
        readableDatabase.rawQuery("""
            SELECT p.id, p.kind FROM garment_photo p JOIN garment g ON p.garment_id = g.id
            WHERE g.profile_id = ? AND g.id = ? ORDER BY p.rowid
        """.trimIndent(), arrayOf(profileId, itemId)).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0) to cursor.getString(1)) }
        }

    fun photo(profileId: String, photoId: String): ByteArray? =
        readableDatabase.rawQuery("""
            SELECT p.jpeg FROM garment_photo p JOIN garment g ON p.garment_id = g.id
            WHERE g.profile_id = ? AND p.id = ?
        """.trimIndent(), arrayOf(profileId, photoId)).use { cursor ->
            if (cursor.moveToFirst()) cursor.getBlob(0) else null
        }

    fun addPhoto(profileId: String, itemId: String, kind: String, jpeg: ByteArray) {
        require(kind in photoKinds && jpeg.size in 1..1_000_000)
        val db = writableDatabase
        db.beginTransaction()
        try {
            val belongsToProfile = db.rawQuery("SELECT 1 FROM garment WHERE id = ? AND profile_id = ?",
                arrayOf(itemId, profileId)).use { it.moveToFirst() }
            require(belongsToProfile && photoLabels(profileId, itemId).size < 8)
            db.insertOrThrow("garment_photo", null, ContentValues().apply {
                put("id", UUID.randomUUID().toString())
                put("garment_id", itemId)
                put("kind", kind)
                put("jpeg", jpeg)
            })
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun removePhoto(profileId: String, photoId: String) {
        writableDatabase.delete("garment_photo",
            "id = ? AND garment_id IN (SELECT id FROM garment WHERE profile_id = ?)", arrayOf(photoId, profileId))
    }

    private fun createOutfits(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE saved_outfit (
            id TEXT PRIMARY KEY NOT NULL, profile_id TEXT NOT NULL REFERENCES profile(id) ON DELETE CASCADE,
            name TEXT NOT NULL
        )""")
        db.execSQL("""CREATE TABLE outfit_garment (
            outfit_id TEXT NOT NULL REFERENCES saved_outfit(id) ON DELETE CASCADE,
            garment_id TEXT NOT NULL REFERENCES garment(id) ON DELETE CASCADE,
            PRIMARY KEY(outfit_id, garment_id)
        )""")
        db.execSQL("CREATE INDEX outfit_garment_item ON outfit_garment(garment_id)")
        db.execSQL("CREATE INDEX saved_outfit_profile ON saved_outfit(profile_id)")
    }

    fun outfits(profileId: String): List<SavedWardrobeOutfit> =
        readableDatabase.rawQuery("""
            SELECT o.id, o.name, o2g.garment_id FROM saved_outfit o
            LEFT JOIN outfit_garment o2g ON o.id = o2g.outfit_id
            WHERE o.profile_id = ? ORDER BY o.name COLLATE NOCASE, o.id
        """.trimIndent(), arrayOf(profileId)).use { cursor ->
            val names = linkedMapOf<String, String>()
            val members = mutableMapOf<String, MutableList<String>>()
            while (cursor.moveToNext()) {
                val id = cursor.getString(0)
                names[id] = cursor.getString(1)
                cursor.getString(2)?.let { members.getOrPut(id) { mutableListOf() }.add(it) }
            }
            names.map { (id, name) -> SavedWardrobeOutfit(id, name, members[id].orEmpty()) }
        }

    fun saveOutfit(profileId: String, name: String, itemIds: Set<String>, outfitId: String? = null) {
        require(name.isNotBlank() && name.length <= 100 && itemIds.isNotEmpty())
        val id = outfitId ?: UUID.randomUUID().toString()
        val db = writableDatabase
        db.beginTransaction()
        try {
            val owned = items(profileId).map(WardrobeItem::id).toSet()
            require(itemIds.all(owned::contains))
            if (outfitId == null) {
                db.execSQL("INSERT INTO saved_outfit(id, profile_id, name) VALUES (?, ?, ?)", arrayOf(id, profileId, name.trim()))
            } else {
                val values = ContentValues().apply { put("name", name.trim()) }
                require(db.update("saved_outfit", values, "id = ? AND profile_id = ?", arrayOf(id, profileId)) == 1)
                db.delete("outfit_garment", "outfit_id = ?", arrayOf(id))
            }
            itemIds.forEach {
                db.execSQL("INSERT INTO outfit_garment(outfit_id, garment_id) VALUES (?, ?)", arrayOf(id, it))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteOutfit(profileId: String, outfitId: String) {
        writableDatabase.delete("saved_outfit", "id = ? AND profile_id = ?", arrayOf(outfitId, profileId))
    }

    fun deleteProfile(profileId: String) {
        require(profileId != DEFAULT_PROFILE)
        writableDatabase.delete("profile", "id = ?", arrayOf(profileId))
    }

    fun profiles(): List<WardrobeProfile> =
        readableDatabase.rawQuery("SELECT id, name FROM profile ORDER BY id != ?, name COLLATE NOCASE", arrayOf(DEFAULT_PROFILE)).use { cursor ->
            buildList { while (cursor.moveToNext()) add(WardrobeProfile(cursor.getString(0), cursor.getString(1))) }
        }

    fun addProfile(name: String): WardrobeProfile {
        val clean = name.trim()
        require(clean.isNotEmpty() && clean.length <= 60)
        val profile = WardrobeProfile(UUID.randomUUID().toString(), clean)
        writableDatabase.insertOrThrow("profile", null, ContentValues().apply {
            put("id", profile.id)
            put("name", profile.name)
        })
        return profile
    }

    fun items(profileId: String): List<WardrobeItem> =
        readableDatabase.rawQuery("""
            SELECT id, catalog_id, name, category, availability, favorite, quantity, fields
            FROM garment WHERE profile_id = ? ORDER BY favorite DESC, name COLLATE NOCASE
        """.trimIndent(), arrayOf(profileId)).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(WardrobeItem(cursor.getString(0), profileId, cursor.getString(1), cursor.getString(2),
                        ClothingCategory.valueOf(cursor.getString(3)), GarmentAvailability.valueOf(cursor.getString(4)),
                        cursor.getInt(5) != 0, cursor.getInt(6), readFields(JSONObject(cursor.getString(7)))))
                }
            }
        }

    fun save(item: WardrobeItem) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            write(db, item)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun write(db: SQLiteDatabase, item: WardrobeItem) {
        val values = ContentValues().apply {
            put("profile_id", item.profileId)
            put("catalog_id", item.catalogId)
            put("name", item.name)
            put("category", item.category.name)
            put("availability", item.availability.name)
            put("favorite", if (item.favorite) 1 else 0)
            put("quantity", item.quantity)
            put("fields", JSONObject(item.fields).toString())
        }
        if (db.update("garment", values, "id = ? AND profile_id = ?", arrayOf(item.id, item.profileId)) == 0) {
            values.put("id", item.id)
            db.insertOrThrow("garment", null, values)
        }
    }

    fun delete(profileId: String, itemId: String) {
        writableDatabase.delete("garment", "id = ? AND profile_id = ?", arrayOf(itemId, profileId))
    }

    fun exportCsv(profileId: String): String {
        val fields = listOf("brand", "model", "subcategory", "material", "color", "pattern", "size",
            "season", "activities", "insulation", "wind", "water", "care")
        return buildString {
            append((listOf("name", "category", "availability", "favorite", "quantity", "catalog_id") + fields)
                .joinToString(","))
            append("\r\n")
            for (item in items(profileId)) {
                val columns = listOf(item.name, item.category.name, item.availability.name, item.favorite.toString(),
                    item.quantity.toString(), item.catalogId.orEmpty()) + fields.map { item.fields[it].orEmpty() }
                append(columns.joinToString(",", transform = ::wardrobeCsvCell))
                append("\r\n")
            }
        }
    }

    fun export(profileId: String, includePhotos: Boolean = false, settings: WardrobeProfileSettings? = null): String {
        val items = items(profileId).map { item ->
            JSONObject().put("id", item.id).put("catalogId", item.catalogId ?: JSONObject.NULL)
                .put("name", item.name).put("category", item.category.name).put("availability", item.availability.name)
                .put("favorite", item.favorite).put("quantity", item.quantity).put("fields", JSONObject(item.fields))
        }
        val outfits = outfits(profileId).map { outfit ->
            JSONObject().put("id", outfit.id).put("name", outfit.name).put("garments", JSONArray(outfit.itemIds))
        }
        val backup = JSONObject().put("schema", when {
            settings != null -> 4
            includePhotos -> 3
            else -> 2
        })
            .put("garments", JSONArray(items)).put("outfits", JSONArray(outfits))
        if (settings != null) backup.put("settings", settings.encode())
        if (includePhotos) {
            val photos = JSONArray()
            var encodedLength = 0L
            readableDatabase.rawQuery("""
                SELECT p.id, g.id, p.kind FROM garment_photo p JOIN garment g ON g.id = p.garment_id
                WHERE g.profile_id = ? ORDER BY p.id
            """.trimIndent(), arrayOf(profileId)).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getString(0)
                    val jpeg = photo(profileId, id) ?: continue
                    val encoded = Base64.encodeToString(jpeg, Base64.NO_WRAP)
                    encodedLength += encoded.length
                    require(encodedLength <= MAX_BACKUP_CHARS) { "Photo backup exceeds the file size limit" }
                    photos.put(JSONObject().put("id", id).put("garment", cursor.getString(1))
                        .put("label", cursor.getString(2)).put("jpeg", encoded))
                }
            }
            backup.put("photos", photos)
        }
        return backup.toString(2).also { require(it.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_CHARS) }
    }

    fun restore(profileId: String, raw: String, onSettings: ((WardrobeProfileSettings) -> Unit)? = null): Int {
        require(raw.length <= MAX_BACKUP_CHARS)
        val root = JSONObject(raw)
        val schema = root.getInt("schema")
        require(schema in 1..4)
        val settings = if (schema == 4) WardrobeProfileSettings.decode(root.getJSONObject("settings")) else null
        val rows = root.getJSONArray("garments")
        require(rows.length() <= 2_000)
        val imported = (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            WardrobeItem(row.getString("id"), profileId,
                if (row.isNull("catalogId")) null else row.getString("catalogId"),
                row.getString("name"), ClothingCategory.valueOf(row.getString("category")),
                GarmentAvailability.valueOf(row.getString("availability")), row.getBoolean("favorite"),
                row.getInt("quantity"), readFields(row.getJSONObject("fields")))
        }
        val sourceGarments = imported.map { it.id }.toSet()
        require(sourceGarments.size == imported.size)
        val outfits = if (schema >= 2) {
            val values = root.getJSONArray("outfits")
            require(values.length() <= 2_000)
            (0 until values.length()).map { index ->
                val row = values.getJSONObject(index)
                val id = row.getString("id")
                val name = row.getString("name")
                val members = row.getJSONArray("garments")
                require(UUID.fromString(id).toString() == id && name.isNotBlank() && name.length <= 100)
                require(members.length() <= sourceGarments.size)
                val memberIds = (0 until members.length()).map(members::getString)
                require(memberIds.toSet().size == memberIds.size && memberIds.all(sourceGarments::contains))
                SavedWardrobeOutfit(id, name, memberIds)
            }.also { require(it.map(SavedWardrobeOutfit::id).toSet().size == it.size) }
        } else emptyList()
        val photos = if (schema == 3 || schema == 4 && root.has("photos"))
            readBackupPhotos(root.getJSONArray("photos"), sourceGarments) else emptyList()
        val db = writableDatabase
        db.beginTransaction()
        val count = try {
            val existing = db.rawQuery("SELECT id FROM garment", null).use { cursor ->
                buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) }
            }
            val newItems = imported.filterNot { it.id in existing }
            // Retain stable IDs, skip existing records, and never overwrite another profile.
            newItems.forEach { write(db, it) }
            val owned = items(profileId).map(WardrobeItem::id).toSet()
            outfits.filter { it.itemIds.all(owned::contains) }.forEach { outfit ->
                val inserted = db.insertWithOnConflict("saved_outfit", null, ContentValues().apply {
                    put("id", outfit.id)
                    put("profile_id", profileId)
                    put("name", outfit.name)
                }, SQLiteDatabase.CONFLICT_IGNORE)
                if (inserted != -1L) outfit.itemIds.forEach { itemId ->
                    db.execSQL("INSERT INTO outfit_garment(outfit_id, garment_id) VALUES (?, ?)", arrayOf(outfit.id, itemId))
                }
            }
            for (photo in photos.filter { it.garment in owned }) {
                if (photoLabels(profileId, photo.garment).size >= 8) continue
                db.insertWithOnConflict("garment_photo", null, ContentValues().apply {
                    put("id", photo.id)
                    put("garment_id", photo.garment)
                    put("kind", photo.label)
                    put("jpeg", photo.jpeg)
                }, SQLiteDatabase.CONFLICT_IGNORE)
            }
            db.setTransactionSuccessful()
            newItems.size
        } finally {
            db.endTransaction()
        }
        if (settings != null) onSettings?.invoke(settings)
        return count
    }

    private data class BackupPhoto(val id: String, val garment: String, val label: String, val jpeg: ByteArray)

    private fun readBackupPhotos(rows: JSONArray, garments: Set<String>): List<BackupPhoto> {
        require(rows.length() <= garments.size * 8)
        val ids = mutableSetOf<String>()
        val perGarment = mutableMapOf<String, Int>()
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            val id = row.getString("id")
            val garment = row.getString("garment")
            val label = row.getString("label")
            val count = perGarment.getOrDefault(garment, 0) + 1
            require(UUID.fromString(id).toString() == id && ids.add(id))
            require(garment in garments && label in photoKinds && count <= 8)
            perGarment[garment] = count
            val encoded = row.getString("jpeg")
            require(encoded.length <= 1_333_336)
            val jpeg = Base64.decode(encoded, Base64.NO_WRAP)
            require(jpeg.size in 1..1_000_000)
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, options)
            require(options.outMimeType == "image/jpeg" && options.outWidth in 1..2048 && options.outHeight in 1..2048)
            BackupPhoto(id, garment, label, jpeg)
        }
    }

    private fun readFields(json: JSONObject): Map<String, String> =
        json.keys().asSequence().associateWith { json.get(it) as? String ?: error("Expected a text field") }

    companion object {
        val photoKinds = listOf("Front", "Back", "Brand label", "Materials label", "Care label", "Packaging", "Technical label")
        const val DEFAULT_PROFILE = "default"
        const val MAX_BACKUP_CHARS = 8_000_000
    }
}

internal fun wardrobeCsvCell(value: String): String {
    // Many spreadsheet apps interpret formula-like text even inside a quoted CSV cell.
    val prefix = value.trimStart().firstOrNull() in setOf('=', '+', '-', '@') ||
        value.firstOrNull() in setOf('\t', '\r', '\n')
    val safe = if (prefix) "'$value" else value
    return "\"${safe.replace("\"", "\"\"")}\""
}

internal data class OwnedWardrobeMatch(val garment: WardrobeItem, val exact: Boolean)

internal fun wardrobeMatch(item: CatalogItem, wardrobe: List<WardrobeItem>, catalog: ClothingCatalog): OwnedWardrobeMatch? {
    val ready = wardrobe.filter { it.category == item.category && it.availability == GarmentAvailability.READY }
        .sortedWith(compareByDescending<WardrobeItem> { it.favorite }.thenBy { it.name })
    val needsProtectiveLabel = item.subcategory == "helmet" || item.id == "appropriate-personal-flotation-device" ||
        item.id.startsWith("moto-") && item.subcategory in setOf("protective-jacket", "protective-trousers",
            "protective-footwear", "riding-suit", "impact-protection", "gloves")
    ready.firstOrNull { garment ->
        fun label(key: String) = garment.fields[key]?.trim()?.takeIf {
            it.isNotEmpty() && garment.fields["${key}_source"] == "user"
        }
        val uvVerified = item.properties["uv"] == null ||
            label("uv_rating")?.uppercase() in setOf("UV400", "100% UV", "99–100% UVA/UVB")
        val water = label("water")?.lowercase()?.replace('-', ' ')
        val waterVerified = when (item.properties["water"]) {
            "waterproof", "waterproof category" -> water == "waterproof"
            "water resistant" -> water in setOf("water resistant", "waterproof")
            else -> true
        }
        val windVerified = item.properties["wind"] == null ||
            label("wind")?.lowercase()?.replace('-', ' ') in setOf("wind resistant", "windproof")
        val visibilityVerified = item.properties["reflectivity"] == null ||
            label("reflectivity")?.lowercase() in setOf("reflective trim", "reflective")
        val tractionRecorded = item.properties["traction"] == null || label("traction") != null
        garment.catalogId == item.id && uvVerified && waterVerified && windVerified && visibilityVerified &&
            tractionRecorded && (!needsProtectiveLabel || label("certification") != null)
    }?.let { return OwnedWardrobeMatch(it, true) }
    if (item.category !in setOf(ClothingCategory.BASE, ClothingCategory.MIDDLE, ClothingCategory.SOCKS) ||
        item.role != EquipmentRole.COMFORT || item.id.startsWith("moto-") ||
        item.properties["weather"] != null || item.properties["water"] != null || item.properties["wind"] != null ||
        item.properties["uv"] != null || item.properties["reflectivity"] != null || item.properties["traction"] != null ||
        item.properties["insulation"] == null && item.properties["moisture"] == null) return null
    ready.firstOrNull { garment ->
        val linked = garment.catalogId?.let { id -> runCatching { catalog.item(id) }.getOrNull() }
        linked != null && linked.id != item.id && !linked.id.startsWith("moto-") &&
            linked.role == EquipmentRole.COMFORT && linked.category == item.category &&
            linked.subcategory == item.subcategory && linked.uses == item.uses && linked.properties == item.properties
    }?.let { return OwnedWardrobeMatch(it, false) }
    // Retain the original catalog recommendation when suggesting a manually described layer.
    val insulation = item.properties["insulation"] ?: return null
    if (item.uses.isNotEmpty() || item.properties.any { (key, value) ->
            value != null && key !in setOf("insulation", "layering")
        }) return null
    return ready.firstOrNull {
        it.catalogId == null &&
            it.fields["subcategory"]?.trim()?.equals(item.subcategory, ignoreCase = true) == true &&
            it.fields["insulation"]?.trim()?.equals(insulation, ignoreCase = true) == true ||
        it.catalogId == null && publishedComfortMatches(it, item, insulation)
    }?.let { OwnedWardrobeMatch(it, false) }
}

/** Published claims may suggest an owned comfort layer, while the catalog advice stays visible. */
private fun publishedComfortMatches(garment: WardrobeItem, item: CatalogItem, insulation: String): Boolean {
    fun published(key: String): String? {
        if (garment.fields["${key}_source"] != "product_page") return null
        val source = garment.fields["${key}_source_url"] ?: garment.fields["source_url"] ?: return null
        val date = garment.fields["${key}_source_date"] ?: garment.fields["source_date"] ?: return null
        if (productPageUrl(source)?.toString() != source || runCatching { java.time.LocalDate.parse(date) }.isFailure) return null
        return garment.fields[key]?.trim()?.lowercase(java.util.Locale.ROOT)
    }
    // Only equivalent stated warmth, no inferred GSM-to-temperature conversion.
    val thermal = published("insulation") ?: published("warmth")
    if (thermal != insulation.lowercase(java.util.Locale.ROOT)) return false
    val subtype = published("subcategory")
    return subtype == item.subcategory || (item.category == ClothingCategory.MIDDLE &&
        item.subcategory == "middle" && published("construction") in setOf("fleece", "sueded fleece"))
}
