package com.wearcast.app

import java.util.Locale

internal data class WardrobeDraft(val name: String, val quantity: Int, val template: CatalogItem?)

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
