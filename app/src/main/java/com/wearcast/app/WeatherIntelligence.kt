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
    val source: String = "Open-Meteo / CAMS")
interface AirQualityProvider {
    fun at(place: Place): AirQualityReading
}

class OpenMeteoAirQuality(private val http: WeatherHttp) : AirQualityProvider {
    override fun at(place: Place): AirQualityReading {
        val response = http.get("https://air-quality-api.open-meteo.com/v1/air-quality?latitude=${place.lat}&longitude=${place.lon}&current=us_aqi",
            WeatherVendor.OPEN_METEO).getJSONObject("current")
        val value = response.optInt("us_aqi", -1)
        require(value >= 0) { "US AQI unavailable" }
        return AirQualityReading(value, System.currentTimeMillis())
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

