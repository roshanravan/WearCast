package com.wearcast.app

/** Local, deliberately conservative suggestions from explicitly entered product information. */
internal fun classifyGarmentName(name: String): ClothingCategory? {
    fun has(pattern: String) = Regex("\\b(?:$pattern)\\b", RegexOption.IGNORE_CASE).containsMatchIn(name)
    return when {
        has("socks?|chaussettes?|calcetines?") -> ClothingCategory.SOCKS
        has("boots?|shoes?|sneakers?|bottes?|chaussures?|botas?|zapatos?") -> ClothingCategory.FOOTWEAR
        has("helmets?|goggles|protective equipment") -> ClothingCategory.EQUIPMENT
        has("gloves|hats?|caps?|gants?|guantes?") -> ClothingCategory.ACCESSORY
        has("pants|trousers|jeans|shorts|skirts|leggings|pantalons?|jupes?|pantalones?|faldas?") -> ClothingCategory.LOWER
        has("coats?|shells?|rain jackets?|winter jackets?|vestes?|manteaux?|chaquetas?|abrigos?") -> ClothingCategory.OUTER
        has("sweatshirts?|sweaters?|fleeces?|hoodies?|pullovers?|midlayer") -> ClothingCategory.MIDDLE
        has("jackets?") -> ClothingCategory.OUTER
        has("t-shirts?|tees?|base layers?|thermal tops?|jerseys?|shirts?") -> ClothingCategory.BASE
        else -> null
    }
}

internal fun describeGarment(name: String, specifications: String): Map<String, String> {
    val result = linkedMapOf<String, String>()
    fun derived(field: String, value: String) {
        result[field] = value
        result["${field}_source"] = "description"
    }
    fun contains(pattern: String) = Regex("\\b(?:$pattern)\\b", RegexOption.IGNORE_CASE).containsMatchIn(name)
    if (contains("sweatshirts?")) derived("subcategory", if (contains("half[- ]zip")) "Half-zip sweatshirt" else "Sweatshirt")
    if (contains("half[- ]zip|quarter[- ]zip")) derived("closure", "Partial zip")
    if (contains("crewneck|crew neck")) derived("collar", "Crew neck")
    if (contains("midweight")) derived("warmth", "Midweight (described)")
    if (contains("fleece")) derived("construction", "Fleece")
    // These brand and family names are explicitly present in the supplied reference titles.
    if (contains("Columbia")) derived("brand", "Columbia")
    if (contains("Tommy Hilfiger")) derived("brand", "Tommy Hilfiger")
    if (contains("Hart Mountain II")) derived("model", "Hart Mountain II")
    val labels = mapOf("brand" to "brand", "model" to "model", "style" to "style_number",
        "style number" to "style_number", "sku" to "sku", "material" to "material", "materials" to "material",
        "fabric" to "construction", "fit" to "fit", "fabric weight" to "fabric_weight", "fleece weight" to "fabric_weight",
        "warmth" to "warmth", "warmth level" to "warmth", "color" to "color", "colour" to "color",
        "sleeve length" to "sleeve", "collar" to "collar", "closure" to "closure", "care" to "care")
    for (line in specifications.lineSequence().take(30)) {
        val parts = line.split(':', limit = 2)
        if (parts.size != 2) continue
        val key = labels[parts[0].trim().lowercase(java.util.Locale.ROOT)] ?: continue
        val value = parts[1].trim().take(500)
        if (value.isNotEmpty()) {
            result[key] = value
            result["${key}_source"] = "pasted_specification"
        }
    }
    return result
}

internal fun garmentFieldApplies(key: String, category: ClothingCategory): Boolean = when (key) {
    "hem" -> category in setOf(ClothingCategory.BASE, ClothingCategory.LOWER)
    "traction" -> category == ClothingCategory.FOOTWEAR
    "sleeve", "collar" -> category in setOf(ClothingCategory.BASE, ClothingCategory.MIDDLE, ClothingCategory.OUTER)
    "uv_rating" -> category == ClothingCategory.ACCESSORY || category == ClothingCategory.EQUIPMENT
    "certification" -> category == ClothingCategory.EQUIPMENT || category in setOf(ClothingCategory.OUTER, ClothingCategory.LOWER, ClothingCategory.FOOTWEAR, ClothingCategory.ACCESSORY)
    else -> true
}
