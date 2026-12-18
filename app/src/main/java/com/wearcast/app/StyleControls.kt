package com.wearcast.app

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.saveable.rememberSaveable
import java.time.LocalDate

private fun String.label() = when (this) {
    "unisex" -> "Universal / unisex"
    "strict_matching" -> "Strict"
    "any_clothing" -> "All clothing styles"
    "men" -> "Menâ€™s clothing"
    "women" -> "Womenâ€™s clothing"
    "layers" -> "Welcome extra layers"
    "fewer" -> "Prefer fewer layers"
    "head_hair" -> "Head / hair"
    else -> replace('_',' ').replaceFirstChar { it.uppercase() }
}

@Composable
private fun Choice(title: String, options: List<String>, selected: String?, change: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box {
        OutlinedButton({ open = true }, Modifier.fillMaxWidth()) {
            Text("$title Â· ${(selected ?: options.first()).label()}")
        }
        DropdownMenu(open, { open = false }) {
            options.forEach { option ->
                DropdownMenuItem({ Text(option.label()) }, { open = false; change(option) })
            }
        }
    }
}

@Composable
internal fun OccasionPicker(): Set<String> {
    var choice by remember { mutableStateOf("profile") }
    Choice("Occasion", listOf("profile") + occasions.keys, choice) { choice = it }
    return if (choice == "profile") emptySet() else setOf("occasion-$choice")
}

@Composable
internal fun StyleControls(p: Set<String>, catalog: ClothingCatalog, brief: Boolean, change: (Set<String>) -> Unit) {
    var advanced by remember { mutableStateOf(false) }
    var styles by remember { mutableStateOf(false) }
    @Composable fun group(title: String, values: List<String>, prefix: String = "") {
        Choice(title, values, values.firstOrNull { prefix+it in p }) { choice ->
            val previous = if ("custom" in values && choice != "custom") p.filterNot {
                it.startsWith("include-") || it.startsWith("avoid-")
            }.toSet() else p
            val rest = previous - values.map { prefix+it }.toSet()
            change(if (choice == values.first()) rest else rest + (prefix+choice))
        }
    }
    @Composable fun toggle(label: String, tag: String) {
        FilterChip(tag in p, { change(if (tag in p) p-tag else p+tag) }, { Text(label) })
    }
    Text("Personal style", style = MaterialTheme.typography.titleMedium)
    Text("Optional. Preferences guide clothing choices without changing temperature sensitivity.")
    group("Clothing", listOf("unisex","men","women","any_clothing","custom"))
    if ("custom" in p) {
        var query by remember { mutableStateOf("") }
        OutlinedTextField(query, { query = it }, label = { Text("Find a clothing type") })
        catalog.items.filter { it.style != null && (if (query.isBlank()) "include-${it.id}" in p || "avoid-${it.id}" in p
            else it.name.contains(query,true)) }.take(12).forEach { item ->
            val yes = "include-${item.id}"
            val no = "avoid-${item.id}"
            Choice(item.name, listOf("automatic","include","avoid"), when {
                yes in p -> "include"
                no in p -> "avoid"
                else -> null
            }) { change((p-yes-no) + if (it=="automatic") emptySet() else setOf("$it-${item.id}")) }
        }
    }
    group("Matching", listOf("flexible", "strict_matching"))
    Text("Strict matching limits ordinary choices to the selected presentation and reviewed shared garments. Protective layers remain available.", style = MaterialTheme.typography.bodySmall)
    group("Coverage", listOf("balanced","minimal","light","modest","full"))
    Text("Minimal and light allow shorter cuts. Modest favors covered shoulders, torso and thighs. Full favors long sleeves and full-length bottoms.")
    TextButton({ styles = !styles }) { Text("Preferred styles (${p.count { it.startsWith("style_") }})") }
    if (styles) listOf("casual","smart_casual","business_casual","formal","athletic","outdoor","streetwear","classic_elegant",
        "minimalist","resort_beach","modest","evening","vintage","workwear","loungewear","traditional").forEach {
        toggle(it.label(), "style_$it")
    }
    if (!brief) {
        PersonalIntelligenceControls(p, catalog.styleReference, change)
        TextButton({ advanced = !advanced }) { Text("Advanced coverage and comfort") }
        if (advanced) {
            Text("Fit, movement and overlapping layers affect coverage. Keep covered requires a confirmed match.")
            regions.forEach { region ->
                val choices = listOf("automatic","may_expose","prefer_covered","keep_covered")
                val tags = listOf("auto","expose","prefer","keep").map { "$it-$region" }
                Choice(region.label(),choices,choices[tags.indexOfFirst { it in p }.coerceAtLeast(0)]) { value ->
                    change((p-tags.toSet()) + if (value==choices.first()) emptySet() else setOf(tags[choices.indexOf(value)]))
                }
            }
            group("Fit",listOf("any","relaxed","loose","regular","fitted","oversized"),"fit-")
            group("Footwear",listOf("any","closed","sneakers","sandals","dress","flats"),"shoe-")
            group("Layering",listOf("automatic","fewer","layers"))
            toggle("Indoor or AC layer","ac")
            toggle("Rain-friendly options","rain_ready")
            toggle("Prefer documented natural fibers","natural")
            toggle("Prefer documented vegan options","vegan")
            Text("Fabric preferences are suggestions. Check labels for composition.")
            listOf("wool","merino","cotton","linen","blend","synthetic","silk","leather").forEach { material ->
                val yes = "fabric-$material"
                val no = "skip-$material"
                Choice(material.label(),listOf("automatic","prefer","avoid"),when {
                    yes in p -> "prefer"
                    no in p -> "avoid"
                    else -> null
                }) { change(when (it) { "prefer" -> p-no+yes; "avoid" -> p-yes+no; else -> p-no-yes }) }
            }
        }
    }
    TextButton({ change(emptySet()) }) { Text("Reset personal style and coverage") }
}


@Composable
private fun AestheticSearch(reference: StyleReference, selected: Set<String>, onToggle: (String) -> Unit) {
    var search by remember { mutableStateOf("") }
    OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Find an aesthetic") }, singleLine = true)
    reference.aesthetics.filter { search.isBlank() || it.label.contains(search,true) || it.aliases.contains(search,true) }
        .sortedBy { it.label }.forEach { concept ->
            FilterChip(concept.id in selected, { onToggle(concept.id) }, { Text(concept.label) })
        }
}

@Composable
private fun PersonalIntelligenceControls(p: Set<String>, reference: StyleReference, change: (Set<String>) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var showFabrics by remember { mutableStateOf(false) }
    TextButton({ open = !open }) { Text("Style and mood intelligence") }
    if (open) {
        Text("Optional fashion hints apply only to eligible clothing. Weather, coverage and protection take priority.")
        AestheticSearch(reference, p.filter { it.startsWith("aesthetic-") }.map { it.substringAfter('-') }.toSet()) { id ->
            val tag = "aesthetic-$id"; change(if (tag in p) p-tag else p+tag)
        }
        Choice("Expression", listOf("balanced", "zero", "subtle", "expressive"), p.firstOrNull { it.startsWith("intensity-") }?.substringAfter('-')) { value ->
            change(p.filterNot { it.startsWith("intensity-") }.toSet() + if (value == "balanced") emptySet() else setOf("intensity-$value"))
        }
        Choice("Color palette", listOf("automatic") + reference.palettes.keys, p.firstOrNull { it.startsWith("palette-") }?.substringAfter('-')) { value ->
            change(p.filterNot { it.startsWith("palette-") }.toSet() + if (value == "automatic") emptySet() else setOf("palette-$value"))
        }
        Text("Confirmed colors of ready wardrobe items only. Enable wardrobe personalization for matching.", style = MaterialTheme.typography.bodySmall)
        reference.colors.keys.filterNot { it in setOf("unknown", "multicolor") }.forEach { color ->
            val yes = "prefercolor-$color"; val no = "avoidcolor-$color"
            Choice(color.label(), listOf("automatic", "prefer", "avoid"), when { yes in p -> "prefer"; no in p -> "avoid"; else -> null }) { option ->
                change((p-yes-no) + when (option) { "prefer" -> setOf(yes); "avoid" -> setOf(no); else -> emptySet() })
            }
        }
        Text("Convenience preferences", style = MaterialTheme.typography.titleMedium)
        convenienceLabels.forEach { (id, label) ->
            val tag = "convenience-$id"
            FilterChip(tag in p, { change(if (tag in p) p-tag else p+tag) }, { Text(label) })
        }
        Text("Add confirmed details in the garment editor. Unknown properties remain neutral.", style = MaterialTheme.typography.bodySmall)
    }
    TextButton({ showFabrics = !showFabrics }) { Text("Offline fabric and construction reference") }
    if (showFabrics) {
        var search by remember { mutableStateOf("") }
        OutlinedTextField(search, { search = it }, label = { Text("Find a material") }, modifier = Modifier.fillMaxWidth())
        reference.fabrics.filter { search.isBlank() || it.label.contains(search,true) || it.kind.contains(search,true) }.forEach { fabric ->
            Text("${fabric.label} · ${fabric.kind}", style = MaterialTheme.typography.titleSmall)
            Text(fabric.tendency)
            Text(fabric.limit, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Home-only ephemeral state. Keyed by local date and profile by the calling screen. */
@Composable
internal fun TodaysVibe(reference: StyleReference, date: LocalDate, durable: Set<String>): Set<String> {
    var expanded by rememberSaveable(date.toString()) { mutableStateOf(false) }
    var aesthetic by rememberSaveable(date.toString()) { mutableStateOf("") }
    var mood by rememberSaveable(date.toString()) { mutableStateOf("automatic") }
    var intensity by rememberSaveable(date.toString()) { mutableStateOf("profile") }
    val active = aesthetic.isNotEmpty() || mood != "automatic" || intensity != "profile"
    TextButton({ expanded = !expanded }) { Text(if (active) "Today’s Vibe · active" else "Today’s Vibe") }
    if (expanded) AlertDialog(onDismissRequest = { expanded = false }, title = { Text("Today’s Vibe") }, text = {
        Column(Modifier.heightIn(max = 450.dp).verticalScroll(rememberScrollState())) {
            Text("Only this profile today. Temporary choices are not saved to settings or shared with widgets.", style = MaterialTheme.typography.bodySmall)
            Choice("Mood", listOf("automatic") + moodLooks.keys, mood) { mood = it }
            Choice("Expression", listOf("profile", "zero", "subtle", "balanced", "expressive"), intensity) { intensity = it }
            AestheticSearch(reference, setOf(aesthetic)) { aesthetic = if (aesthetic == it) "" else it }
        }
    }, confirmButton = { TextButton({ expanded = false }) { Text("Done") } }, dismissButton = {
        TextButton({ aesthetic = ""; mood = "automatic"; intensity = "profile"; expanded = false }) { Text("Clear today") }
    })
    var result = durable
    if (aesthetic.isNotEmpty()) result = result.filterNot { it.startsWith("aesthetic-") }.toSet() + "aesthetic-$aesthetic"
    if (mood != "automatic") result = result + "mood-$mood"
    if (intensity != "profile") result = result.filterNot { it.startsWith("intensity-") }.toSet() + "intensity-$intensity"
    return result
}
