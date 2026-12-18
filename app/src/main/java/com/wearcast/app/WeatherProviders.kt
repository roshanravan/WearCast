package com.wearcast.app

import java.time.Instant
import java.time.ZoneId
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

enum class WeatherVendor(val label: String, val attribution: String) {
    OPEN_METEO("Open-Meteo", "Open-Meteo · CC BY 4.0"),
    NWS("NOAA/NWS", "NOAA National Weather Service")
}

data class WeatherChoice(val id: String, val label: String, val vendor: WeatherVendor, val scope: String,
    val model: String? = null, val regional: Boolean = false) {
    val sourceLabel get() = if (vendor == WeatherVendor.NWS) vendor.label else "${vendor.label} · $label"
    fun eligible(place: Place): Boolean = when (id) {
        "nws" -> WeatherRegistry.mayHaveNwsCoverage(place)
        "hrrr" -> place.lat in 21.0..53.0 && place.lon in -126.0..-60.0
        else -> true
    }
}

object WeatherRegistry {
    val best = WeatherChoice("best", "Best Match", WeatherVendor.OPEN_METEO, "Global · model selected by Open-Meteo")
    val nws = WeatherChoice("nws", "Hourly forecast", WeatherVendor.NWS, "US and supported territories · grid coverage confirmed by NWS")
    private fun model(id: String, label: String, api: String, scope: String = "Global") =
        WeatherChoice(id, label, WeatherVendor.OPEN_METEO, scope, api, scope != "Global")
    val choices = listOf(
        best, nws,
        model("ecmwf", "ECMWF IFS", "ecmwf_ifs025"),
        model("gfs", "NOAA GFS", "ncep_gfs_global"),
        model("hrrr", "NOAA HRRR", "ncep_hrrr_conus", "Contiguous US · short horizon"),
        model("icon", "DWD ICON Global", "icon_global"),
        model("gem", "Canadian GEM Global", "cmc_gem_gdps"),
        model("jma", "JMA GSM", "jma_gsm"),
        model("arpege", "Météo-France ARPEGE World", "meteofrance_arpege_world"),
        model("ukmo", "UK Met Office Global", "ukmo_global_deterministic_10km")
    )
    fun choice(id: String?) = choices.firstOrNull { it.id == id }
    fun mayHaveNwsCoverage(place: Place): Boolean = with(place) {
        (lat in 23.0..50.0 && lon in -126.0..-65.0) ||
            (lat in 50.0..72.0 && (lon <= -129.0 || lon >= 172.0)) ||
            (lat in 18.0..23.0 && lon in -162.0..-153.0) ||
            (lat in 16.0..20.0 && lon in -69.0..-63.0) ||
            (lat in 12.0..22.0 && lon in 143.0..147.0) ||
            (lat in -16.0..-13.0 && lon in -172.0..-167.0)
    }
}

class WeatherSelection(private val store: PlaceStore) {
    fun preferred(place: Place): WeatherChoice {
        val global = store.prefs.getString("weatherPreference", null)
        val local = store.prefs.getString("weatherPreference:${place.id}", null)
        return WeatherRegistry.choice(local ?: global) ?: WeatherRegistry.best
    }
    fun primary(place: Place) = preferred(place).takeIf { it.eligible(place) } ?: WeatherRegistry.best
}

object WeatherFallback {
    fun secondary(primary: WeatherChoice, place: Place, enabled: Boolean): WeatherChoice? {
        if (!enabled) return null
        val alternative = if (primary.vendor == WeatherVendor.NWS) WeatherRegistry.best else WeatherRegistry.nws
        return alternative.takeIf { it.eligible(place) }
    }
}

data class ProviderForecast(val payload: JSONObject, val issued: Instant? = null)
interface WeatherProvider {
    val vendor: WeatherVendor
    fun forecast(place: Place, choice: WeatherChoice): ProviderForecast
}

class OpenMeteoProvider(private val http: WeatherHttp,
    private val advancedEnabled: (Place) -> Boolean = { false }) : WeatherProvider {
    override val vendor = WeatherVendor.OPEN_METEO
    override fun forecast(place: Place, choice: WeatherChoice): ProviderForecast {
        val model = choice.model?.let { "&models=$it" }.orEmpty()
        val url = "https://api.open-meteo.com/v1/forecast?latitude=${place.lat}&longitude=${place.lon}&timezone=auto&forecast_days=7&timeformat=unixtime$model"
        val current = "temperature_2m,apparent_temperature,weather_code,is_day,wind_speed_10m,precipitation"
        val hourly = "temperature_2m,apparent_temperature,relative_humidity_2m,precipitation_probability,precipitation,weather_code,wind_speed_10m,uv_index,wind_gusts_10m,wind_direction_10m,visibility,dew_point_2m,snow_depth,freezing_level_height,is_day"
        val core = normalizeOpenMeteo(http.get("$url&current=$current&hourly=$hourly&daily=sunrise,sunset", vendor))
        if (advancedEnabled(place)) {
            val optional = runCatching {
                val fields = advancedOpenMeteoUnits.keys.filter { it != "snowfall_height" || choice.id in setOf("best", "icon") }.joinToString(",")
                verifiedAdvancedHourly(http.get("$url&hourly=$fields", vendor))
            }.getOrNull()
            if (optional != null) core.put("wc_advanced_hourly", optional)
            // Lightning potential is documented for the Central European 15-minute model family.
            // Keep the user-selected Best Match route and never force a different regional model.
            if (choice.id == "best" && place.lat in 43.0..57.0 && place.lon in 3.0..19.0) runCatching {
                val lightningUrl = "https://api.open-meteo.com/v1/forecast?latitude=${place.lat}&longitude=${place.lon}&timezone=auto&timeformat=unixtime&minutely_15=lightning_potential&forecast_minutely_15=48"
                val lightning = http.get(lightningUrl, vendor)
                if (lightning.optJSONObject("minutely_15_units")?.optString("lightning_potential") == "J/kg")
                    lightning.optJSONObject("minutely_15")?.let { core.put("wc_lightning_15", it) }
            }
        }
        return ProviderForecast(core)
    }
}

internal fun normalizeOpenMeteo(raw: JSONObject): JSONObject {
    val zone = ZoneId.of(raw.getString("timezone"))
    val result = JSONObject(raw.toString())
    val current = result.optJSONObject("current")
    if (current != null && !current.isNull("time")) {
        current.put("epoch_time", current.getLong("time"))
        current.put("time", Instant.ofEpochSecond(current.getLong("time")).atZone(zone).toLocalDateTime().toString())
    }
    val hourly = result.getJSONObject("hourly")
    val epoch = hourly.getJSONArray("time")
    hourly.put("epoch_time", epoch)
    // Open-Meteo reports these accumulated or maximum values at the end of the preceding hour.
    // The shared model stores the value at the start of the covered interval.
    for (field in listOf("precipitation", "precipitation_probability", "wind_gusts_10m", "rain", "showers", "snowfall", "shortwave_radiation", "direct_radiation", "diffuse_radiation", "sunshine_duration")) {
        val reported = hourly.optJSONArray(field) ?: continue
        hourly.put(field, JSONArray((0 until epoch.length()).map { index ->
            if (index + 1 < epoch.length() && epoch.getLong(index + 1) - epoch.getLong(index) == 3600L)
                reported.opt(index + 1) ?: JSONObject.NULL else JSONObject.NULL
        }))
    }
    hourly.put("time", JSONArray((0 until epoch.length()).map {
        Instant.ofEpochSecond(epoch.getLong(it)).atZone(zone).toLocalDateTime().toString()
    }))
    return result
}

internal fun JSONArray.objects(): List<JSONObject> = (0 until length()).mapNotNull(::optJSONObject)

internal fun parseInstant(value: String): Instant? = runCatching { java.time.OffsetDateTime.parse(value).toInstant() }.getOrNull()

internal fun canonicalHourly(zone: ZoneId, hours: List<ForecastHour>): JSONObject {
    val hourly = JSONObject()
    fun column(key: String, get: (ForecastHour) -> Any?) {
        hourly.put(key, JSONArray(hours.map { get(it) ?: JSONObject.NULL }))
    }
    column("time") { it.start.atZone(zone).toLocalDateTime().toString() }
    column("epoch_time") { it.start.epochSecond }
    column("temperature_2m") { it.temperature }
    column("apparent_temperature") { it.apparent }
    column("precipitation_probability") { it.rain }
    column("precipitation") { it.precipitationMm }
    column("wind_speed_10m") { it.wind }
    column("wind_gusts_10m") { it.gusts }
    column("wind_direction_10m") { it.windDirection }
    column("visibility") { it.visibility }
    column("uv_index") { it.uv }
    column("relative_humidity_2m") { it.humidity }
    column("dew_point_2m") { it.dewPoint }
    column("snow_depth") { it.snowDepth }
    column("freezing_level_height") { it.freezingLevel }
    column("is_day") { it.daylight?.let { value -> if (value) 1 else 0 } }
    column("weather_code") { it.code }
    return hourly
}

internal fun ForecastHour.toCurrent(zone: ZoneId): JSONObject = JSONObject()
    .put("time", start.atZone(zone).toLocalDateTime().toString()).put("epoch_time", start.epochSecond)
    .put("temperature_2m", temperature)
    .put("apparent_temperature", apparent).put("weather_code", code).put("wind_speed_10m", wind)
    .put("is_day", daylight?.let { if (it) 1 else 0 })

internal fun Place.coordinate(): String = "${(lat * 10000).roundToInt() / 10000.0},${(lon * 10000).roundToInt() / 10000.0}"



private val advancedOpenMeteoUnits = mapOf(
    "pressure_msl" to "hPa", "surface_pressure" to "hPa", "cloud_cover" to "%", "cloud_cover_low" to "%",
    "cloud_cover_mid" to "%", "cloud_cover_high" to "%", "rain" to "mm", "showers" to "mm",
    "snowfall" to "cm", "shortwave_radiation" to "W/m²", "direct_radiation" to "W/m²", "diffuse_radiation" to "W/m²",
    "uv_index_clear_sky" to "", "sunshine_duration" to "s", "snowfall_height" to "m", "cape" to "J/kg",
    "wind_speed_80m" to "km/h", "wind_speed_120m" to "km/h", "wind_speed_180m" to "km/h",
    "wind_direction_80m" to "°", "wind_direction_120m" to "°", "wind_direction_180m" to "°"
)

internal fun verifiedAdvancedHourly(raw: JSONObject): JSONObject {
    val verified = normalizeOpenMeteo(raw).getJSONObject("hourly")
    val units = raw.getJSONObject("hourly_units")
    val result = JSONObject().put("epoch_time", verified.getJSONArray("epoch_time"))
    for ((field, unit) in advancedOpenMeteoUnits) {
        val series = verified.optJSONArray(field) ?: continue
        if (units.has(field) && units.optString(field) == unit) result.put(field, series)
    }
    return result
}
