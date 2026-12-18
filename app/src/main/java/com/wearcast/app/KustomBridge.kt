package com.wearcast.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import java.security.MessageDigest
import java.time.Instant
import java.time.format.DateTimeFormatter
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val KWGT_PACKAGE = "org.kustom.widget"
private const val KUSTOM_ACTION = "org.kustom.action."
private val bridgeLock = Any()
private val kustomFields = listOf("version", "city", "temp_c", "feels_c", "high_c", "low_c",
    "weather_code", "wind_kmh", "gust_kmh", "rain_chance", "humidity", "uv", "aqi", "provider",
    "updated_epoch", "freshness", "units", "base", "middle", "outer", "lower", "footwear", "socks",
    "accessories", "weather_protection", "outfit", "activity", "duration_minutes", "equipment", "precautions",
    "temp_f", "feels_f", "high_f", "low_f", "wind_mph", "gust_mph", "advice_mode",
    "weather_condition", "weather_icon", "advice_epoch", "carry", "weather_precautions", "clothing_timeline",
    "rain_protection", "uv_protection")
private val expandedKustomFields = kustomFields + weatherDetailFields.map { it.key }

internal fun kustomValues(place: Place, cached: CachedWeather, catalog: () -> ClothingCatalog, request: ActivityRequest,
    weather: Boolean, clothing: Boolean, now: Instant,
    adviceMode: RecommendationMode = RecommendationMode.ACTIVITY_WINDOW, advancedWeather: Boolean = false, forecastHours: Int = 0, forecastImperial: Boolean = false, forecastIcons: Boolean = false, windHeading: Int? = null): Map<String, String> {
    val data = JSONObject(cached.json)
    val current = data.optJSONObject("current")
    val forecast = data.hourlyForecast(cached.updated)
    val currentHour = forecast.hours.firstOrNull { it.start <= now && it.start.plusSeconds(3600) > now }
    val currentMode = adviceMode == RecommendationMode.CURRENT_NOW
    val nowWeather = if (currentMode) data.weatherForNow(forecast, now) else null
    val hours = adviceMode.hours(forecast, nowWeather, now, request)
    val daily = data.optJSONObject("daily")
    val today = now.atZone(forecast.zone).toLocalDate()
    val dayIndex = daily?.optJSONArray("time")?.let { times ->
        (0 until times.length()).firstOrNull { times.optString(it) == today.toString() }
    }
    val dayStart = today.atStartOfDay(forecast.zone).toInstant()
    val dayEnd = today.plusDays(1).atStartOfDay(forecast.zone).toInstant()
    val wholeDay = forecast.window(dayStart, java.time.Duration.between(dayStart, dayEnd))
    fun dailyValue(key: String): Double? {
        val supplied = dayIndex?.let { daily?.optJSONArray(key)?.optDouble(it)?.takeIf(Double::isFinite) }
        if (supplied != null) return supplied
        val samples = wholeDay.mapNotNull { it.temperature }
        if (samples.isEmpty() || samples.size != wholeDay.size) return null
        return if (key == "temperature_2m_max") samples.maxOrNull() else samples.minOrNull()
    }
    return buildMap {
        fun putNumber(key: String, value: Number?) { if (value != null) put(key, value.toString()) }
        put("version", "1")
        put("freshness", if (forecast.isStale(now)) "stale" else "current")
        putNumber("updated_epoch", forecast.updated?.epochSecond)
        if (weather) {
            val currentC = if (currentMode) nowWeather?.hour?.temperature
                else current?.number("temperature_2m") ?: currentHour?.temperature
            val apparentC = if (currentMode) nowWeather?.hour?.apparent
                else current?.number("apparent_temperature") ?: currentHour?.apparent
            val windKmh = if (currentMode) nowWeather?.hour?.wind else current?.number("wind_speed_10m") ?: currentHour?.wind
            val gustKmh = if (currentMode) nowWeather?.hour?.gusts else current?.number("wind_gusts_10m") ?: currentHour?.gusts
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
            val weatherCode = if (currentMode) nowWeather?.hour?.code
                else current?.number("weather_code")?.toInt() ?: currentHour?.code
            putNumber("weather_code", weatherCode)
            putNumber("wind_kmh", windKmh)
            putNumber("gust_kmh", gustKmh)
            putNumber("wind_mph", windKmh?.let { it / 1.609344 })
            putNumber("gust_mph", gustKmh?.let { it / 1.609344 })
            putNumber("rain_chance", currentHour?.rain)
            putNumber("humidity", if (currentMode) nowWeather?.hour?.humidity
                else current?.number("relative_humidity_2m") ?: currentHour?.humidity)
            putNumber("uv", currentHour?.uv)
            putNumber("aqi", freshUsAqi(cached.aqi, data.optLong("wc_aqi_updated", 0), now))
            if (weatherCode != null) {
                val daylight = if (currentMode) nowWeather?.hour?.daylight
                    else current?.number("is_day")?.let { it == 1.0 } ?: currentHour?.daylight
                val appearance = weatherVisual(weatherCode, daylight)
                put("weather_condition", appearance.label)
                put("weather_icon", appearance.key)
            }
            put("provider", data.sourceName())
            if (advancedWeather) putAll(weatherDetailValues(data, forecast, cached.aqi, now, windHeading))
            if (forecastHours > 0) putAll(indexedForecastValues(forecast, now, forecastHours, forecastImperial, forecastIcons))
        }
        if (clothing && !forecast.isStale(now) && (hours.isNotEmpty() || adviceMode == RecommendationMode.ACTIVITY_WINDOW)) {
            val engine = RecommendationEngine(catalog())
            val outfit = engine.recommend(request, hours)
            put("advice_mode", adviceMode.label)
            putNumber("advice_epoch", hours.firstOrNull()?.start?.epochSecond)
            val groups = outfit.items.groupBy(CatalogItem::category)
            for ((category, key) in mapOf(ClothingCategory.BASE to "base", ClothingCategory.MIDDLE to "middle",
                ClothingCategory.OUTER to "outer", ClothingCategory.LOWER to "lower", ClothingCategory.FOOTWEAR to "footwear",
                ClothingCategory.SOCKS to "socks", ClothingCategory.ACCESSORY to "accessories", ClothingCategory.EQUIPMENT to "equipment")) {
                put(key, groups[category].orEmpty().joinToString { outfit.label(it) })
            }
            put("activity", request.profile.label)
            putNumber("duration_minutes", request.duration.toMinutes())
            put("weather_protection", groups[ClothingCategory.OUTER].orEmpty().joinToString { outfit.label(it) })
            put("rain_protection", outfit.items.filter { it.properties["water"] != null ||
                it.subcategory == "rain-overlayer" }.joinToString { outfit.label(it) })
            put("uv_protection", outfit.items.filter { it.id in setOf("sun-hat", "sunglasses", "sunscreen", "sun-sleeves") }
                .joinToString { outfit.label(it) })
            put("outfit", outfit.lines().joinToString(" · "))
            put("precautions", outfit.advice.joinToString(" · "))
            if (adviceMode != RecommendationMode.ACTIVITY_WINDOW) {
                val reading = nowWeather ?: data.weatherForNow(forecast, now)
                val preparation = prepareForLater(forecast, reading?.hour, now, request,
                    freshUsAqi(cached.aqi, data.optLong("wc_aqi_updated", 0), now))
                put("carry", preparation.carry.joinToString(" · "))
                put("weather_precautions", preparation.precautions.joinToString(" · "))
                if (adviceMode == RecommendationMode.FULL_DAY) {
                    val timeline = clothingTimeline(hours, forecast, now, engine, request)
                    val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
                    put("clothing_timeline", timeline.joinToString("\n") { period ->
                        val time = period.start.atZone(forecast.zone).format(timeFormat)
                        "$time ${period.period.label} · ${period.outfit.lines().joinToString(" · ")}"
                    })
                }
            }
        }
    }
}

internal fun kustomDispatchKeys(values: Map<String, String>, previous: Set<String>): List<List<String>> {
    val allowed = expandedKustomFields.toSet()
    val current = (kustomFields + values.keys.filter { it in allowed }).distinct()
    val removed = previous.filter { it in allowed && it !in current }
    require(current.size <= 350) { "Select a shorter forecast horizon or fewer fields" }
    val all = current + removed
    return if (all.size <= 350) listOf(all) else listOf(removed, current)
}

private fun sendKustom(context: Context, slot: Int, values: Map<String, String>) {
    val prefs = context.getSharedPreferences("kustomBridge", Context.MODE_PRIVATE)
    val previous = prefs.getStringSet("sentFields.$slot", emptySet()).orEmpty()
    val batches = kustomDispatchKeys(values, previous)
    for (fields in batches) sendKustomVariables(context, "wearcast$slot", fields, values)
    prefs.edit().putStringSet("sentFields.$slot", values.keys.intersect(expandedKustomFields.toSet())).apply()
}

internal fun kustomRevision(values: Map<String, String>): String {
    val payload = JSONArray(expandedKustomFields.map { values[it].orEmpty().replace('$', '＄') })
    val digest = MessageDigest.getInstance("SHA-256").digest(payload.toString().toByteArray())
    return Base64.encodeToString(digest, Base64.NO_WRAP)
}

private fun sendKustomVariables(context: Context, namespace: String, fields: List<String>, values: Map<String, String>) {
    require(fields.size <= 350)
    val estimatedBytes = fields.sumOf { key -> 24 + key.toByteArray(Charsets.UTF_8).size * 2 + values[key].orEmpty().toByteArray(Charsets.UTF_8).size * 2 }
    require(estimatedBytes <= 64 * 1024) { "Widget payload exceeds the conservative sharing limit" }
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
        expandedKustomFields.forEach { put(it, kustomFormula("wearcast$slot", it)) }
        wardrobeFields.forEach { put("Wardrobe · $it", kustomFormula("wearcast_wardrobe", it)) }
    }
}

internal fun kustomFormula(namespace: String, field: String) = "${'$'}br($namespace,$field)${'$'}"

internal fun clearKustomWardrobe(context: Context) = synchronized(bridgeLock) {
    val prefs = context.getSharedPreferences("kustomBridge", Context.MODE_PRIVATE)
    if (!prefs.getBoolean("wardrobeShared", false)) return@synchronized
    sendKustomVariables(context, "wearcast_wardrobe", wardrobeFields, emptyMap())
    prefs.edit().remove("wardrobeShared").apply()
}

private fun kustomReceiver(context: Context) = runCatching {
    context.packageManager.getPackageInfo(KWGT_PACKAGE, 0)
}.getOrNull()?.takeIf { it.applicationInfo?.enabled == true }

private fun kustomBootCount(context: Context): Int? = runCatching {
    Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT)
}.getOrNull()

private fun kustomPayload(context: Context, prefs: android.content.SharedPreferences, place: Place,
                          cache: CachedWeather): Map<String, String> {
    val weather = prefs.getBoolean("weather", true)
    val clothing = prefs.getBoolean("clothing", false)
    if ((!weather && !clothing) || cache.updated <= 0) return emptyMap()
    val activity = ActivityProfile.entries.firstOrNull { it.name == prefs.getString("activity", "") }
        ?: ActivityProfile.EVERYDAY
    return runCatching {
        val placePrefs = PlaceStore(context).prefs
        val root = JSONObject(cache.json)
        if (!placePrefs.getBoolean("weatherAdvanced:${place.id}", false)) { root.remove("wc_advanced_hourly"); root.remove("wc_lightning_15") }
        if (!placePrefs.getBoolean("weatherAirAdvanced:${place.id}", false)) root.remove("wc_air_details")
        val safeCache = cache.copy(json = root.toString())
        val sensitivity = if (clothing) placePrefs.getInt(temperatureSensitivityKey(WardrobeStore.DEFAULT_PROFILE), 0) else 0
        val values = kustomValues(place, safeCache, { MasterCatalog.get(context) }, ActivityRequest(activity, sensitivity = sensitivity, style = if (clothing) placePrefs.personalStyle() else emptySet()), weather, clothing, Instant.now(),
            RecommendationMode.from(prefs.getString("adviceMode", null)), prefs.getBoolean("weatherDetails", false), prefs.getInt("forecastHours", 0), prefs.getBoolean("forecastImperial", false), prefs.getBoolean("forecastIcons", false) && prefs.getInt("forecastHours", 0) <= 12,
            placePrefs.getInt("weatherHeading:${place.id}", -1).takeIf { it in 0..359 })
        if (weather && prefs.getBoolean("weatherDetails", false)) {
            val store = PlaceStore(context)
            values + officialAlertValues(store.prefs.getBoolean("weatherAlerts", false), WeatherRegistry.mayHaveNwsCoverage(place), WeatherRepository.get(context).alertReading(place, fetch = false))
        } else values
    }.getOrDefault(emptyMap())
}

private fun dispatchKustomSlot(context: Context, slot: Int, values: Map<String, String>, manual: Boolean) {
    val prefs = context.getSharedPreferences("kustomBridge", Context.MODE_PRIVATE)
    val receiver = kustomReceiver(context) ?: run {
        if (prefs.contains("revision.$slot")) prefs.edit().remove("revision.$slot").apply()
        return
    }
    val revision = "${kustomBootCount(context)}:${receiver.firstInstallTime}:${receiver.lastUpdateTime}:${kustomRevision(values)}"
    if (!manual && prefs.getString("revision.$slot", null) == revision) return
    val sent = runCatching { sendKustom(context, slot, values) }.isSuccess
    val edit = prefs.edit().putLong("dispatch.time", System.currentTimeMillis())
        .putInt("dispatch.count", (kustomFields + values.keys).distinct().size).putInt("dispatch.slot", slot)
        .putString("status", when {
            !sent -> "Broadcast prepared. Android could not dispatch it."
            values.isEmpty() -> "Empty slot $slot broadcast dispatched. Check KWGT for cleared values."
            else -> "Slot $slot broadcast dispatched. Check KWGT to confirm reception."
        })
    if (sent) edit.putString("revision.$slot", revision)
    edit.apply()
}

internal fun updateKustomFromCache(context: Context, place: Place, cache: CachedWeather) = synchronized(bridgeLock) {
    val prefs = context.getSharedPreferences("kustomBridge", Context.MODE_PRIVATE)
    if (!prefs.getBoolean("enabled", false) || !prefs.getBoolean("auto", false)) return@synchronized
    val slots = (1..3).filter { prefs.getString("city.$it", null) == place.id }
    if (slots.isEmpty()) return@synchronized
    val values = kustomPayload(context, prefs, place, cache)
    slots.forEach { dispatchKustomSlot(context, it, values, manual = false) }
}

internal fun syncKustomFromSavedCities(context: Context, afterBoot: Boolean = false) = synchronized(bridgeLock) {
    val prefs = context.getSharedPreferences("kustomBridge", Context.MODE_PRIVATE)
    if (!prefs.getBoolean("enabled", false) || !prefs.getBoolean("auto", false)) return@synchronized
    // Android 15 may also deliver BOOT_COMPLETED after a force-stopped app is relaunched.
    if (afterBoot && kustomBootCount(context) == null) {
        val edit = prefs.edit()
        (1..3).forEach { edit.remove("revision.$it") }
        edit.apply()
    }
    val store = PlaceStore(context)
    val cityIds = (1..3).mapNotNull { prefs.getString("city.$it", null) }.toSet()
    store.places().filter { it.id in cityIds }.forEach { updateKustomFromCache(context, it, store.cache(it.id)) }
}

class KustomBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                syncKustomFromSavedCities(context.applicationContext, afterBoot = true)
            } finally {
                pending.finish()
            }
        }
    }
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
internal fun KustomStudio(places: PlaceStore, activeActivity: ActivityProfile,
    wardrobe: WardrobeStore, wardrobeProfile: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("kustomBridge", Context.MODE_PRIVATE)
    val cities = remember { places.places() }
    var receiver by remember { mutableStateOf(kustomReceiver(context)) }
    val installed = receiver != null
    var enabled by remember { mutableStateOf(prefs.getBoolean("enabled", false)) }
    var slot by remember { mutableIntStateOf(1) }
    var weather by remember { mutableStateOf(prefs.getBoolean("weather", true)) }
    var clothing by remember { mutableStateOf(prefs.getBoolean("clothing", false)) }
    var weatherDetails by remember { mutableStateOf(prefs.getBoolean("weatherDetails", false)) }
    var forecastIcons by remember { mutableStateOf(prefs.getBoolean("forecastIcons", false)) }
    var forecastImperial by remember { mutableStateOf(prefs.getBoolean("forecastImperial", false)) }
    var forecastHours by remember { mutableIntStateOf(prefs.getInt("forecastHours", 0)) }
    var adviceMode by remember { mutableStateOf(RecommendationMode.from(prefs.getString("adviceMode", null))) }
    var auto by remember { mutableStateOf(prefs.getBoolean("auto", false)) }
    var selectedActivity by remember {
        mutableStateOf(ActivityProfile.entries.firstOrNull { it.name == prefs.getString("activity", "") } ?: activeActivity)
    }
    var status by remember { mutableStateOf(prefs.getString("status", "").orEmpty()) }
    var lastDispatch by remember { mutableStateOf(prefs.getLong("dispatch.time", 0)) }
    var favoritesPreview by remember { mutableStateOf<String?>(null) }
    var showFormulas by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showValues by remember { mutableStateOf(false) }
    var confirmed by remember { mutableStateOf(false) }
    var copiedTest by remember { mutableStateOf(false) }
    val testFormula = kustomFormula("wearcast_test", "status")
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "status") status = prefs.getString("status", "").orEmpty()
            if (key == "dispatch.time") lastDispatch = prefs.getLong("dispatch.time", 0)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    DisposableEffect(context) {
        val lifecycle = (context as? LifecycleOwner)?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) receiver = kustomReceiver(context)
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    val city = cities.firstOrNull { it.id == prefs.getString("city.$slot", null) } ?: cities.firstOrNull()
    var chosen by remember(slot) { mutableStateOf(city) }
    fun clearSlots() {
        val changes = prefs.edit()
        (1..3).forEach { slot -> sendKustom(context, slot, emptyMap()); changes.remove("revision.$slot") }
        changes.apply()
    }
    BackHandler(onBack = onClose)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onClose) { Text("Back to widgets") }
        Text("KWGT Studio", style = MaterialTheme.typography.headlineSmall)
        Text(if (installed) "KWGT installed · ${receiver?.versionName ?: "version unavailable"}" else "KWGT is unavailable in this Android profile.")
        Text("Cached city data stays on this device. Launcher widgets may display it publicly. KWGT can retain values independently. Wardrobe names require separate consent.")
        OutlinedButton(onClick = { showFormulas = true }) { Text("Formula library") }
        Button(enabled = enabled && installed, onClick = {
            confirmed = false
            status = if (runCatching {
                sendKustomVariables(context, "wearcast_test", listOf("status"), mapOf("status" to "WearCast connected"))
            }.isSuccess) "Test broadcast dispatched. Paste the formula in KWGT to check it."
            else "Test broadcast prepared. Android could not dispatch it."
        }) { Text("Test KWGT connection") }
        OutlinedButton(onClick = {
            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("KWGT connection test", testFormula))
            copiedTest = true
        }) { Text(if (copiedTest) "Test formula copied" else "Copy test formula") }
        if (status.startsWith("Test broadcast")) Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (status.startsWith("Test broadcast dispatched") || confirmed) {
            Text("In KWGT, add a Text item and paste the test formula. Its preview should say WearCast connected.")
            OutlinedButton(onClick = { confirmed = true }, enabled = !confirmed) {
                Text(if (confirmed) "Reception confirmed by you" else "I see WearCast connected")
            }
        }
        FilterChip(enabled, {
            synchronized(bridgeLock) {
                enabled = !enabled
                if (enabled && !prefs.contains("auto")) auto = true
                prefs.edit().putBoolean("enabled", enabled).putBoolean("auto", auto).apply()
                if (enabled && prefs.getString("city.$slot", null) == null) chosen?.let {
                    prefs.edit().putString("city.$slot", it.id).apply()
                }
                if (enabled) syncKustomFromSavedCities(context)
                if (!enabled) {
                    clearSlots()
                    clearKustomWardrobe(context)
                    sendKustomVariables(context, "wearcast_test", listOf("status"), emptyMap())
                    confirmed = false
                    status = "Requested clearing the KWGT city and wardrobe variables."
                }
                prefs.edit().putString("status", status).apply()
            }
        }, { Text("Enable KWGT sharing") })
        if (enabled) {
            Button(enabled = installed && chosen != null && (weather || clothing), onClick = {
                val place = requireNotNull(chosen)
                synchronized(bridgeLock) {
                    prefs.edit().putString("city.$slot", place.id).putString("activity", selectedActivity.name).apply()
                    dispatchKustomSlot(context, slot, kustomPayload(context, prefs, place, places.cache(place.id)), manual = true)
                }
            }) { Text("Send cached data") }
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
                            if (chosen != place && !auto) sendKustom(context, slot, emptyMap())
                            chosen = place
                            prefs.edit().putString("city.$slot", place.id).apply()
                            syncKustomFromSavedCities(context)
                        }
                    }, { Text(place.name) })
                }
            }
            Text("Share with KWGT", style = MaterialTheme.typography.titleSmall)
            OutlinedButton(onClick = {
                synchronized(bridgeLock) {
                    weather = true
                    clothing = false
                    prefs.edit().putBoolean("weather", true).putBoolean("clothing", false).apply()
                    clearKustomWardrobe(context)
                    if (!auto) clearSlots()
                    syncKustomFromSavedCities(context)
                }
            }) { Text("Weather only") }
            FilterChip(weather, {
                synchronized(bridgeLock) {
                    weather = !weather
                    prefs.edit().putBoolean("weather", weather).apply()
                    if (!weather && !auto) clearSlots()
                    syncKustomFromSavedCities(context)
                }
            }, { Text("City weather") })
            if (weather) FilterChip(weatherDetails, {
                synchronized(bridgeLock) {
                    weatherDetails = !weatherDetails
                    prefs.edit().putBoolean("weatherDetails", weatherDetails).apply()
                    if (!weatherDetails && !auto) clearSlots()
                    syncKustomFromSavedCities(context)
                }
            }, { Text("Advanced cached weather") })
            if (weather) {
                Text("Cached forecast export", style = MaterialTheme.typography.titleSmall)
                FilterChip(forecastIcons && forecastHours <= 12, {
                    synchronized(bridgeLock) {
                        forecastIcons = !forecastIcons
                        prefs.edit().putBoolean("forecastIcons", forecastIcons).apply()
                        if (!auto) clearSlots()
                        syncKustomFromSavedCities(context)
                    }
                }, { Text("Hourly weather icons (6 or 12 hours)") }, enabled = forecastHours in 6..12)
                if (forecastHours == 24) Text("24-hour export includes time, temperature and rain probability. Choose 6 or 12 hours for icons.", style = MaterialTheme.typography.bodySmall)
                FilterChip(forecastImperial, {
                    synchronized(bridgeLock) {
                        forecastImperial = !forecastImperial
                        prefs.edit().putBoolean("forecastImperial", forecastImperial).apply()
                        if (!auto) clearSlots()
                        syncKustomFromSavedCities(context)
                    }
                }, { Text(if (forecastImperial) "Forecast °F" else "Forecast °C") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 6, 12, 24).forEach { hours ->
                        FilterChip(forecastHours == hours, {
                            synchronized(bridgeLock) {
                                forecastHours = hours
                                prefs.edit().putInt("forecastHours", hours).apply()
                                if (!auto) clearSlots()
                                syncKustomFromSavedCities(context)
                            }
                        }, { Text(if (hours == 0) "Off" else "$hours hours") })
                    }
                }
            }
            FilterChip(clothing, {
                synchronized(bridgeLock) {
                    clothing = !clothing
                    prefs.edit().putBoolean("clothing", clothing).apply()
                    if (!clothing && !auto) clearSlots()
                    syncKustomFromSavedCities(context)
                }
            }, { Text("General outfit and activity advice") })
            if (clothing) {
                RecommendationMode.entries.forEach { mode ->
                    FilterChip(adviceMode == mode, {
                        adviceMode = mode
                        prefs.edit().putString("adviceMode", mode.name).apply()
                        syncKustomFromSavedCities(context)
                    }, { Text(mode.label) })
                }
                ActivityProfileSelector(selectedActivity) { profile ->
                    selectedActivity = profile
                    prefs.edit().putString("activity", profile.name).apply()
                    syncKustomFromSavedCities(context)
                }
            }
            FilterChip(auto, {
                auto = !auto
                synchronized(bridgeLock) {
                    if (auto) chosen?.let { prefs.edit().putString("city.$slot", it.id).apply() }
                    prefs.edit().putBoolean("auto", auto).apply()
                    if (auto) syncKustomFromSavedCities(context)
                }
            }, { Text("Automatic synchronization") })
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
        OutlinedButton(onClick = { showDiagnostics = !showDiagnostics }) {
            Text(if (showDiagnostics) "Hide diagnostics" else "Connection diagnostics")
        }
        if (showDiagnostics) {
            Text("Slot $slot · ${chosen?.name ?: "No saved city"}")
            Text("City weather ${if (weather) "on" else "off"} · General advice ${if (clothing) "on" else "off"}")
            val available = chosen?.let { places.cache(it.id) }
            Text(when {
                available == null || available.updated <= 0 -> "Cached forecast unavailable."
                System.currentTimeMillis() - available.updated > WeatherService.STALE_MILLIS -> "Cached forecast is stale."
                else -> "Cached forecast is current."
            })
            if (lastDispatch > 0) Text("Last city dispatch: ${Instant.ofEpochMilli(lastDispatch)} · slot ${prefs.getInt("dispatch.slot", 0)} · ${prefs.getInt("dispatch.count", 0)} fields")
            OutlinedButton(onClick = { showValues = !showValues }) {
                Text(if (showValues) "Hide cached values" else "Preview shared city values")
            }
            if (showValues && enabled) chosen?.let { city ->
                kustomPayload(context, prefs, city, places.cache(city.id)).forEach { (field, value) ->
                    Text("$field: ${value.ifEmpty { "Unavailable" }}", style = MaterialTheme.typography.bodySmall)
                }
            }
            Text("If KWGT stays blank, check that the slot in its formula matches this slot. Save the widget, then send cached data again.")
        }
        if (status.isNotBlank() && !status.startsWith("Test broadcast")) {
            Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
    if (showFormulas) KustomFormulaDialog(slot, places.prefs.getBoolean("fahrenheit", true), cached = { number ->
        val cityId = if (number == slot) chosen?.id else prefs.getString("city.$number", null)
        cities.firstOrNull { it.id == cityId }?.let { kustomPayload(context, prefs, it, places.cache(it.id)) }.orEmpty()
    }, onClose = { showFormulas = false })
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
