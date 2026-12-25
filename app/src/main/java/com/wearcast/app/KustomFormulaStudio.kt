package com.wearcast.app

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal data class KustomField(val slot: Int, val key: String)

private data class KustomTemplate(val name: String, val size: String, val description: String, val fields: List<KustomField>)

private fun kustomTemplates(slot: Int): List<KustomTemplate> {
    fun template(name: String, size: String, description: String, fields: String) =
        KustomTemplate(name, size, description, fields.split(' ').map { KustomField(slot, it) })
    fun cities(count: Int) = (1..count).flatMap { n -> listOf(KustomField(n, "city"), KustomField(n, "temp_c")) }
    return listOf(
        template("Minimal temperature", "2 × 1", "One current reading.", "temp_c"),
        template("Compact current weather", "3 × 1", "City, current reading and feels-like temperature.", "city temp_c feels_c"),
        template("Detailed weather dashboard", "4 × 3", "Daily range, wind, rain, humidity, UV and air quality.",
            "city temp_c feels_c high_c low_c wind_kmh gust_kmh rain_chance humidity uv aqi"),
        template("Daily clothing", "4 × 2", "Select Full day in the bridge for a general daily outfit.", "city advice_mode outfit"),
        template("Smart layering", "4 × 2", "Three layers and weather protection.", "base middle outer weather_protection"),
        template("Weather and clothing dashboard", "4 × 3", "Current conditions with a short outfit summary.",
            "city temp_c rain_chance base middle outer footwear"),
        template("Comprehensive WearCast", "4 × 4", "Weather, clothing, activity, source and forecast age.",
            "city temp_c feels_c wind_kmh rain_chance outfit activity equipment precautions provider freshness updated_epoch"),
        template("Outdoor activity planner", "4 × 3", "Conditions, current bridge activity and preparation.",
            "city activity duration_minutes feels_c equipment precautions"),
        template("Cycling preparation", "4 × 3", "Set the bridge activity to Cycling before sending.",
            "city activity wind_kmh gust_kmh rain_chance outer equipment precautions"),
        template("Hiking preparation", "4 × 3", "Set the bridge activity to Hiking before sending.",
            "city activity feels_c uv footwear equipment precautions"),
        template("Motorcycling preparation", "4 × 3", "Set the bridge activity to Motorcycling before sending.",
            "city activity feels_c gust_kmh rain_chance equipment precautions"),
        template("Equipment and precautions", "4 × 2", "Preparation cues for the configured activity.", "activity equipment precautions"),
        KustomTemplate("Two-city weather comparison", "4 × 2", "Configure and send slots 1 and 2.", cities(2)),
        KustomTemplate("Three-city weather comparison", "4 × 3", "Configure and send all three slots.", cities(3)),
        KustomTemplate("Personal wardrobe favorites", "4 × 2", "Review and explicitly share favorite names from the bridge.",
            listOf(KustomField(slot, "Wardrobe · favorites"))),
        template("Weather intelligence and freshness", "4 × 2", "Forecast provenance and age. Update time is Unix seconds.",
            "city provider freshness updated_epoch"),
        template("Wind Intelligence", "3 × 2", "Enable advanced cached weather sharing.", "city wind_kmh gust_kmh wind_dir_cardinal beaufort_label"),
        template("Rain & Snow", "4 × 2", "Enable advanced cached weather sharing.", "city rain_chance precip_mm snow_depth_cm freezing_level_m visibility_km"),
        template("Sunrise & Sunset", "3 × 2", "Available when the forecast contains both solar events.", "city sunrise_local sunset_local daylight_seconds next_sunrise_epoch next_sunset_epoch"),
        template("Air Quality Sources", "3 × 2", "Modeled US AQI from the existing CAMS feed.", "city aqi_us aq_provider aq_updated_epoch"),
        template("Atmospheric Overview", "4 × 2", "Hourly dew point, visibility and humidity.", "city pressure_msl_hpa pressure_trend humidity dewpoint_c cloud_cover_pct visibility_km"),
        template("Weather Source Details", "4 × 2", "Actual cached source and forecast interval.", "city requested_provider actual_provider fallback_active weather_valid_epoch alert_status alert_title freshness"),
        template("Hourly Weather Forecast", "4 × 3", "Choose a cached forecast horizon in KWGT Studio.", "city hourly_summary provider freshness"),
        template("Seven-Day Weather Forecast", "4 × 3", "Daily temperatures require full-day coverage.", "city daily_summary provider freshness"),
        template("Minimal Weather", "2 × 1", "Weather-only city and condition.", "city temp_c weather_condition"),
        template("Moon Intelligence", "3 × 2", "Local offline astronomy; enable advanced cached weather.", "city moon_phase moon_illumination_pct moonrise_local moonset_local"),
        template("Sun & Moon Dashboard", "4 × 3", "Local solar and lunar observations of the sky geometry.", "city sunrise_local sunset_local moon_phase moon_illumination_pct"),
        template("Outdoor Weather", "4 × 3", "Weather measurements for planning; review official warnings separately.", "city temp_c feels_c wind_kmh gust_kmh rain_chance visibility_km uv"),
        template("Professional Weather Dashboard", "4 × 4", "Advanced measurements where available.", "city temp_c feels_c high_c low_c weather_condition wind_dir_cardinal rain_chance humidity pressure_msl_hpa cloud_cover_pct visibility_km aqi uv provider freshness"),
        template("Comprehensive Weather & Clothing", "4 × 4", "Enable both weather and clothing sharing.", "city temp_c feels_c wind_dir_cardinal rain_chance aqi uv outfit carry weather_precautions provider freshness"),
        template("Air Quality & Pollen", "4 × 3", "Enable the optional CAMS group; regional and seasonal pollen availability varies.", "city aqi_us aqi_eu aq_pm2_5 aq_pm10 pollen_grass pollen_birch aq_provider"),
        template("Environmental Advisory & Gear", "4 × 3", "Non-sensitive general environmental status, active AQI category and protective gear.", "city env_advisory_level env_aqi_scheme env_aqi_category env_dominant_pollutant env_gear_summary env_data_freshness"),
        template("Outdoor Window & Air Quality", "4 × 3", "Comparatively favorable outdoor window with modeled AQI and UV category.", "city aqi_us env_aqi_category env_uv_category env_outdoor_window_status env_outdoor_window_start_epoch env_outdoor_window_end_epoch")
    )
}

internal val unitPairs = mapOf("temp_c" to "temp_f", "feels_c" to "feels_f", "high_c" to "high_f",
    "low_c" to "low_f", "wind_kmh" to "wind_mph", "gust_kmh" to "gust_mph",
    "dewpoint_c" to "dewpoint_f", "precip_mm" to "precip_in", "snow_depth_cm" to "snow_depth_in",
    "freezing_level_m" to "freezing_level_ft", "visibility_km" to "visibility_mi",
    "wind_chill_c" to "wind_chill_f", "heat_index_c" to "heat_index_f", "frost_point_c" to "frost_point_f",
    "mean_c" to "mean_f", "feels_high_c" to "feels_high_f", "feels_low_c" to "feels_low_f", "temp_change_3h_c" to "temp_change_3h_f",
    "wind_max_kmh" to "wind_max_mph", "gust_max_kmh" to "gust_max_mph", "wind_80m_kmh" to "wind_80m_mph",
    "wind_120m_kmh" to "wind_120m_mph", "wind_180m_kmh" to "wind_180m_mph", "headwind_kmh" to "headwind_mph",
    "tailwind_kmh" to "tailwind_mph", "crosswind_kmh" to "crosswind_mph", "pressure_msl_hpa" to "pressure_msl_inhg",
    "pressure_surface_hpa" to "pressure_surface_inhg", "rain_mm" to "rain_in", "showers_mm" to "showers_in",
    "snowfall_cm" to "snowfall_in", "day_precip_mm" to "day_precip_in", "day_rain_mm" to "day_rain_in",
    "day_showers_mm" to "day_showers_in", "day_snowfall_cm" to "day_snowfall_in", "precip_rate_mm_h" to "precip_rate_in_h",
    "snow_level_m" to "snow_level_ft", "ice_accum_mm" to "ice_accum_in", "ceiling_m" to "ceiling_ft")
private val names = mapOf("temp" to "Current temperature", "feels" to "Feels-like temperature", "high" to "Daily high",
    "low" to "Daily low", "wind" to "Wind speed", "gust" to "Wind gusts", "updated_epoch" to "Last update",
    "version" to "Contract version", "aqi" to "Air quality index", "uv" to "UV index", "provider" to "Forecast provider",
    "rain_chance" to "Rain probability", "lower" to "Lower-body clothing", "outfit" to "Complete outfit",
    "activity" to "Selected activity", "equipment" to "Recommended equipment", "Wardrobe · favorites" to "Favorite garments",
    "advice_epoch" to "Recommendation timestamp", "carry" to "What to Carry", "clothing_timeline" to "Clothing timeline",
    "weather_icon" to "Normalized weather icon")

private fun fieldUnit(key: String) = weatherDetailFields.firstOrNull { it.key == key }?.unit ?: when {
    key.endsWith("_c") -> "°C"
    key.endsWith("_f") -> "°F"
    key.endsWith("_kmh") -> "km/h"
    key.endsWith("_mph") -> "mph"
    key in setOf("humidity", "rain_chance") -> "%"
    key == "duration_minutes" -> "min"
    key in setOf("updated_epoch", "advice_epoch") -> "Unix seconds"
    else -> ""
}

private fun fieldName(key: String): String {
    weatherDetailFields.firstOrNull { it.key == key }?.let { return it.label }
    val base = key.replace(Regex("_(c|f|kmh|mph)$"), "")
    return names[base] ?: base.replace('_', ' ').replaceFirstChar(Char::uppercase)
}

private fun fieldCategory(key: String) = weatherDetailFields.firstOrNull { it.key == key }?.group ?: when (key) {
    "version", "updated_epoch", "freshness" -> "Bridge metadata"
    "base", "middle", "outer", "lower", "footwear", "socks", "accessories", "weather_protection", "outfit" -> "General clothing"
    "activity", "duration_minutes", "equipment", "precautions", "advice_mode" -> "Activity advice"
    "advice_epoch", "carry", "weather_precautions", "clothing_timeline", "rain_protection", "uv_protection" -> "General clothing"
    "Wardrobe · version", "Wardrobe · favorites" -> "Private wardrobe"
    else -> "City weather"
}

internal fun kustomTemplateFields(slot: Int) = kustomTemplates(slot).associate { it.name to it.fields }

internal fun kustomDisplayFormula(formula: String, prefix: String, suffix: String, missing: String, precision: Int?): String {
    if (prefix.isEmpty() && suffix.isEmpty() && missing.isEmpty() && precision == null) return formula
    val expression = formula.trim('$')
    val value = if (precision == null) expression else "mu(round, $expression, $precision)"
    return "${'$'}if(tc(len, $expression)=0, \"$missing\", \"$prefix\" + $value + \"$suffix\")${'$'}"
}

internal fun kustomText(fields: List<KustomField>, imperial: Boolean, labels: Boolean, multiline: Boolean,
                        separator: String = " · ", showMissing: Boolean = false,
                        precision: Int? = null, headings: Boolean = false,
                        cached: ((KustomField) -> String?)? = null): String {
    val hasSeveralSlots = fields.map(KustomField::slot).distinct().size > 1
    var lastCategory: String? = null
    return fields.joinToString(if (multiline) "\n" else separator) { field ->
        val key = if (imperial) unitPairs[field.key] ?: field.key.replace(Regex("^([hd][0-9]{2}_(?:temp|high|low))_c$"), "$1_f") else field.key
        val formula = kustomFormulas(field.slot).getValue(key)
        val prefix = if (labels) {
            val slot = if (hasSeveralSlots) "Slot ${field.slot} " else ""
            "$slot${fieldName(key)}: "
        } else ""
        val suffix = fieldUnit(key).takeIf { it.isNotEmpty() && it != "Unix seconds" }?.let { " $it" }.orEmpty()
        val category = fieldCategory(key)
        val heading = if (headings && multiline && lastCategory != category) "$category\n" else ""
        lastCategory = category
        val digits = precision.takeIf { key in unitPairs || key in unitPairs.values }
        val row = if (cached != null) {
            val value = cached(field.copy(key = key)).orEmpty()
            val rounded = if (digits == null) value else value.toBigDecimalOrNull()
                ?.setScale(digits, java.math.RoundingMode.HALF_UP)?.stripTrailingZeros()?.toPlainString() ?: value
            if (value.isEmpty()) "$prefix—" else "$prefix$rounded$suffix"
        } else {
            val missing = if (showMissing) "${prefix}—" else ""
            kustomDisplayFormula(formula, prefix, suffix, missing, digits)
        }
        heading + row
    }
}

@Composable
private fun Choice(label: String, choices: List<String>, onChoice: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(label, Modifier.weight(1f))
            WearIcon(R.drawable.wc_chevron, size = 18)
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }, modifier = Modifier.heightIn(max = 340.dp)) {
            choices.forEach { choice ->
                DropdownMenuItem(text = { Text(choice) }, onClick = { expanded = false; onChoice(choice) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun KustomFormulaDialog(initialSlot: Int, appImperial: Boolean, cached: (Int) -> Map<String, String>,
                                 onClose: () -> Unit) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf("Variables") }
    var units by remember { mutableStateOf("Follow WearCast") }
    val imperial = units == "°F and mph" || units == "Follow WearCast" && appImperial
    var slot by remember { mutableStateOf(initialSlot) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All categories") }
    var field by remember { mutableStateOf(if (appImperial) "temp_f" else "temp_c") }
    var templateName by remember { mutableStateOf("Minimal temperature") }
    var builder by remember { mutableStateOf(listOf(KustomField(initialSlot, "city"), KustomField(initialSlot, "temp_c"))) }
    var labels by remember { mutableStateOf(true) }
    var multiline by remember { mutableStateOf(true) }
    var useHeading by remember { mutableStateOf(false) }
    var useEmoji by remember { mutableStateOf(false) }
    var showMissing by remember { mutableStateOf(false) }
    var formatted by remember { mutableStateOf(false) }
    var separator by remember { mutableStateOf(" · ") }
    var precision by remember { mutableStateOf<Int?>(null) }
    var status by remember { mutableStateOf("") }
    var lastCopy by remember { mutableStateOf<String?>(null) }
    val slotValues = remember(slot, mode) { (1..3).associateWith(cached) }
    val registry = kustomFormulas(slot)
    fun copy(value: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        if (clipboard == null) status = "Clipboard unavailable."
        else {
            clipboard.setPrimaryClip(ClipData.newPlainText("KWGT formula", value))
            lastCopy = value
            status = "Copied to clipboard."
        }
    }
    fun displayName(key: String) = listOf(fieldName(key), fieldUnit(key)).filter(String::isNotEmpty).joinToString(" · ")
    val visible = registry.keys.filter {
        (category == "All categories" || fieldCategory(it) == category) &&
            (it.contains(query, true) || displayName(it).contains(query, true))
    }
    val selected = field.takeIf { it in visible } ?: visible.firstOrNull()
    val templates = kustomTemplates(slot)
    val template = templates.first { it.name == templateName }
    val fields = if (mode == "Templates") template.fields else builder
    val icon = if (useEmoji) "☀ " else ""
    val formula = if (mode == "Variables") selected?.let {
        val suffix = fieldUnit(it).takeIf { unit -> formatted && unit.isNotEmpty() && unit != "Unix seconds" }
            ?.let { unit -> " $unit" }.orEmpty()
        kustomDisplayFormula(registry.getValue(it), "", suffix, "", null)
    } else fields.takeIf(List<KustomField>::isNotEmpty)?.let {
        icon + kustomText(it, imperial, labels, multiline, separator, showMissing, precision, useHeading)
    }
    AlertDialog(onDismissRequest = onClose, title = { Text("KWGT formula library") },
        dismissButton = { TextButton(onClick = onClose) { Text("Done") } },
        confirmButton = {
            Button(onClick = { formula?.let(::copy) }, enabled = formula != null) {
                Text(when {
                    formula != null && lastCopy == formula -> "Copied"
                    mode == "Variables" -> "Copy formula"
                    else -> "Copy complete formula"
                })
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("In KWGT, add a Text item, open its formula editor, paste and save. Use Send cached data if the widget is blank.")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Variables", "Builder", "Templates").forEach { tab ->
                        FilterChip(mode == tab, { mode = tab; status = "" }, { Text(tab) })
                    }
                }
                Choice("Slot $slot", (1..3).map { "Slot $it" }) { slot = it.last().digitToInt(); status = "" }
                Choice(units, listOf("Follow WearCast", "°C and km/h", "°F and mph")) {
                    units = it
                    field = if (it == "°F and mph" || it == "Follow WearCast" && appImperial) unitPairs[field] ?: field
                    else unitPairs.entries.firstOrNull { pair -> pair.value == field }?.key ?: field
                    status = ""
                }
                if (mode == "Variables") {
                    OutlinedTextField(query, { query = it.take(60) }, label = { Text("Find a variable") }, singleLine = true)
                    Choice(category, listOf("All categories") + registry.keys.map(::fieldCategory).distinct()) { category = it }
                    if (selected == null) Text("No matching variables.")
                    else {
                        Choice(displayName(selected), visible.map(::displayName)) { name ->
                            field = visible.first { displayName(it) == name }
                            status = ""
                        }
                        val required = fieldCategory(selected)
                        Text(when (required) {
                            "Private wardrobe" -> "Separate Share once consent required. Copying this formula shares no names."
                            "General clothing", "Activity advice" -> "Requires general outfit and activity advice and a current cache."
                            "Bridge metadata" -> "Available once a saved slot has cached forecast data."
                            else -> "Requires city weather sharing. The selected provider may omit this reading."
                        })
                        val value = slotValues[slot]?.get(selected).orEmpty()
                        Text("Cached preview · ${value.ifEmpty { "Unavailable" }}")
                        FilterChip(formatted, { formatted = !formatted }, { Text("Include unit label") })
                        Text(formula.orEmpty(), style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    if (mode == "Templates") {
                        Choice(templateName, templates.map { it.name }) { templateName = it; status = "" }
                        Text(template.description)
                        Text("Suggested size: ${template.size} · ${fields.map { fieldCategory(it.key) }.distinct().joinToString()}")
                        Text("Use compact text for smaller widgets. In KWGT, set a fixed text width and adjust scaling for long lines.")
                    } else {
                        val fieldKeys = registry.keys.filter { it !in unitPairs.values && !it.startsWith("Wardrobe ·") }
                        Choice("Add a field from slot $slot", fieldKeys.map(::displayName)) { name ->
                            val entry = KustomField(slot, fieldKeys.first { displayName(it) == name })
                            if (entry !in builder && builder.size < 18) builder = builder + entry
                        }
                        builder.forEachIndexed { index, entry ->
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Slot ${entry.slot} · ${fieldName(entry.key)}", style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = {
                                    builder = builder.toMutableList().apply { add(index - 1, removeAt(index)) }
                                }, enabled = index > 0) { Text("Move up") }
                                TextButton(onClick = { builder = builder - entry }) { Text("Remove") }
                            }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(labels, { labels = !labels }, { Text("Labels") })
                        FilterChip(multiline, { multiline = !multiline }, { Text("Multiline") })
                        FilterChip(useHeading, { useHeading = !useHeading }, { Text("Section headings") }, enabled = multiline)
                        FilterChip(useEmoji, { useEmoji = !useEmoji }, { Text("Weather icon") })
                        FilterChip(showMissing, { showMissing = !showMissing }, { Text("Dashes for missing") })
                    }
                    if (!multiline) Choice("Separator${separator.trim().let { " · $it" }}", listOf(" · ", " | ", " / ")) { separator = it }
                    Choice("Temperature and wind precision · ${precision ?: "Raw"}", listOf("Raw", "0", "1", "2")) {
                        precision = it.toIntOrNull()
                    }
                    Text("Cached preview", style = MaterialTheme.typography.titleSmall)
                    Text(icon + kustomText(fields, imperial, labels, multiline, separator, precision = precision, headings = useHeading) {
                        slotValues[it.slot]?.get(it.key)
                    })
                    Text("Dashes indicate missing or unshared values in the preview. Stale caches omit outfit advice. KWGT controls text width, fonts and placement.",
                        style = MaterialTheme.typography.bodySmall)
                }
                if (status.isNotEmpty()) Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        })
}
