package com.wearcast.app

import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

data class OfficialAlert(val id: String, val title: String, val issuer: String, val severity: String,
    val effective: Instant?, val expires: Instant, val area: String, val url: String, val instructions: String)

internal enum class AlertPresentation(val label: String) {
    UNAVAILABLE("Feed unavailable"), CLEAR("No active alerts"), NOTICE("Official alert"),
    ADVISORY("Advisory"), WATCH("Watch"), WARNING("Warning"), SEVERE_WARNING("Severe warning")
}

internal fun AlertReading.presentation(): AlertPresentation {
    if (!available) return AlertPresentation.UNAVAILABLE
    return alerts.maxOfOrNull { alert ->
        when {
            alert.title.endsWith(" Watch", ignoreCase = true) -> AlertPresentation.WATCH
            alert.title.endsWith(" Advisory", ignoreCase = true) -> AlertPresentation.ADVISORY
            alert.title.endsWith(" Warning", ignoreCase = true) ->
                if (alert.severity.equals("Severe", ignoreCase = true) ||
                    alert.severity.equals("Extreme", ignoreCase = true)) AlertPresentation.SEVERE_WARNING
                else AlertPresentation.WARNING
            else -> AlertPresentation.NOTICE
        }
    } ?: AlertPresentation.CLEAR
}

interface AlertProvider {
    fun alerts(place: Place, now: Instant): List<OfficialAlert>
}

internal fun activeNwsAlerts(payload: JSONObject, now: Instant): List<OfficialAlert> {
    val entries = payload.getJSONArray("features").objects()
    val cancelled = entries.flatMap { feature ->
        val properties = feature.optJSONObject("properties")
        if (properties?.optString("messageType") !in setOf("Cancel", "Update")) emptyList()
        else properties?.optJSONArray("references")?.objects()?.map { it.optString("identifier") }.orEmpty()
    }.toSet()
    return entries.mapNotNull { feature ->
        val properties = feature.optJSONObject("properties") ?: return@mapNotNull null
        val id = properties.optString("id").ifBlank { feature.optString("id") }
        val expires = parseInstant(properties.optString("expires")) ?: return@mapNotNull null
        if (id.isBlank() || id in cancelled || !expires.isAfter(now) || properties.optString("messageType") == "Cancel") return@mapNotNull null
        val url = feature.optString("id").takeIf { it.startsWith("https://api.weather.gov/alerts/") }
            ?: "https://www.weather.gov/alerts"
        OfficialAlert(id, properties.optString("event", "Weather alert"), properties.optString("senderName", "National Weather Service"),
            properties.optString("severity", "Unknown"), parseInstant(properties.optString("effective")), expires,
            properties.optString("areaDesc"), url, properties.optString("instruction").takeUnless { it == "null" }.orEmpty())
    }.distinctBy { it.id }
}

class NwsAlerts(private val http: WeatherHttp) : AlertProvider {
    override fun alerts(place: Place, now: Instant) =
        activeNwsAlerts(http.get("https://api.weather.gov/alerts/active?point=${place.coordinate()}", WeatherVendor.NWS), now)
}

data class AirQualityReading(val value: Int, val fetched: Long, val standard: String = "US AQI",
    val source: String = "Open-Meteo / CAMS", val details: JSONObject? = null)
interface AirQualityProvider {
    fun at(place: Place): AirQualityReading
}

class OpenMeteoAirQuality(private val http: WeatherHttp,
    private val advancedEnabled: (Place) -> Boolean = { false }) : AirQualityProvider {
    override fun at(place: Place): AirQualityReading {
        val response = http.get("https://air-quality-api.open-meteo.com/v1/air-quality?latitude=${place.lat}&longitude=${place.lon}&current=us_aqi",
            WeatherVendor.OPEN_METEO).getJSONObject("current")
        val value = response.optInt("us_aqi", -1)
        require(value >= 0) { "US AQI unavailable" }
        val extra = if (advancedEnabled(place)) runCatching {
            val fields = airQualityUnits.keys.joinToString(",")
            val hourlyFields = "us_aqi,european_aqi"
            val data = http.get(
                "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=${place.lat}&longitude=${place.lon}&current=$fields&hourly=$hourlyFields&forecast_days=2&timeformat=unixtime",
                WeatherVendor.OPEN_METEO
            )
            verifiedAirQuality(data)
        }.getOrNull() else null
        return AirQualityReading(value, System.currentTimeMillis(), details = extra)
    }
}

data class ComparisonField(val label: String, val unit: String, val first: Double?, val second: Double?, val comparable: Boolean,
    val materialDifference: Boolean, val pairedHours: Int = 0)
data class ComparisonSource(val fetched: Instant?, val issued: Instant?, val stale: Boolean)
data class WeatherComparison(val start: Instant, val overlap: Int, val first: String, val second: String,
    val fields: List<ComparisonField>, val relatedModelsPossible: Boolean,
    val firstSource: ComparisonSource? = null, val secondSource: ComparisonSource? = null) {
    val advice: List<String> get() = buildList {
        if (overlap == 0 || fields.none { it.comparable }) add("Insufficient comparable forecast data.")
        if (fields.any { it.label.startsWith("Rain") && it.materialDifference })
            add("Rain forecasts differ. Consider carrying a waterproof shell if conditions turn wet.")
        if (fields.any { it.label in setOf("Wind", "Gusts") && it.materialDifference })
            add("Wind forecasts differ. Consider a wind-resistant layer for exposed sections.")
        if (overlap > 0 && fields.any { it.comparable } && fields.none { it.materialDifference })
            add("Available forecast summaries broadly agree across the shared hours.")
    }
}

object ForecastComparisonEngine {
    fun compare(first: HourlyForecast, second: HourlyForecast, start: Instant, end: Instant,
        firstLabel: String, secondLabel: String, related: Boolean = true): WeatherComparison {
        val byTime = second.hours.associateBy { it.start }
        val hours = first.hours.filter { it.start < end && it.start.plusSeconds(3600) > start }
            .mapNotNull { left -> byTime[left.start]?.let { left to it } }
        fun metric(label: String, unit: String, threshold: Double, get: (ForecastHour) -> Double?): ComparisonField {
            val paired = hours.mapNotNull { (a, b) -> get(a)?.let { x -> get(b)?.let { y -> x to y } } }
            val left = paired.maxOfOrNull { it.first }
            val right = paired.maxOfOrNull { it.second }
            return ComparisonField(label, unit, left, right, paired.isNotEmpty(),
                paired.any { abs(it.first - it.second) >= threshold }, paired.size)
        }
        return WeatherComparison(start, hours.size, firstLabel, secondLabel, listOf(
            metric("Temperature", "°C", 4.0) { it.temperature },
            metric("Feels like", "°C", 4.0) { it.apparent },
            metric("Rain probability", "%", 25.0) { it.rain },
            metric("Rain amount", "mm/hour", 2.0) { it.precipitationMm },
            metric("Wind", "km/h", 12.0) { it.wind },
            metric("Gusts", "km/h", 15.0) { it.gusts },
            metric("Humidity", "%", 20.0) { it.humidity },
            metric("UV", "", 2.0) { it.uv },
            metric("Visibility", "m", 1500.0) { it.visibility },
            metric("Snow depth", "m", .05) { it.snowDepth }
        ), related)
    }
}

data class EnsembleRange(val hour: Instant, val members: Int, val low: Double, val high: Double)

internal fun ensembleRanges(payload: JSONObject, now: Instant): List<EnsembleRange> {
    val hourly = payload.getJSONObject("hourly")
    val epochs = hourly.getJSONArray("time")
    val members = hourly.keys().asSequence().filter { it.startsWith("temperature_2m_member") }
        .mapNotNull(hourly::optJSONArray).toList()
    return (0 until epochs.length()).asSequence().mapNotNull { index ->
        val hour = Instant.ofEpochSecond(epochs.getLong(index))
        if (hour.isBefore(now)) return@mapNotNull null
        val values = members.map { it.optDouble(index) }.filter { it.isFinite() }
        if (values.size < 2) null else EnsembleRange(hour, values.size, values.min(), values.max())
    }.take(12).toList()
}



private val airQualityUnits = mapOf(
    "european_aqi" to "EAQI", "pm2_5" to "μg/m³", "pm10" to "μg/m³", "carbon_monoxide" to "μg/m³",
    "nitrogen_dioxide" to "μg/m³", "sulphur_dioxide" to "μg/m³", "ozone" to "μg/m³", "dust" to "μg/m³",
    "aerosol_optical_depth" to "", "carbon_dioxide" to "ppm", "methane" to "μg/m³", "ammonia" to "μg/m³",
    "alder_pollen" to "grains/m³", "birch_pollen" to "grains/m³", "grass_pollen" to "grains/m³",
    "mugwort_pollen" to "grains/m³", "olive_pollen" to "grains/m³", "ragweed_pollen" to "grains/m³",
    "us_aqi_pm2_5" to "USAQI", "us_aqi_pm10" to "USAQI", "us_aqi_ozone" to "USAQI",
    "us_aqi_nitrogen_dioxide" to "USAQI", "us_aqi_sulphur_dioxide" to "USAQI", "us_aqi_carbon_monoxide" to "USAQI",
    "european_aqi_pm2_5" to "EAQI", "european_aqi_pm10" to "EAQI", "european_aqi_ozone" to "EAQI",
    "european_aqi_nitrogen_dioxide" to "EAQI", "european_aqi_sulphur_dioxide" to "EAQI"
)

internal fun verifiedAirQuality(data: JSONObject): JSONObject {
    val current = data.getJSONObject("current")
    val units = data.getJSONObject("current_units")
    val result = JSONObject()
    val time = current.optLong("time", 0)
    if (time <= 0 || units.optString("time") != "unixtime") return result
    result.put("valid_epoch", time)
    for ((field, unit) in airQualityUnits) {
        val value = current.number(field)?.takeIf { it >= 0 } ?: continue
        val actualUnit = units.optString(field)
        val unitMatches = units.has(field) && (
            actualUnit == unit ||
                (unit == "USAQI" && actualUnit in setOf("USAQI", "US AQI", "")) ||
                (unit == "EAQI" && actualUnit in setOf("EAQI", "EU AQI", ""))
            )
        if (unitMatches) result.put(field, value)
    }
    val hourly = data.optJSONObject("hourly")
    val hourlyUnits = data.optJSONObject("hourly_units")
    val hourlyTime = hourly?.optJSONArray("time")
    if (hourly != null && hourlyUnits?.optString("time") == "unixtime" && hourlyTime != null && hourlyTime.length() > 0) {
        result.put("hourly_time", hourlyTime)
        hourly.optJSONArray("us_aqi")?.let { result.put("hourly_us_aqi", it) }
        hourly.optJSONArray("european_aqi")?.let { result.put("hourly_european_aqi", it) }
    }
    return result
}
