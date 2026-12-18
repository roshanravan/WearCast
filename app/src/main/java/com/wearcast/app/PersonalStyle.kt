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
    val input = text.normal()
    val exact = items.filter { it.name.normal() == input || it.style?.aliases?.any { alias -> alias.normal() == input } == true }
    // Exact ambiguous names remain generic ordinary choices only when there is exactly one.
    // Protective classification still requires its own explicit context and confirmation.
    if (exact.isNotEmpty()) return exact.singleOrNull { !it.id.startsWith("moto-") } ?: exact.singleOrNull()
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
private val preferenceToken = Regex("[a-z0-9_-]{1,120}")
internal fun decodeStyle(raw: String): Set<String> = raw.split(',').filter {
    preferenceToken.matches(it) && it.substringBefore('-') !in setOf("ready","favorite","known","occasion","confirmed","unknown","actualcolor","actualfeature","mood")
}.toSet()

internal fun SharedPreferences.personalStyle(id: String = WardrobeStore.DEFAULT_PROFILE) =
    decodeStyle(getString("style1.$id", null).orEmpty())

internal fun Set<String>.withWardrobe(items: List<WardrobeItem>?, reference: StyleReference = StyleReference()): Set<String> {
    if (isEmpty()) return this
    return this + items.orEmpty().filter { it.availability == GarmentAvailability.READY }.sortedWith(compareByDescending<WardrobeItem> { it.favorite }.thenBy { it.name })
        .distinctBy { it.catalogId }.flatMap { garment ->
        val id = garment.catalogId ?: return@flatMap emptyList()
        buildList {
            add("ready-$id")
            if (garment.favorite) add("favorite-$id")
            if (garment.fields["color_source"] == "user") {
                garment.fields["color"]?.let(reference::colorFamily)?.let { add("actualcolor-$it-$id") }
            }
            garment.confirmedConvenience().forEach { add("actualfeature-$it-$id") }
            if (garment.fields["sleeve_source"] == "user") {
                val sleeve = garment.fields["sleeve"]?.lowercase()
                if (sleeve in setOf("long","long sleeve","long sleeves","full length")) add("confirmed-arms-$id")
                else add("unknown-arms-$id")
            }
            if (garment.fields["hem_source"] == "user") {
                if (garment.fields["hem"]?.lowercase() in setOf("full length","full-length","floor","ankle")) add("confirmed-legs-$id")
                else add("unknown-legs-$id")
            }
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
private fun CatalogItem.covered(p: Set<String>): Set<String> = buildSet {
    addAll(refinement.coveredRegions)
    if ("confirmed-arms-$id" in p) addAll(arms)
    if ("unknown-arms-$id" in p) removeAll(arms)
    if ("confirmed-legs-$id" in p && style?.slots?.contains("lower_primary") == true) addAll(legs)
    if ("unknown-legs-$id" in p) removeAll(legs)
}

internal fun ClothingCatalog.personalize(base: Outfit, request: ActivityRequest, comfort: Double?, unsafe: Boolean, coldContext: Boolean = false): Outfit {
    val p = request.style
    val transientFlags = setOf("aesthetic", "mood", "intensity", "prefercolor", "avoidcolor", "palette", "convenience",
        "actualcolor", "actualfeature", "ready", "favorite", "known", "confirmed", "unknown")
    val hasLegacyOrStrictPreference = p.any { it.substringBefore('-') !in transientFlags }
    val hasVisualPreference = "intensity-zero" !in p && p.any { it.startsWith("aesthetic-") || it.startsWith("mood-") }
    val hasConfirmedPreference = p.any { tag ->
        val value = tag.substringAfter('-')
        when (tag.substringBefore('-')) {
            "prefercolor", "avoidcolor" -> p.any { it.startsWith("actualcolor-$value-") }
            "palette" -> styleReference.palettes[value].orEmpty().any { color -> p.any { it.startsWith("actualcolor-$color-") } }
            "convenience" -> p.any { it.startsWith("actualfeature-${value.removePrefix("avoid_")}-") }
            else -> false
        }
    }
    if (!hasLegacyOrStrictPreference && !hasVisualPreference && !hasConfirmedPreference) return base
    val strict = regions.filter { "keep-$it" in p }.toSet()
    val preset = when {
        "full" in p -> full
        "modest" in p -> torso + thighs
        "minimal" in p || "light" in p -> emptySet()
        else -> torso
    }
    val prefer = (preset.filterNot { "expose-$it" in p } + regions.filter { "prefer-$it" in p }).toSet()
    fun preferenceAdvice(): List<String> = buildList {
        if ("fewer" in p) add("Keep required layers. Choose a single removable warm layer where practical.")
        if ("vegan" in p || "natural" in p) add("Verify fiber content and trims before use.")
        if ("ac" in p || "layers" in p) add("Carry a removable light layer for cool interiors.")
        if ("rain_ready" in p) add("Pack a rain shell for changing conditions.")
    }
    fun fallback(reason: String): Outfit {
        val warning = if (strict.isEmpty()) reason else
            "$reason Coverage unconfirmed. Keep protective layers and check cuts and overlaps before dressing."
        return base.copy(advice = base.advice + warning + preferenceAdvice() + listOfNotNull(base.items.fitCompatibilityAdvice(p)))
    }
    if ((request.profile != ActivityProfile.EVERYDAY && request.profile != ActivityProfile.LEISURE &&
            !(request.profile == ActivityProfile.WALKING && request.variant == "Casual")) || unsafe || comfort == null)
        return fallback("Weather and activity requirements take priority over style.")
    val hot = comfort >= 26
    val office = "occasion-office" in p || p.none { it.startsWith("occasion-") } && "style_business_casual" in p
    val evening = "occasion-evening" in p || p.none { it.startsWith("occasion-") } && "style_evening" in p
    val minimal = "minimal" in p
    val light = "light" in p
    val override = occasions.entries.firstOrNull { "occasion-${it.key}" in p }?.value
    val cold = coldContext || comfort < 15
    val choices = if (cold) emptyList() else items.filter { item ->
        val s = item.style ?: return@filter false
        (item.id.startsWith("style-") || item.id in setOf("shorts","everyday-trousers","long-sleeve-shirt","breathable-everyday-shirt")) &&
            (minimal || "include-${item.id}" in p || listOf("micro","mini-","crop-","short-shorts","bandeau","bustier").none { it in item.id }) &&
            (minimal || light || "include-${item.id}" in p || listOf("halter","open-back","strapless","off-shoulder","camisole","strappy").none { it in item.id }) &&
            s.context == "everyday" && "avoid-${item.id}" !in p &&
            item.presentationEligible(p) && !item.confirmedPreferenceConflict(p) &&
            s.slots.none { it in setOf("upper_overlay", "component_set", "lower_underlayer", "upper_underlayer") } &&
            s.weight !in setOf("heavy","medium_heavy") && (if (hot) "summer" else "spring") in s.seasons &&
            (!hot || s.weight != "medium" || "feet" in s.slots) &&
            (comfort >= 21 || listOf("mini","shorts","crop","tank","sleeveless","strapless","sandal","halter","romper").none { it in item.id })
    }
    val attributes = p.filter { it.substringBefore('-') in setOf("fit","fabric","skip","shoe") }
    fun score(item: CatalogItem): Int {
        val s = item.style!!
        val id = item.id
        val coverage = item.covered(p)
        var score = coverage.intersect(prefer).size * 8 + coverage.intersect(strict).size * 1000
        if ("include-$id" in p) score += 150
        if (id == "style-lightweight-turtleneck" && "neckline" in prefer) score += 5
        if (id == "style-walking-sneakers" && request.duration.toMinutes() >= 120) score += 50
        if (s.slots == setOf("feet") && "sneakers" in id && !office && !evening) score += 7
        if (id == "style-crew-neck-t-shirt" && !office && !evening) score += 3
        if (id == "style-chinos" && !hot) score += 2
        if (id == "style-linen-shorts" && hot) score += 2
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
        score += s.styles.count { if (override != null) it == override else "style_$it" in p } * 14
        if (hot && s.weight == "light") score += 6
        if (hot && "full" in p && ("loose" in item.name.lowercase() || "relaxed" in item.name.lowercase())) score += 12
        if (hot && ("minimal" in p || "light" in p) && listOf("shorts","tank","sleeveless").any { it in id }) score += 12
        if (hot && !minimal && !light && "full" !in p && "modest" !in p && !office && "shorts" in id) score += 8
        for (tag in attributes) {
            val word = tag.substringAfter('-')
            val known = "known-$word-$id" in p
            if (tag.startsWith("fit-") && (known || word in item.name.lowercase())) score += 9
            if (tag.startsWith("fabric-") && known) score += 10
            if (tag.startsWith("skip-") && known) score -= 90
            if (tag.startsWith("shoe-") && item.matchesShoePreference(word)) score += 24
        }
        return score + item.styleBonus(p, styleReference)
    }
    if (cold) {
        // Required insulation, shells, thermal underwear and activity equipment remain unchanged.
        // Only reviewed ordinary full-coverage counterparts may compete for the primary slot.
        val selected = base.items.map { required ->
            val alternatives = items.filter { candidate ->
                candidate.isOrdinaryColdEquivalent(required, p) && candidate.presentationEligible(p) &&
                    "avoid-${candidate.id}" !in p && !candidate.confirmedPreferenceConflict(p)
            }
            if (alternatives.isEmpty()) required else {
                val eligible = alternatives + listOf(required).filter { "avoid-${it.id}" !in p &&
                    it.presentationEligible(p) && !it.confirmedPreferenceConflict(p) }
                eligible.sortedWith(compareByDescending<CatalogItem> { score(it) }.thenBy { if (it.id == required.id) 0 else 1 }.thenBy { it.id }).firstOrNull() ?: required
            }
        }
        val changed = selected.map { it.id } != base.items.map { it.id }
        val coverage = selected.flatMap { it.covered(p) }.toSet()
        return base.copy(items = selected, advice = base.advice + buildList {
            add(if (changed) "Personalized ordinary clothing within reviewed seasonal cuts. Required insulation and weather protection retained. Check actual garment warmth and fit."
                else "Weather and activity requirements take priority over style. No preferred verified equivalent selected.")
            if (!coverage.containsAll(strict)) add("Coverage unconfirmed. Keep protective layers and check cuts and overlaps before dressing.")
            addAll(preferenceAdvice())
            selected.fitCompatibilityAdvice(p)?.let(::add)
        })
    }
    val scores = choices.associateWith(::score)
    fun best(slots: Set<String>) = choices.filter { it.style!!.slots == slots }
        .sortedWith(compareByDescending<CatalogItem> { scores.getValue(it) }.thenBy { it.id }).firstOrNull()
    val top = best(setOf("upper_primary")) ?: return fallback("No eligible matching top. Weather-safe baseline retained.")
    val bottom = best(setOf("lower_primary")) ?: return fallback("No eligible matching bottom. Weather-safe baseline retained.")
    val suit = best(setOf("upper_primary","lower_primary"))
    val separates = listOf(top,bottom)
    val primary = if (suit != null && scores.getValue(suit) >= separates.sumOf { scores.getValue(it) } -
        minOf(10, scores.getValue(bottom)))
        listOf(suit) else separates
    val shoes = choices.filter { it.style!!.slots == setOf("feet") &&
        listOf("sneakers","dress-flats","oxford-shoes","derby-shoes","loafers","flat-sandals","closed-toe").any(it.id::contains) &&
        ("sandal" !in it.id || hot && "shoe-sandals" in p && request.duration.toMinutes() < 120) }
        .sortedWith(compareByDescending<CatalogItem> { scores.getValue(it) }.thenBy { it.id }).firstOrNull()
    val supplementary = buildList {
        if (("head_hair" in prefer || "head_hair" in strict) && "avoid-style-headscarf" !in p)
            add(item("style-headscarf"))
        if (("ankles" in prefer || "ankles" in strict) && "avoid-style-crew-socks" !in p &&
            shoes?.id?.contains("sandal") != true && base.items.none { it.category == ClothingCategory.SOCKS })
            add(item("style-crew-socks"))
    }
    val selected = primary + supplementary + base.items.filterNot { it.category in setOf(ClothingCategory.BASE, ClothingCategory.LOWER) }
        .map { if (it.id in setOf("comfortable-walking-shoes","comfortable-casual-shoes") && shoes != null) shoes else it }
    if (!selected.flatMap { it.covered(p) }.containsAll(strict)) return fallback("No confirmed coverage match.")
    return Outfit(selected, base.advice + buildList {
        add(when {
            !selected.flatMap { it.covered(p) }.containsAll(prefer) -> "Partial match. Check the hem, sleeves and coverage before dressing."
            "full" in p -> "Long sleeves and full-length lower coverage match your preference."
            override != null -> "Selected for this occasion. Check fabric, cut and coverage."
            else -> "Matched your clothing preferences. Check fabric, cut and coverage."
        })
        selected.fitCompatibilityAdvice(p)?.let(::add)
        if (supplementary.any { it.id == "style-headscarf" }) add("Check hair coverage and secure loose ends.")
        addAll(preferenceAdvice())
        val aesthetic = p.filter { it.startsWith("aesthetic-") }.map { it.substringAfter('-') }.toSet()
        if (aesthetic.isNotEmpty() && "intensity-zero" !in p && selected.none { it.refinement.aesthetics.any(aesthetic::contains) })
            add("No confirmed eligible aesthetic match. Weather-appropriate clothing retained.")
        if (p.any { it.startsWith("prefercolor-") || it.startsWith("palette-") || it.startsWith("convenience-") })
            add("Color and convenience preferences use documented owned garment details where available.")
    })
}


private fun CatalogItem.isOrdinaryColdEquivalent(required: CatalogItem, p: Set<String>): Boolean {
    val original = required.style ?: return false
    val candidate = style ?: return false
    if (required.id !in refinement.ordinaryColdEquivalents || required.role != EquipmentRole.COMFORT || role != EquipmentRole.COMFORT ||
        category != required.category || uses.isNotEmpty() || original.context != "everyday" || candidate.context != "everyday" ||
        candidate.slots != original.slots || candidate.slots !in setOf(setOf("upper_primary"), setOf("lower_primary")) ||
        candidate.weight != original.weight || !candidate.seasons.containsAll(original.seasons)) return false
    // Layering is already checked via semantic slots. All other functional properties
    // must match and neither garment may claim insulation/protection/weather performance.
    val functional = required.properties.filterKeys { it != "layering" }
    if (functional.values.any { it != null } || properties.filterKeys { it != "layering" } != functional) return false
    val requiredCoverage = if (category == ClothingCategory.BASE) torso + arms else legs
    return covered(p).containsAll(requiredCoverage) && covered(p).containsAll(required.covered(p))
}

private fun CatalogItem.matchesShoePreference(preference: String): Boolean = when (preference) {
    "closed" -> listOf("sneakers", "oxford-shoes", "derby-shoes", "loafers", "closed-toe", "boots").any(id::contains)
    "dress" -> listOf("dress-flats", "oxford-shoes", "derby-shoes", "loafers").any(id::contains)
    "flats" -> "flats" in id || "flat-sandals" in id
    else -> preference in id
}
