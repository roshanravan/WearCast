package com.wearcast.app

import android.content.SharedPreferences
import org.json.JSONObject

data class GarmentStyle(
    val slots: Set<String>, val affinity: String, val styles: Set<String>, val context: String,
    val weight: String, val seasons: Set<String>, val aliases: Set<String>, val possibleMaterials: Set<String>
)

internal fun JSONObject.garmentStyle(): GarmentStyle {
    fun tags(key: String) = getJSONArray(key).let { a -> (0 until a.length()).map(a::getString).toSet() }
    return GarmentStyle(tags("slots"), getString("affinity"), tags("styles"), getString("context"),
        getString("weight"), tags("season"), tags("aliases"), tags("material_hints"))
}

private val separators = Regex("[^\\p{L}\\p{N}]+")
private fun String.normal() = " " + lowercase().replace(separators, " ").trim() + " "

internal fun ClothingCatalog.identify(text: String): CatalogItem? {
    items.firstOrNull { it.name.equals(text, true) }?.let { return it }
    val input = text.normal()
    // Only expand partial matches for ordinary clothing, never for protective equipment.
    val matches = items.filter { it.style != null && it.uses.isEmpty() && it.role == EquipmentRole.COMFORT }
        .mapNotNull { item ->
            (item.style!!.aliases + item.name).map { it.normal() }
                .filter { it in input && it.length > 5 }.maxOfOrNull { it.length }?.let { item to it }
        }
    val best = matches.maxOfOrNull { it.second }
    return matches.singleOrNull { it.second == best }?.first
}

internal val occasions = mapOf("everyday" to "casual", "office" to "business_casual", "formal" to "formal",
    "evening" to "evening", "active" to "athletic", "beach" to "resort_beach", "outdoors" to "outdoor",
    "travel" to "smart_casual", "lounge" to "loungewear")
internal val regions = listOf("neckline","shoulders","upper_arms","forearms","midriff","upper_back",
    "lower_back","pelvis","upper_thighs","lower_thighs","knees","calves","ankles","feet","head_hair")
internal fun SharedPreferences.personalStyle(id: String = WardrobeStore.DEFAULT_PROFILE) =
    getString("style1.$id", null).orEmpty().split(',').filter { it.matches(Regex("[a-z0-9_-]{1,120}")) }.toSet()

internal fun Set<String>.withWardrobe(items: List<WardrobeItem>?): Set<String> {
    if (isEmpty()) return this
    return this + items.orEmpty().filter { it.availability == GarmentAvailability.READY }.flatMap { garment ->
        val id = garment.catalogId ?: return@flatMap emptyList()
        buildList {
            add("ready-$id")
            if (garment.favorite) add("favorite-$id")
            for (field in listOf("material","fit")) if (garment.fields[field+"_source"] == "user") {
                garment.fields[field]?.normal()?.trim()?.split(" ")?.forEach { add("known-$it-$id") }
            }
        }
    }
}

private val torso = setOf("shoulders","midriff","upper_back","lower_back")
private val arms = setOf("upper_arms","forearms")
private val thighs = setOf("pelvis","upper_thighs","lower_thighs")
private val legs = thighs + setOf("knees","calves")
private val full = torso + arms + legs

// Positive cut evidence only. Unknown and partial regions never satisfy strict choices.
private fun CatalogItem.covered(): Set<String> = buildSet {
    if ("long-sleeve" in id && "crop" !in id) addAll(torso + arms)
    if ("short-sleeve" in id || "crew-neck-t-shirt" in id) addAll(torso)
    if ("high-neck" in id || "turtleneck" in id) add("neckline")
    if (id in setOf("style-loose-sun-tunic","style-summer-dress","style-lightweight-turtleneck")) addAll(torso + arms)
    if (id in setOf("style-summer-slacks","style-linen-trousers","style-dress-trousers","style-chinos",
            "style-lightweight-chinos","style-summer-dress","style-long-sleeve-maxi-dress")) addAll(legs)
    if ("knee-length" in id) addAll(thighs)
    if ("sneakers" in id || "oxford-shoes" in id || "closed-toe" in id) add("feet")
}

internal fun ClothingCatalog.personalize(base: Outfit, request: ActivityRequest, comfort: Double?, unsafe: Boolean): Outfit {
    val p = request.style
    if (p.isEmpty()) return base
    val strict = regions.filter { "keep-$it" in p }.toSet()
    val preset = when {
        "full" in p -> full
        "modest" in p -> torso + thighs
        "minimal" in p || "light" in p -> emptySet()
        else -> torso
    }
    val prefer = (preset.filterNot { "expose-$it" in p } + regions.filter { "prefer-$it" in p }).toSet()
    fun fallback(reason: String): Outfit {
        val warning = if (strict.isEmpty()) reason else
            "$reason Coverage unconfirmed. Keep protective layers and check cuts and overlaps before dressing."
        return base.copy(advice = base.advice + warning)
    }
    if ((request.profile != ActivityProfile.EVERYDAY && request.profile != ActivityProfile.LEISURE &&
            !(request.profile == ActivityProfile.WALKING && request.variant == "Casual")) || unsafe || comfort == null || comfort < 15)
        return fallback("Weather and activity requirements take priority over style.")
    val hot = comfort >= 26
    val office = "occasion-office" in p || p.none { it.startsWith("occasion-") } && "style_business_casual" in p
    val evening = "occasion-evening" in p || p.none { it.startsWith("occasion-") } && "style_evening" in p
    val minimal = "minimal" in p
    val light = "light" in p
    val override = occasions.entries.firstOrNull { "occasion-${it.key}" in p }?.value
    val choices = items.filter { item ->
        val s = item.style ?: return@filter false
        (item.id.startsWith("style-") || item.id in setOf("shorts","everyday-trousers","long-sleeve-shirt","breathable-everyday-shirt")) &&
            (minimal || "include-${item.id}" in p || listOf("micro","mini-","crop-","short-shorts","bandeau","bustier").none { it in item.id }) &&
            (minimal || light || "include-${item.id}" in p || listOf("halter","open-back","strapless","off-shoulder","camisole","strappy").none { it in item.id }) &&
            s.context == "everyday" && "avoid-${item.id}" !in p &&
            s.weight !in setOf("heavy","medium_heavy") && (if (hot) "summer" else "spring") in s.seasons &&
            (!hot || s.weight != "medium" || "feet" in s.slots) &&
            (comfort >= 21 || listOf("mini","shorts","crop","tank","sleeveless","strapless","sandal","halter","romper").none { it in item.id })
    }
    val scores = choices.associateWith { item ->
        val s = item.style!!
        val id = item.id
        val coverage = item.covered()
        var score = coverage.intersect(prefer).size * 8 + coverage.intersect(strict).size * 1000
        if ("include-$id" in p) score += 150
        if (office && id in setOf("style-chinos","style-oxford-button-down","style-short-sleeve-blouse","style-lightweight-chinos","style-oxford-shoes")) score += 20
        if (evening && "women" in p && id in setOf("style-cocktail-dress","style-evening-gown")) score += 52
        if (minimal && hot && id in setOf("style-crop-top","style-short-shorts")) score += 16
        if (light && hot && id in setOf("style-tank-top","style-linen-shorts")) score += 15
        if ("natural" in p && listOf("linen","cotton","wool","silk","merino").any { "known-$it-$id" in p }) score += 10
        if ("vegan" in p && "known-vegan-$id" in p) score += 12
        if ("vegan" in p && listOf("leather","silk","wool","merino").any { it in id || "known-$it-$id" in p }) score -= 100
        if ("ready-$id" in p) score += 12
        if ("favorite-$id" in p) score += 5
        if (s.affinity in p) score += 8 else if (s.affinity == "all" && "any_clothing" !in p) score += 4
        if (s.styles.any { if (override != null) it == override else "style_$it" in p }) score += 14
        if (hot && s.weight == "light") score += 6
        if (hot && "full" in p && ("loose" in item.name.lowercase() || "relaxed" in item.name.lowercase())) score += 12
        if (hot && ("minimal" in p || "light" in p) && listOf("shorts","tank","sleeveless").any { it in id }) score += 12
        if (hot && !minimal && !light && "full" !in p && "modest" !in p && !office && "shorts" in id) score += 8
        for (tag in p) {
            val word = tag.substringAfter('-')
            val known = "known-$word-$id" in p
            if (tag.startsWith("fit-") && (known || word in item.name.lowercase())) score += 9
            if (tag.startsWith("fabric-") && (known || word in id)) score += 10
            if (tag.startsWith("skip-") && (known || word in id)) score -= 90
            if (tag.startsWith("shoe-") && word in id) score += 24
        }
        score
    }
    fun best(slots: Set<String>) = choices.filter { it.style!!.slots == slots }
        .sortedWith(compareByDescending<CatalogItem> { scores.getValue(it) }.thenBy { it.id }).firstOrNull()
    val top = best(setOf("upper_primary")) ?: return fallback("No matching top.")
    val bottom = best(setOf("lower_primary")) ?: return fallback("No matching bottom.")
    val suit = best(setOf("upper_primary","lower_primary"))
    val separates = listOf(top,bottom)
    val primary = if (suit != null && scores.getValue(suit) >= separates.sumOf { scores.getValue(it) } -
        minOf(10, scores.getValue(bottom)) && ("women" in p || "any_clothing" in p || "include-${suit.id}" in p || "ready-${suit.id}" in p))
        listOf(suit) else separates
    val shoes = choices.filter { it.style!!.slots == setOf("feet") &&
        listOf("sneakers","dress-flats","oxford-shoes","derby-shoes","loafers","flat-sandals","closed-toe").any(it.id::contains) &&
        ("sandal" !in it.id || hot && "shoe-sandals" in p && request.duration.toMinutes() < 120) }
        .sortedWith(compareByDescending<CatalogItem> { scores.getValue(it) }.thenBy { it.id }).firstOrNull()
    val selected = primary + base.items.filterNot { it.category in setOf(ClothingCategory.BASE, ClothingCategory.LOWER) }
        .map { if (it.id in setOf("comfortable-walking-shoes","comfortable-casual-shoes") && shoes != null) shoes else it }
    if (!selected.flatMap { it.covered() }.containsAll(strict)) return fallback("No confirmed coverage match.")
    return Outfit(selected, base.advice + buildList {
        add(when {
            !selected.flatMap { it.covered() }.containsAll(prefer) -> "Partial match. Check the hem, sleeves and coverage before dressing."
            "full" in p -> "Long sleeves and full-length lower coverage match your preference."
            override != null -> "Selected for this occasion. Check fabric, cut and coverage."
            else -> "Matched your clothing preferences. Check fabric, cut and coverage."
        })
        if ("vegan" in p || "natural" in p) add("Verify fiber content and trims before use.")
        if ("ac" in p || "layers" in p) add("Carry a removable light layer for cool interiors.")
        if ("rain_ready" in p) add("Pack a rain shell for changing conditions.")
    })
}
