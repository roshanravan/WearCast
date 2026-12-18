package com.wearcast.app

import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

private const val PRODUCT_CACHE_LIMIT = 12
private const val PRODUCT_CACHE_DAYS = 14L

internal fun cachePublishedProduct(previous: String?, draft: WardrobeDraft): String {
    val source = requireNotNull(draft.fields["source_url"])
    require(productPageUrl(source)?.toString() == source && draft.fields["name_source"] == "product_page")
    val entry = JSONObject().put("name", draft.name).put("fields", JSONObject(draft.fields))
    val entries = runCatching { JSONArray(previous.orEmpty()) }.getOrElse { JSONArray() }
    val result = JSONArray().put(entry)
    for (index in 0 until minOf(entries.length(), PRODUCT_CACHE_LIMIT)) {
        val existing = entries.optJSONObject(index) ?: continue
        if (existing.optJSONObject("fields")?.optString("source_url") != source && result.length() < PRODUCT_CACHE_LIMIT) {
            result.put(existing)
        }
    }
    return result.toString()
}

internal fun readPublishedProductCache(encoded: String?, url: String, today: LocalDate, catalog: ClothingCatalog): WardrobeDraft? {
    if (productPageUrl(url)?.toString() != url) return null
    val entries = runCatching { JSONArray(encoded.orEmpty()) }.getOrNull() ?: return null
    for (index in 0 until minOf(entries.length(), PRODUCT_CACHE_LIMIT)) {
        val entry = entries.optJSONObject(index) ?: continue
        val fields = entry.optJSONObject("fields") ?: continue
        if (fields.optString("source_url") != url || fields.optString("name_source") != "product_page") continue
        val date = runCatching { LocalDate.parse(fields.optString("source_date")) }.getOrNull() ?: continue
        if (date > today || date < today.minusDays(PRODUCT_CACHE_DAYS)) continue
        val name = entry.optString("name").takeIf { it.isNotBlank() && it.length <= 120 } ?: continue
        val values = mutableMapOf("source_url" to url, "source_date" to date.toString(), "name_source" to "product_page")
        for (key in garmentPropertyKeys) {
            val value = fields.opt(key) as? String ?: continue
            val source = fields.optString("${key}_source")
            val eligible = source == "product_page" || source == "description" && key in setOf("category_hint", "subcategory", "closure", "model")
            if (value.isNotBlank() && value.length <= 500 && eligible &&
                (key != "category_hint" || ClothingCategory.entries.any { it.name == value })) {
                values[key] = value
                values["${key}_source"] = source
            }
        }
        return WardrobeDraft(name, 1, catalog.items.firstOrNull { it.name.equals(name, ignoreCase = true) }, values)
    }
    return null
}
