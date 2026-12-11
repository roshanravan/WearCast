package com.wearcast.app

import java.util.Locale

internal data class WardrobeDraft(
    val name: String, val quantity: Int, val template: CatalogItem?,
    val fields: Map<String, String> = mapOf("name_source" to "description"),
    val ambiguousFields: Set<String> = emptySet()
) {
    fun proposedCategory(): ClothingCategory = template?.category ?: when {
        Regex("""\b(socks?|chaussettes?|calcetines?)\b""", RegexOption.IGNORE_CASE).containsMatchIn(name) -> ClothingCategory.SOCKS
        Regex("""\b(boots?|shoes?|sneakers?|bottes?|chaussures?|botas?|zapatos?)\b""", RegexOption.IGNORE_CASE).containsMatchIn(name) -> ClothingCategory.FOOTWEAR
        Regex("""\b(jackets?|coats?|shells?|vestes?|manteaux?|chaquetas?|abrigos?)\b""", RegexOption.IGNORE_CASE).containsMatchIn(name) -> ClothingCategory.OUTER
        Regex("""\b(sweaters?|fleeces?|hoodies?)\b""", RegexOption.IGNORE_CASE).containsMatchIn(name) -> ClothingCategory.MIDDLE
        Regex("""\b(pants|trousers|jeans|shorts|skirts|leggings|pantalons?|jupes?|pantalones?|faldas?)\b""", RegexOption.IGNORE_CASE).containsMatchIn(name) -> ClothingCategory.LOWER
        Regex("""\b(helmets?|goggles)\b""", RegexOption.IGNORE_CASE).containsMatchIn(name) -> ClothingCategory.EQUIPMENT
        Regex("""\b(gloves|hats?|caps?|gants?|guantes?)\b""", RegexOption.IGNORE_CASE).containsMatchIn(name) -> ClothingCategory.ACCESSORY
        else -> ClothingCategory.BASE
    }
}

private val reviewAttributes = listOf("brand", "model", "size", "material", "color", "care")

internal data class WardrobeReviewMatch(val index: Int, val differences: List<String>)

internal fun wardrobeReviewMatches(drafts: List<WardrobeDraft>, index: Int): List<WardrobeReviewMatch> {
    val current = drafts[index]
    val currentCode = current.fields["barcode"]?.let(::canonicalProductCode)
    return drafts.mapIndexedNotNull { otherIndex, other ->
        if (index == otherIndex) return@mapIndexedNotNull null
        val otherCode = other.fields["barcode"]?.let(::canonicalProductCode)
        val sameProduct = if (currentCode != null && otherCode != null) currentCode == otherCode
        else current.name != "Unidentified garment" && current.name.equals(other.name, ignoreCase = true) &&
            current.proposedCategory() == other.proposedCategory()
        if (!sameProduct) return@mapIndexedNotNull null
        val differences = reviewAttributes.filter { key ->
            val left = current.fields[key]?.trim()
            val right = other.fields[key]?.trim()
            !left.isNullOrBlank() && !right.isNullOrBlank() && !left.equals(right, ignoreCase = true)
        }
        WardrobeReviewMatch(otherIndex, differences + if (current.quantity == other.quantity) emptyList() else listOf("quantity"))
    }
}

internal fun wardrobeDrafts(description: String, catalog: ClothingCatalog): List<WardrobeDraft> {
    val separators = Regex("""[\n;,]+|\s+and\s+""", RegexOption.IGNORE_CASE)
    val salutation = Regex("""^(?:please\s+)?(?:add\s+)?(?:my\s+)?""", RegexOption.IGNORE_CASE)
    val amount = Regex("""^([0-9]{1,2}|a|an|one|two|three|four|five)\s+(?:pairs?\s+of\s+)?""", RegexOption.IGNORE_CASE)
    val numberWords = mapOf("a" to 1, "an" to 1, "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5)
    val templates = catalog.items.sortedByDescending { it.name.length }
    return description.take(2000).split(separators).take(20).mapNotNull { fragment ->
        val raw = fragment.trim().replaceFirst(salutation, "").trimEnd('.', '!', '?')
        val prefix = amount.find(raw)
        val count = prefix?.groupValues?.get(1)?.lowercase(Locale.ROOT)
        val quantity = ((count?.toIntOrNull() ?: numberWords[count]) ?: 1).coerceIn(1, 99)
        val name = raw.removePrefix(prefix?.value.orEmpty()).trim().take(120)
        if (name.isEmpty()) null
        else WardrobeDraft(name.replaceFirstChar { it.titlecase(Locale.ROOT) }, quantity,
            templates.firstOrNull { it.name.equals(name, ignoreCase = true) })
    }
}
