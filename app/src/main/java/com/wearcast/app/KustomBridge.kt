package com.wearcast.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.security.MessageDigest
import java.time.Instant
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

private const val KWGT_PACKAGE = "org.kustom.widget"
private const val KUSTOM_ACTION = "org.kustom.action."
private val bridgeLock = Any()
private val kustomFields = listOf("version", "city", "temp_c", "feels_c", "high_c", "low_c",
    "weather_code", "wind_kmh", "gust_kmh", "rain_chance", "humidity", "uv", "aqi", "provider",
    "updated_epoch", "freshness", "units", "base", "middle", "outer", "lower", "footwear", "socks",
    "accessories", "weather_protection", "outfit", "activity", "duration_minutes", "equipment", "precautions",
    "temp_f", "feels_f", "high_f", "low_f", "wind_mph", "gust_mph")

internal fun kustomValues(place: Place, cached: CachedWeather, catalog: ClothingCatalog, request: ActivityRequest,
    weather: Boolean, clothing: Boolean, now: Instant): Map<String, String> {
    val data = JSONObject(cached.json)
    val current = data.optJSONObject("current")
    val forecast = data.hourlyForecast(cached.updated)
    val currentHour = forecast.hours.firstOrNull { it.start <= now && it.start.plusSeconds(3600) > now }
    val hours = forecast.window(now, request.duration)
    val daily = data.optJSONObject("daily")
    val today = now.atZone(forecast.zone).toLocalDate()
    val dayIndex = daily?.optJSONArray("time")?.let { times ->
        (0 until times.length()).firstOrNull { times.optString(it) == today.toString() }
    }
    fun dailyValue(key: String) = dayIndex?.let { daily?.optJSONArray(key)?.optDouble(it)?.takeIf(Double::isFinite) }
    return buildMap {
        fun putNumber(key: String, value: Number?) { if (value != null) put(key, value.toString()) }
        put("version", "1")
        put("freshness", if (forecast.isStale(now)) "stale" else "current")
        putNumber("updated_epoch", forecast.updated?.epochSecond)
        if (weather) {
            val currentC = current?.number("temperature_2m") ?: currentHour?.temperature
            val apparentC = current?.number("apparent_temperature") ?: currentHour?.apparent
            val windKmh = current?.number("wind_speed_10m") ?: currentHour?.wind
            val gustKmh = current?.number("wind_gusts_10m") ?: currentHour?.gusts
            put("city", place.name)
            put("units", "C/F, km/h/mph")
            putNumber("temp_c", currentC)
            putNumber("feels_c", apparentC)
            putNumber("high_c", dailyValue("temperature_2m_max"))
            putNumber("low_c", dailyValue("temperature_2m_min"))
            putNumber("temp_f", currentC?.let { it * 1.8 + 32 })
            putNumber("feels_f", apparentC?.let { it * 1.8 + 32 })
            putNumber("high_f", dailyValue("temperature_2m_max")?.let { it * 1.8 + 32 })
            putNumber("low_f", dailyValue("temperature_2m_min")?.let { it * 1.8 + 32 })
            putNumber("weather_code", current?.number("weather_code")?.toInt() ?: currentHour?.code)
            putNumber("wind_kmh", windKmh)
            putNumber("gust_kmh", gustKmh)
            putNumber("wind_mph", windKmh?.let { it / 1.609344 })
            putNumber("gust_mph", gustKmh?.let { it / 1.609344 })
            putNumber("rain_chance", currentHour?.rain)
            putNumber("humidity", current?.number("relative_humidity_2m") ?: currentHour?.humidity)
            putNumber("uv", currentHour?.uv)
            if (cached.aqi >= 0 && now.toEpochMilli() - data.optLong("wc_aqi_updated", 0) < WeatherService.STALE_MILLIS) {
                putNumber("aqi", cached.aqi)
            }
            put("provider", data.sourceName())
        }
        if (clothing && !forecast.isStale(now)) {
            val outfit = RecommendationEngine(catalog).recommend(request, hours)
            val groups = outfit.items.groupBy(CatalogItem::category)
            for ((category, key) in mapOf(ClothingCategory.BASE to "base", ClothingCategory.MIDDLE to "middle",
                ClothingCategory.OUTER to "outer", ClothingCategory.LOWER to "lower", ClothingCategory.FOOTWEAR to "footwear",
                ClothingCategory.SOCKS to "socks", ClothingCategory.ACCESSORY to "accessories", ClothingCategory.EQUIPMENT to "equipment")) {
                put(key, groups[category].orEmpty().joinToString { it.name })
            }
            put("activity", request.profile.label)
            putNumber("duration_minutes", request.duration.toMinutes())
            put("weather_protection", groups[ClothingCategory.OUTER].orEmpty().joinToString { it.name })
            put("outfit", outfit.lines().joinToString(" · "))
            put("precautions", outfit.advice.joinToString(" · "))
        }
    }
}

private fun sendKustom(context: Context, slot: Int, values: Map<String, String>) =
    sendKustomVariables(context, "wearcast$slot", kustomFields, values)

internal fun kustomRevision(values: Map<String, String>): String {
    val payload = JSONArray(kustomFields.map { values[it].orEmpty().replace('$', '＄') })
    val digest = MessageDigest.getInstance("SHA-256").digest(payload.toString().toByteArray())
    return Base64.encodeToString(digest, Base64.NO_WRAP)
}

private fun sendKustomVariables(context: Context, namespace: String, fields: List<String>, values: Map<String, String>) {
    context.sendBroadcast(Intent(KUSTOM_ACTION + "SEND_VAR").setPackage(KWGT_PACKAGE)
        .putExtra(KUSTOM_ACTION + "EXT_NAME", namespace)
        .putExtra(KUSTOM_ACTION + "VAR_NAME_ARRAY", fields.toTypedArray())
        .putExtra(KUSTOM_ACTION + "VAR_VALUE_ARRAY", fields.map {
            // KWGT can interpret dollar-delimited formulas inside broadcast values.
            values[it].orEmpty().replace('$', '＄')
        }.toTypedArray()))
}

private val wardrobeFields = listOf("version", "favorites")

internal fun kustomFormulas(slot: Int): Map<String, String> {
    require(slot in 1..3)
    return buildMap {
        kustomFields.forEach { put(it, kustomFormula("wearcast$slot", it)) }
        wardrobeFields.forEach { put("Wardrobe · $it", kustomFormula("wearcast_wardrobe", it)) }
    }
}

private fun kustomFormula(namespace: String, field: String) = "${'$'}br($namespace,$field)${'$'}"

internal fun kustomRecipes(slot: Int): Map<String, String> {
    val fields = kustomFormulas(slot)
    fun line(vararg keys: String) = keys.joinToString(" · ") { fields.getValue(it) }
    return linkedMapOf(
        "City weather" to "${line("city", "temp_c")} °C",
        "Weather and layers" to "${line("city", "temp_c")} °C\n${line("base", "outer")}",
        "Outdoor activity" to line("city", "activity") + "\n" + line("equipment") + "\n" + line("precautions"),
        "Two cities" to "${kustomFormula("wearcast1", "city")} · ${kustomFormula("wearcast1", "temp_c")} °C\n" +
            "${kustomFormula("wearcast2", "city")} · ${kustomFormula("wearcast2", "temp_c")} °C"
    )
}

internal fun clearKustomWardrobe(context: Context) = synchronized(bridgeLock) {
    val prefs = context.getSharedPreferences("kustomBridge", Context.MODE_PRIVATE)
    if (!prefs.getBoolean("wardrobeShared", false)) return@synchronized
    sendKustomVariables(context, "wearcast_wardrobe", wardrobeFields, emptyMap())
    prefs.edit().remove("wardrobeShared").apply()
}

internal fun updateKustomFromCache(context: Context, place: Place, cache: CachedWeather) = synchronized(bridgeLock) {
    val prefs = context.getSharedPreferences("kustomBridge", Context.MODE_PRIVATE)
    if (!prefs.getBoolean("enabled", false) || !prefs.getBoolean("auto", false)) return@synchronized
    val slots = (1..3).filter { prefs.getString("city.$it", null) == place.id }
    if (slots.isEmpty()) return@synchronized
    val weather = prefs.getBoolean("weather", true)
    val clothing = prefs.getBoolean("clothing", false)
    if (!weather && !clothing) return@synchronized
    val now = Instant.now()
    val activity = ActivityProfile.entries.firstOrNull { it.name == prefs.getString("activity", "") }
        ?: ActivityProfile.EVERYDAY
    val values = kustomValues(place, cache, MasterCatalog.get(context), ActivityRequest(activity), weather, clothing, now)
    val changes = prefs.edit()
    val revision = kustomRevision(values)
    for (slot in slots) {
        if (prefs.getString("revision.$slot", null) == revision) continue
        sendKustom(context, slot, values)
        changes.putString("revision.$slot", revision).putString("status", "Sent slot $slot from saved forecast at $now.")
    }
    changes.apply()
}

internal fun clearKustomPlace(context: Context, placeId: String) = synchronized(bridgeLock) {
    val prefs = context.getSharedPreferences("kustomBridge", Context.MODE_PRIVATE)
    for (slot in 1..3) {
        if (prefs.getString("city.$slot", null) != placeId) continue
        prefs.edit().remove("city.$slot").remove("revision.$slot").apply()
        sendKustom(context, slot, emptyMap())
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun KustomBridgeDialog(places: PlaceStore, activeActivity: ActivityProfile,
    wardrobe: WardrobeStore, wardrobeProfile: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("kustomBridge", Context.MODE_PRIVATE)
    val cities = remember { places.places() }
    val installed = remember {
        runCatching { context.packageManager.getApplicationInfo(KWGT_PACKAGE, 0) }.isSuccess
    }
    var enabled by remember { mutableStateOf(prefs.getBoolean("enabled", false)) }
    var slot by remember { mutableIntStateOf(1) }
    var weather by remember { mutableStateOf(prefs.getBoolean("weather", true)) }
    var clothing by remember { mutableStateOf(prefs.getBoolean("clothing", false)) }
    var auto by remember { mutableStateOf(prefs.getBoolean("auto", false)) }
    var selectedActivity by remember {
        mutableStateOf(ActivityProfile.entries.firstOrNull { it.name == prefs.getString("activity", "") } ?: activeActivity)
    }
    var status by remember { mutableStateOf(prefs.getString("status", "").orEmpty()) }
    var favoritesPreview by remember { mutableStateOf<String?>(null) }
    var showFormulas by remember { mutableStateOf(false) }
    val city = cities.firstOrNull { it.id == prefs.getString("city.$slot", null) } ?: cities.firstOrNull()
    var chosen by remember(slot) { mutableStateOf(city) }
    fun clearSlots() {
        val changes = prefs.edit()
        (1..3).forEach { slot -> sendKustom(context, slot, emptyMap()); changes.remove("revision.$slot") }
        changes.apply()
    }
    AlertDialog(onDismissRequest = onClose, title = { Text("KWGT data bridge") },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (installed) "KWGT is installed." else "KWGT is unavailable in this Android profile.")
                Text("Sends selected cached city weather and general advice. Wardrobe sharing requires a separate confirmation each time.")
                OutlinedButton(onClick = { showFormulas = true }) { Text("Formula library") }
                FilterChip(enabled, {
                    synchronized(bridgeLock) {
                        enabled = !enabled
                        prefs.edit().putBoolean("enabled", enabled).apply()
                        if (!enabled) {
                            clearSlots()
                            clearKustomWardrobe(context)
                            status = "Requested clearing the KWGT city and wardrobe variables."
                        }
                        prefs.edit().putString("status", status).apply()
                    }
                }, { Text("Enable KWGT sharing") })
                if (enabled) {
                    Text("City slot", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..3).forEach { number ->
                            FilterChip(slot == number, { slot = number }, { Text("Slot $number") })
                        }
                    }
                    if (cities.isEmpty()) Text("Add a saved city in WearCast to send cached data.",
                        style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        cities.forEach { place ->
                            FilterChip(chosen == place, {
                                synchronized(bridgeLock) {
                                    if (chosen != place) sendKustom(context, slot, emptyMap())
                                    chosen = place
                                    prefs.edit().putString("city.$slot", place.id).remove("revision.$slot").apply()
                                }
                            }, { Text(place.name) })
                        }
                    }
                    Text("Share with KWGT", style = MaterialTheme.typography.titleSmall)
                    FilterChip(weather, {
                        synchronized(bridgeLock) {
                            weather = !weather
                            prefs.edit().putBoolean("weather", weather).apply()
                            if (!weather) clearSlots()
                        }
                    }, { Text("City weather") })
                    FilterChip(clothing, {
                        synchronized(bridgeLock) {
                            clothing = !clothing
                            prefs.edit().putBoolean("clothing", clothing).apply()
                            if (!clothing) clearSlots()
                        }
                    }, { Text("General outfit and activity advice") })
                    if (clothing) {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ActivityProfile.entries.forEach { profile ->
                                FilterChip(selectedActivity == profile, {
                                    selectedActivity = profile
                                    prefs.edit().putString("activity", profile.name).apply()
                                }, { Text(profile.label) })
                            }
                        }
                    }
                    FilterChip(auto, {
                        auto = !auto
                        synchronized(bridgeLock) { prefs.edit().putBoolean("auto", auto).apply() }
                    }, { Text("Send when selected cities refresh") })
                    OutlinedButton(enabled = installed && chosen != null && (weather || clothing), onClick = {
                        val place = requireNotNull(chosen)
                        val now = Instant.now()
                        val values = runCatching { kustomValues(place, places.cache(place.id), MasterCatalog.get(context),
                            ActivityRequest(selectedActivity), weather, clothing, now) }.getOrDefault(emptyMap())
                        synchronized(bridgeLock) {
                            prefs.edit().putString("city.$slot", place.id).putString("activity", selectedActivity.name)
                                .putString("revision.$slot", kustomRevision(values)).apply()
                            sendKustom(context, slot, values)
                        }
                        status = if (values.isEmpty()) "No cached forecast. Requested clearing this slot."
                            else "Sent slot $slot at $now. Check the KWGT formula preview."
                        prefs.edit().putString("status", status).apply()
                    }) { Text("Send cached data") }
                    TextButton(enabled = installed, onClick = {
                        val favorites = wardrobe.items(wardrobeProfile).asSequence()
                            .filter { it.favorite }
                            .take(8)
                            .joinToString(" · ") { it.name.take(80).replace('$', '＄') }
                        if (favorites.isBlank()) status = "This profile has no favorite items to share."
                        else favoritesPreview = favorites
                    }) { Text("Preview favorite wardrobe items") }
                    TextButton(onClick = {
                        clearKustomWardrobe(context)
                        status = "Requested clearing shared wardrobe variables."
                    }) { Text("Clear shared wardrobe items") }
                }
                if (status.isNotBlank()) Text(status)
            }
        })
    if (showFormulas) KustomFormulaDialog(slot, onClose = { showFormulas = false })
    favoritesPreview?.let { favorites ->
        AlertDialog(onDismissRequest = { favoritesPreview = null },
            title = { Text("Share favorite item names with KWGT?") },
            text = {
                Text("$favorites\n\nKWGT and your launcher may display these names on your home screen. WearCast can clear the broadcast variables but cannot remove copies another app has saved.")
            },
            confirmButton = {
                TextButton(onClick = {
                    synchronized(bridgeLock) {
                        sendKustomVariables(context, "wearcast_wardrobe", wardrobeFields,
                            mapOf("version" to "1", "favorites" to favorites))
                        prefs.edit().putBoolean("wardrobeShared", true).apply()
                    }
                    favoritesPreview = null
                    status = "Sent favorite item names. Check the KWGT formula preview."
                }) { Text("Share once") }
            },
            dismissButton = { TextButton(onClick = { favoritesPreview = null }) { Text("Cancel") } })
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun KustomFormulaDialog(slot: Int, onClose: () -> Unit) {
    val context = LocalContext.current
    var useRecipes by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var selected by remember(slot, useRecipes) { mutableStateOf(if (useRecipes) "City weather" else "temp_c") }
    var status by remember(slot, useRecipes, selected) { mutableStateOf("") }
    val entries = remember(slot, useRecipes) { if (useRecipes) kustomRecipes(slot) else kustomFormulas(slot) }
    val formula = entries.getValue(selected)
    AlertDialog(onDismissRequest = onClose, title = { Text("KWGT formula library") },
        confirmButton = { TextButton(onClick = onClose) { Text("Done") } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Slot $slot. Add a Text item in KWGT, open its formula editor, paste the copied text and save. Then send cached data from WearCast.")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!useRecipes, { useRecipes = false }, { Text("Variables") })
                    FilterChip(useRecipes, { useRecipes = true }, { Text("Templates") })
                }
                Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selected, Modifier.weight(1f))
                        WearIcon(R.drawable.wc_chevron, size = 18)
                    }
                    DropdownMenu(expanded, onDismissRequest = { expanded = false }, modifier = Modifier.heightIn(max = 320.dp)) {
                        entries.keys.forEach { item ->
                            DropdownMenuItem(text = { Text(item) }, onClick = {
                                selected = item
                                expanded = false
                            })
                        }
                    }
                }
                Text(formula, style = MaterialTheme.typography.bodySmall)
                when {
                    selected.startsWith("Wardrobe ·") -> Text("Copying shares no item names. Use Share once in the bridge if you want your favorites to appear.")
                    selected == "Two cities" -> Text("Configure and send both slots 1 and 2.")
                    useRecipes -> Text("Paste this template into one Text item. Clothing and activity lines need general advice enabled.")
                }
                OutlinedButton(onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("KWGT formula", formula))
                    status = "Copied $selected."
                }) { Text(if (useRecipes) "Copy template" else "Copy formula") }
                if (status.isNotEmpty()) Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        })
}
