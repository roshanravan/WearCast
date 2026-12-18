package com.wearcast.app

import org.json.JSONObject
import kotlin.math.roundToInt
import java.util.Locale

/** Catalog reference metadata is descriptive. It never establishes weather equivalence. */
data class ClothingRefinement(val family: String = "", val slots: Set<String> = emptySet(),
    val aesthetics: Set<String> = emptySet(), val guidance: List<String> = emptyList(), val coveredRegions: Set<String> = emptySet(),
    val displayNames: Map<String, String> = emptyMap(), val ordinaryColdEquivalents: Set<String> = emptySet())

data class StyleConcept(val id: String, val label: String, val aliases: String = "")
data class FabricReference(val label: String, val kind: String, val tendency: String, val limit: String)
data class StyleReference(val aesthetics: List<StyleConcept> = emptyList(), val colors: Map<String, Set<String>> = emptyMap(),
    val palettes: Map<String, Set<String>> = emptyMap(), val fabrics: List<FabricReference> = emptyList())

private fun JSONObject.strings(key: String): List<String> = optJSONArray(key)?.let { array ->
    (0 until array.length()).map(array::getString)
}.orEmpty()
private fun JSONObject.objects(key: String): List<JSONObject> = optJSONArray(key)?.let { array ->
    (0 until array.length()).map(array::getJSONObject)
}.orEmpty()
internal fun JSONObject.clothingRefinement() = ClothingRefinement(optString("family"), strings("slots").toSet(),
    strings("aesthetics").toSet(), strings("guidance"), strings("covered_regions").toSet(),
    optJSONObject("display_names")?.let { names -> names.keys().asSequence().associateWith(names::getString) }.orEmpty(),
    strings("ordinary_cold_equivalents").toSet())
internal fun JSONObject.styleReference() = StyleReference(
    objects("aesthetics").map { StyleConcept(it.getString("id"), it.getString("label"), it.optString("aliases")) },
    objects("colors").associate { it.getString("id") to it.getString("aliases").split(';').map(String::trim).toSet() },
    objects("palettes").associate { it.getString("id") to it.strings("member_ids").toSet() },
    objects("fabrics").map { FabricReference(it.getString("label"), it.getString("kind"), it.getString("educational_tendency"), it.getString("never_infer")) })

internal val moodLooks = linkedMapOf(
    "confident" to setOf("business_formal", "classic"), "sexy_bold" to setOf("glam", "rocker_metalhead"),
    "dark" to setOf("goth", "dark_academia"), "intellectual" to setOf("nerd_geek", "dark_academia"),
    "relaxed" to setOf("athleisure", "bohemian"), "luxurious" to setOf("old_money", "glam"),
    "romantic" to setOf("romantic_aesthetic", "cottagecore"), "energetic" to setOf("sporty", "streetwear"),
    "cozy" to setOf("athleisure", "grunge"), "creative" to setOf("retro_vintage", "bohemian"),
    "rebellious" to setOf("punk", "grunge"), "sophisticated" to setOf("classic", "business_formal"),
    "playful" to setOf("y2k", "retro_vintage"), "understated" to setOf("minimalist", "old_money"),
    "adventurous" to setOf("gorpcore", "techwear"), "glamorous" to setOf("glam"))

internal val convenienceLabels = linkedMapOf("pockets" to "Pockets", "secure_pockets" to "Secure pockets",
    "quick_drying" to "Quick drying", "wrinkle_resistant" to "Wrinkle resistance", "machine_washable" to "Machine washable",
    "avoid_dry_clean_only" to "Avoid dry-clean-only", "avoid_delicate" to "Avoid delicate handling",
    "removable_layers" to "Easy-to-remove layers", "walk_friendly" to "Walking-friendly footwear",
    "travel_friendly" to "Travel-friendly clothing", "nonrestrictive" to "Relaxed fit")

private fun normalized(value: String) = value.lowercase(Locale.ROOT).trim().replace('-', ' ').replace(Regex("\\s+"), " ")
internal fun StyleReference.colorFamily(value: String): String? {
    val key = normalized(value)
    // These are ambiguous in everyday product labels without additional context.
    if (key in setOf("khaki", "tan", "mixed", "patterned")) return null
    return colors.entries.singleOrNull { (id, aliases) -> id !in setOf("unknown", "multicolor") &&
        (normalized(id.replace('_', ' ')) == key || aliases.any { normalized(it) == key }) }?.key
}

/** Only user-confirmed evidence participates; a possible fabric or an AI guess is neutral. */
internal fun WardrobeItem.confirmedConvenience(): Set<String> {
    fun value(key: String) = fields[key]?.takeIf { fields["${key}_source"] == "user" }?.let(::normalized)
    fun yes(key: String) = value(key) in setOf("yes", "true", "confirmed")
    return buildSet {
        if (yes("pockets") || value("pocket_closure") in setOf("zipper", "button", "zip")) add("pockets")
        if (value("pocket_closure") in setOf("zipper", "button", "zip")) add("secure_pockets")
        if (yes("quick_drying")) add("quick_drying")
        if (yes("wrinkle_resistant")) add("wrinkle_resistant")
        if (value("care") in setOf("machine washable", "machine wash")) add("machine_washable")
        if (value("care") == "dry clean only") add("dry_clean_only")
        if (yes("delicate")) add("delicate")
        if (value("closure") in setOf("zipper", "zip", "button", "buttons", "open front")) add("removable_layers")
        if (yes("walking_friendly")) add("walk_friendly")
        if (yes("quick_drying") || yes("wrinkle_resistant") || yes("packable")) add("travel_friendly")
        if (value("fit") in setOf("relaxed", "loose")) add("nonrestrictive")
        if (value("fit") in setOf("fitted", "slim", "close fit")) add("close_fit")
        if (value("bulk") == "bulky") add("bulky")
    }
}

internal fun CatalogItem.presentationEligible(p: Set<String>): Boolean {
    if ("strict_matching" !in p || "any_clothing" in p || "include-$id" in p) return true
    return style?.affinity == "all" || style?.affinity in p
}

internal fun CatalogItem.confirmedPreferenceConflict(p: Set<String>): Boolean =
    p.any { it.startsWith("avoidcolor-") && "actualcolor-${it.substringAfter('-')}-$id" in p } ||
        ("convenience-avoid_dry_clean_only" in p && "actualfeature-dry_clean_only-$id" in p) ||
        ("convenience-avoid_delicate" in p && "actualfeature-delicate-$id" in p)

internal fun CatalogItem.styleBonus(p: Set<String>, reference: StyleReference): Int {
    val strength = when { "intensity-zero" in p -> 0.0; "intensity-subtle" in p -> 0.5; "intensity-expressive" in p -> 1.0; else -> 0.75 }
    val requested = p.filter { it.startsWith("aesthetic-") }.map { it.substringAfter('-') }.toSet()
    val a = if (requested.isEmpty()) 0 else (8 * strength * refinement.aesthetics.intersect(requested).size / requested.size).roundToInt()
    val mood = p.firstOrNull { it.startsWith("mood-") }?.substringAfter('-')
    val m = if (moodLooks[mood]?.any(refinement.aesthetics::contains) == true) (4 * strength).roundToInt() else 0
    val color = reference.colors.keys.firstOrNull { "actualcolor-$it-$id" in p }
    val palette = p.firstOrNull { it.startsWith("palette-") }?.substringAfter('-')
    val c = if (color != null && ("prefercolor-$color" in p || color in reference.palettes[palette].orEmpty())) 3 else 0
    val convenience = convenienceLabels.keys.count { "convenience-$it" in p && "actualfeature-$it-$id" in p }.coerceAtMost(4)
    return a + m + c + convenience
}

enum class ClothingPresentation(val key: String) { NEUTRAL("neutral"), MEN("men"), WOMEN("women") }

internal fun Set<String>.clothingPresentation() = when {
    "men" in this && "women" !in this -> ClothingPresentation.MEN
    "women" in this && "men" !in this -> ClothingPresentation.WOMEN
    else -> ClothingPresentation.NEUTRAL
}

internal fun CatalogItem.clothingLabel(presentation: ClothingPresentation = ClothingPresentation.NEUTRAL): String =
    refinement.displayNames[presentation.key] ?: refinement.displayNames["neutral"] ?: name

internal fun CatalogItem.priorityLabel(): String = when {
    role == EquipmentRole.ESSENTIAL -> "Essential · activity equipment"
    role == EquipmentRole.CONDITIONAL -> when (properties["weather"]) {
        "cold" -> "Conditional · cold conditions"
        "wet" -> "Conditional · precipitation"
        "sun" -> "Conditional · sun exposure"
        "dark" -> "Conditional · low light"
        "insects" -> "Conditional · warm extended outing"
        else -> "Conditional · activity or forecast"
    }
    category in setOf(ClothingCategory.ACCESSORY, ClothingCategory.EQUIPMENT) -> "Optional · comfort or convenience"
    else -> "Recommended · selected layer"
}


/** Actual confirmed fit/bulk can identify a possible layering conflict, never remove required protection. */
internal fun List<CatalogItem>.fitCompatibilityAdvice(p: Set<String>): String? {
    val bulkyMiddle = any { it.category in setOf(ClothingCategory.BASE, ClothingCategory.MIDDLE) && "actualfeature-bulky-${it.id}" in p }
    val closeOuter = any { it.category == ClothingCategory.OUTER && "actualfeature-close_fit-${it.id}" in p }
    return if (bulkyMiddle && closeOuter) "Check that the confirmed close-fitting outer layer fits over the bulky inner layer and closes comfortably. Keep required weather protection." else null
}


internal data class VibeSelection(val aesthetic: String = "", val mood: String = "automatic", val intensity: String = "profile") {
    val active get() = this != VibeSelection()
    fun applyTo(durable: Set<String>): Set<String> {
        var result = durable
        if (aesthetic.isNotEmpty()) result = result.filterNot { it.startsWith("aesthetic-") }.toSet() + "aesthetic-$aesthetic"
        if (mood != "automatic") result = result + "mood-$mood"
        if (intensity != "profile") result = result.filterNot { it.startsWith("intensity-") }.toSet() + "intensity-$intensity"
        return result
    }
}

internal data class DatedVibe(val date: java.time.LocalDate, val selection: VibeSelection) {
    fun forDate(today: java.time.LocalDate) = if (date == today) selection else VibeSelection()
}
