package com.wearcast.app

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import java.time.Instant
import org.json.JSONObject

private const val KWGT_PACKAGE = "org.kustom.widget"
private const val KUSTOM_ACTION = "org.kustom.action."
private val kustomFields = listOf("version", "city", "temp_c", "feels_c", "high_c", "low_c",
    "weather_code", "wind_kmh", "gust_kmh", "rain_chance", "humidity", "uv", "aqi", "provider",
    "updated_epoch", "freshness", "units", "base", "middle", "outer", "lower", "footwear", "socks",
    "accessories", "weather_protection", "outfit", "activity", "duration_minutes", "equipment", "precautions")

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
            put("city", place.name)
            put("units", "C, km/h")
            putNumber("temp_c", current?.number("temperature_2m") ?: currentHour?.temperature)
            putNumber("feels_c", current?.number("apparent_temperature") ?: currentHour?.apparent)
            putNumber("high_c", dailyValue("temperature_2m_max"))
            putNumber("low_c", dailyValue("temperature_2m_min"))
            putNumber("weather_code", current?.number("weather_code")?.toInt() ?: currentHour?.code)
            putNumber("wind_kmh", current?.number("wind_speed_10m") ?: currentHour?.wind)
            putNumber("gust_kmh", current?.number("wind_gusts_10m") ?: currentHour?.gusts)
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

private fun sendKustom(context: Context, slot: Int, values: Map<String, String>) {
    context.sendBroadcast(Intent(KUSTOM_ACTION + "SEND_VAR").setPackage(KWGT_PACKAGE)
        .putExtra(KUSTOM_ACTION + "EXT_NAME", "wearcast$slot")
        .putExtra(KUSTOM_ACTION + "VAR_NAME_ARRAY", kustomFields.toTypedArray())
        .putExtra(KUSTOM_ACTION + "VAR_VALUE_ARRAY", kustomFields.map {
            // KWGT can interpret dollar-delimited formulas inside broadcast values.
            values[it].orEmpty().replace('$', '＄')
        }.toTypedArray()))
}

@Composable
internal fun KustomBridgeDialog(places: PlaceStore, activeActivity: ActivityProfile, onClose: () -> Unit) {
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
    var selectedActivity by remember {
        mutableStateOf(ActivityProfile.entries.firstOrNull { it.name == prefs.getString("activity", "") } ?: activeActivity)
    }
    var status by remember { mutableStateOf(prefs.getString("status", "").orEmpty()) }
    val city = cities.firstOrNull { it.id == prefs.getString("city.$slot", null) } ?: cities.firstOrNull()
    var chosen by remember(slot) { mutableStateOf(city) }
    fun clearSlots() { (1..3).forEach { sendKustom(context, it, emptyMap()) } }
    AlertDialog(onDismissRequest = onClose, title = { Text("KWGT data bridge") },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (installed) "KWGT is installed." else "KWGT is unavailable in this Android profile.")
                Text("Sends selected cached city weather and general advice only when you choose Send. No wardrobe, profile, photo or key data is sent.")
                FilterChip(enabled, {
                    enabled = !enabled
                    if (!enabled) {
                        clearSlots()
                        status = "Requested clearing all three KWGT slots."
                    }
                    prefs.edit().putBoolean("enabled", enabled).putString("status", status).apply()
                }, { Text("Enable KWGT sharing") })
                if (enabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..3).forEach { number ->
                            FilterChip(slot == number, { slot = number }, { Text("Slot $number") })
                        }
                    }
                    cities.forEach { place ->
                        FilterChip(chosen == place, {
                            if (chosen != place) sendKustom(context, slot, emptyMap())
                            chosen = place
                            prefs.edit().putString("city.$slot", place.id).apply()
                        }, { Text(place.name) })
                    }
                    FilterChip(weather, {
                        weather = !weather
                        if (!weather) clearSlots()
                        prefs.edit().putBoolean("weather", weather).apply()
                    }, { Text("City weather") })
                    FilterChip(clothing, {
                        clothing = !clothing
                        if (!clothing) clearSlots()
                        prefs.edit().putBoolean("clothing", clothing).apply()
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
                    Text("Formula example: ${'$'}br(wearcast$slot,temp_c)${'$'}")
                    TextButton(enabled = installed && chosen != null && (weather || clothing), onClick = {
                        val place = requireNotNull(chosen)
                        val now = Instant.now()
                        val values = runCatching { kustomValues(place, places.cache(place.id), MasterCatalog.get(context),
                            ActivityRequest(selectedActivity), weather, clothing, now) }.getOrDefault(emptyMap())
                        sendKustom(context, slot, values)
                        status = if (values.isEmpty()) "No cached forecast. Requested clearing this slot."
                            else "Sent slot $slot at $now. Check the KWGT formula preview."
                        prefs.edit().putString("status", status).apply()
                    }) { Text("Send cached data") }
                }
                if (status.isNotBlank()) Text(status)
            }
        })
}
