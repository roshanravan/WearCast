package com.wearcast.app

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth

private fun String.label() = when (this) {
    "unisex" -> "Universal / unisex"
    "any_clothing" -> "All clothing styles"
    "men" -> "Men’s clothing"
    "women" -> "Women’s clothing"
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
            Text("$title · ${(selected ?: options.first()).label()}")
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
    group("Coverage", listOf("balanced","minimal","light","modest","full"))
    Text("Minimal and light allow shorter cuts. Modest favors covered shoulders, torso and thighs. Full favors long sleeves and full-length bottoms.")
    TextButton({ styles = !styles }) { Text("Preferred styles (${p.count { it.startsWith("style_") }})") }
    if (styles) listOf("casual","smart_casual","business_casual","formal","athletic","outdoor","streetwear","classic_elegant",
        "minimalist","resort_beach","modest","evening","vintage","workwear","loungewear","traditional").forEach {
        toggle(it.label(), "style_$it")
    }
    if (!brief) {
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
