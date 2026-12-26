package com.wearcast.app

import org.json.JSONObject
import java.time.Duration
import java.time.Instant

enum class HazardTier(val label: String, val rank: Int, val colorHex: Long) {
    FAVORABLE("Favorable", 0, 0xFF78C893),
    CAUTION("Caution", 1, 0xFFE7CB78),
    UNFAVORABLE("Unfavorable", 2, 0xFFED8373),
    DISQUALIFYING("Disqualifying / Alert", 3, 0xFF9C4160),
    UNKNOWN("Unknown", -1, 0xFF5D6C70)
}

data class HourlyHazardRow(
    val start: Instant,
    val air: HazardTier,
    val uv: HazardTier,
    val rain: HazardTier,
    val wind: HazardTier,
    val thermal: HazardTier,
    val alerts: HazardTier,
    val overall: HazardTier,
    val reasons: List<String>,
    val missingFields: List<String>,
    val daylight: Boolean?
)

data class OutdoorWindowCandidate(
    val start: Instant,
    val end: Instant,
    val duration: Duration,
    val worstTier: HazardTier,
    val cautionHours: Int,
    val missingCount: Int,
    val daylightFull: Boolean,
    val reasons: List<String>,
    val concerns: List<String>,
    val label: String
)

data class OutdoorActivityPlan(
    val hourlyRows: List<HourlyHazardRow>,
    val bestWindow: OutdoorWindowCandidate?,
    val alternateWindows: List<OutdoorWindowCandidate>,
    val statusSummary: String,
    val coverageNote: String,
    val hasDisqualifyingAlert: Boolean
)

object OutdoorActivityAdvisor {
    /**
     * Reads optional hourly US AQI series from cached `wc_air_details.hourly_us_aqi` if present and aligned.
     */
    internal fun hourlyUsAqiMap(root: JSONObject): Map<Long, Int> {
        val air = root.optJSONObject("wc_air_details") ?: return emptyMap()
        val times = air.optJSONArray("hourly_time") ?: return emptyMap()
        val values = air.optJSONArray("hourly_us_aqi") ?: return emptyMap()
        return buildMap {
            val count = minOf(times.length(), values.length())
            for (i in 0 until count) {
                val epoch = times.optLong(i, 0L)
                val v = values.optDouble(i, Double.NaN)
                if (epoch > 0L && v.isFinite() && v >= 0.0) put(epoch, v.toInt())
            }
        }
    }

    fun evaluate(
        root: JSONObject,
        forecast: HourlyForecast,
        request: ActivityRequest,
        now: Instant,
        alerts: List<OfficialAlert> = emptyList(),
        rawUsAqi: Int = -1,
        audiences: Set<EnvironmentalAudience> = setOf(EnvironmentalAudience.GENERAL_ADULT),
        horizonHours: Int = 24
    ): OutdoorActivityPlan {
        if (forecast.isStale(now)) {
            return OutdoorActivityPlan(
                hourlyRows = emptyList(),
                bestWindow = null,
                alternateWindows = emptyList(),
                statusSummary = "Insufficient data — cached forecast is stale. Refresh to evaluate outdoor windows.",
                coverageNote = "Stale cached forecast",
                hasDisqualifyingAlert = false
            )
        }

        val sensitive = audiences.any {
            it in setOf(
                EnvironmentalAudience.INFANT_UNDER_2,
                EnvironmentalAudience.CHILD_TEEN,
                EnvironmentalAudience.OLDER_ADULT,
                EnvironmentalAudience.PREGNANCY,
                EnvironmentalAudience.POLLUTION_SENSITIVE,
                EnvironmentalAudience.CAREGIVER_FAMILY
            )
        }
        val intense = request.exertion == Exertion.INTENSE ||
            request.profile in setOf(ActivityProfile.RUNNING, ActivityProfile.CYCLING, ActivityProfile.OUTDOOR_WORK)
        val wantsDaylight = request.variant !in setOf("Night", "Overnight")

        val airUpdated = root.optLong("wc_aqi_updated", 0L)
        val airFresh = airUpdated > 0L && (now.toEpochMilli() - airUpdated) in 0..WeatherService.STALE_MILLIS
        val hourlyAqi = if (airFresh) hourlyUsAqiMap(root) else emptyMap()
        val currentAqi = freshUsAqi(rawUsAqi, airUpdated, now)
        val upcoming = forecast.hours
            .filter { it.start.plusSeconds(3600).isAfter(now) }
            .take(horizonHours.coerceIn(1, 48))

        if (upcoming.isEmpty()) {
            return OutdoorActivityPlan(
                hourlyRows = emptyList(),
                bestWindow = null,
                alternateWindows = emptyList(),
                statusSummary = "Insufficient forecast coverage for this horizon.",
                coverageNote = "0 hourly intervals available",
                hasDisqualifyingAlert = false
            )
        }

        val windCaution = when (request.profile) {
            ActivityProfile.CYCLING -> 24.0
            ActivityProfile.MOTORCYCLING -> 30.0
            else -> 32.0
        }
        val windUnfavorable = when (request.profile) {
            ActivityProfile.CYCLING -> 38.0
            else -> 50.0
        }

        val rows = upcoming.map { hour ->
            val end = hour.start.plusSeconds(3600)
            val reasons = mutableListOf<String>()
            val missing = mutableListOf<String>()

            // Alerts tier
            val hourAlerts = alerts.filter { it.expires.isAfter(hour.start) && (it.effective == null || it.effective.isBefore(end)) }
            val alertTier = when {
                hourAlerts.any {
                    it.severity.equals("Extreme", true) || it.severity.equals("Severe", true) ||
                        it.title.contains("Warning", true)
                } -> {
                    reasons += "Official warning: ${hourAlerts.first().title}"
                    HazardTier.DISQUALIFYING
                }
                hourAlerts.isNotEmpty() -> {
                    reasons += "Official advisory: ${hourAlerts.first().title}"
                    HazardTier.UNFAVORABLE
                }
                else -> HazardTier.FAVORABLE
            }

            // Air tier (hourly modeled series, or current modeled AQI for the immediate active hour only)
            val aqiForHour = hourlyAqi[hour.start.epochSecond]
                ?: currentAqi.takeIf { hour.start <= now && end > now }
            val airTier = when {
                aqiForHour == null -> {
                    missing += "Air quality"
                    HazardTier.UNKNOWN
                }
                aqiForHour >= 201 -> {
                    reasons += "Very Unhealthy / Hazardous US AQI ($aqiForHour)"
                    HazardTier.DISQUALIFYING
                }
                aqiForHour >= 151 -> {
                    reasons += "Unhealthy US AQI ($aqiForHour)"
                    HazardTier.UNFAVORABLE
                }
                aqiForHour >= 101 -> {
                    reasons += "US AQI $aqiForHour (Sensitive groups)"
                    if (sensitive || intense) HazardTier.UNFAVORABLE else HazardTier.CAUTION
                }
                aqiForHour >= 51 -> {
                    if (sensitive) HazardTier.CAUTION else HazardTier.FAVORABLE
                }
                else -> HazardTier.FAVORABLE
            }

            // UV tier
            val uvTier = when {
                hour.daylight == false -> HazardTier.FAVORABLE
                hour.uv == null -> {
                    missing += "UV"
                    HazardTier.UNKNOWN
                }
                hour.uv >= 11.0 -> {
                    reasons += "Extreme UV (${hour.uv.toInt()})"
                    HazardTier.UNFAVORABLE
                }
                hour.uv >= 8.0 -> {
                    reasons += "Very High UV (${hour.uv.toInt()})"
                    HazardTier.UNFAVORABLE
                }
                hour.uv >= 6.0 -> {
                    reasons += "High UV (${hour.uv.toInt()})"
                    HazardTier.CAUTION
                }
                else -> HazardTier.FAVORABLE
            }

            // Rain / storm / freezing rain tier
            val rainTier = when {
                hour.hasThunderstorm() -> {
                    reasons += "Thunderstorms indicated"
                    HazardTier.DISQUALIFYING
                }
                hour.hasFreezingRain() -> {
                    reasons += "Freezing rain indicated"
                    HazardTier.DISQUALIFYING
                }
                hour.rain == null && hour.precipitationMm == null && hour.code == null -> {
                    missing += "Precipitation"
                    HazardTier.UNKNOWN
                }
                hour.hasHeavyRain() || (hour.rain ?: 0.0) >= 70.0 || (hour.precipitationMm ?: 0.0) >= 4.0 -> {
                    reasons += "Heavy or likely precipitation"
                    HazardTier.UNFAVORABLE
                }
                hour.hasPrecipitation() || (hour.rain ?: 0.0) >= 35.0 -> {
                    reasons += "Possible precipitation"
                    HazardTier.CAUTION
                }
                else -> HazardTier.FAVORABLE
            }

            // Wind tier
            val peakWind = hour.peakWind()
            val windTier = when {
                peakWind == null -> {
                    missing += "Wind"
                    HazardTier.UNKNOWN
                }
                peakWind >= windUnfavorable -> {
                    reasons += "Strong gusts (${peakWind.toInt()} km/h)"
                    HazardTier.UNFAVORABLE
                }
                peakWind >= windCaution -> {
                    reasons += "Breezy (${peakWind.toInt()} km/h)"
                    HazardTier.CAUTION
                }
                else -> HazardTier.FAVORABLE
            }

            // Thermal tier
            val feels = hour.apparent ?: hour.temperature
            val thermalTier = when {
                feels == null -> {
                    missing += "Temperature"
                    HazardTier.UNKNOWN
                }
                feels >= 38.0 || feels <= -25.0 -> {
                    reasons += "Extreme thermal stress (${feels.toInt()} °C)"
                    HazardTier.DISQUALIFYING
                }
                feels >= 33.0 || feels <= -15.0 -> {
                    reasons += "High thermal stress (${feels.toInt()} °C)"
                    HazardTier.UNFAVORABLE
                }
                feels >= 29.0 || feels <= -5.0 -> {
                    reasons += "Thermal caution (${feels.toInt()} °C)"
                    HazardTier.CAUTION
                }
                else -> HazardTier.FAVORABLE
            }

            val knownTiers = listOf(alertTier, airTier, uvTier, rainTier, windTier, thermalTier).filter { it != HazardTier.UNKNOWN }
            val overall = when {
                knownTiers.isEmpty() -> HazardTier.UNKNOWN
                knownTiers.any { it == HazardTier.DISQUALIFYING } -> HazardTier.DISQUALIFYING
                knownTiers.any { it == HazardTier.UNFAVORABLE } -> HazardTier.UNFAVORABLE
                knownTiers.any { it == HazardTier.CAUTION } -> HazardTier.CAUTION
                missing.size >= 3 -> HazardTier.UNKNOWN
                else -> HazardTier.FAVORABLE
            }
            HourlyHazardRow(hour.start, airTier, uvTier, rainTier, windTier, thermalTier, alertTier, overall, reasons.distinct(), missing, hour.daylight)
        }

        // Evaluate contiguous windows matching requested duration
        val neededHours = ((request.duration.toMinutes() + 59) / 60).toInt().coerceAtLeast(1)
        val candidates = mutableListOf<OutdoorWindowCandidate>()
        for (i in 0..rows.size - neededHours) {
            val slice = rows.subList(i, i + neededHours)
            val contiguous = slice.zipWithNext().all { (a, b) -> a.start.plusSeconds(3600) == b.start }
            if (!contiguous) continue
            // Severe/disqualifying hazard anywhere in the window disqualifies the entire window (never averaged away!)
            if (slice.any { it.overall == HazardTier.DISQUALIFYING }) continue
            // If every hour is unknown/missing, cannot recommend
            if (slice.all { it.overall == HazardTier.UNKNOWN }) continue

            val worst = slice.filter { it.overall != HazardTier.UNKNOWN }.maxByOrNull { it.overall.rank }?.overall ?: HazardTier.UNKNOWN
            val cautions = slice.count { it.overall == HazardTier.CAUTION || it.overall == HazardTier.UNFAVORABLE }
            val missingTotal = slice.sumOf { it.missingFields.size }
            val daylightFull = slice.all { it.daylight == true }
            val concerns = slice.flatMap { it.reasons }.distinct()
            val reasons = buildList {
                if (worst == HazardTier.FAVORABLE) add("Comparatively favorable across available forecast fields")
                if (daylightFull && wantsDaylight) add("Daylight throughout window")
                if (slice.all { it.rain == HazardTier.FAVORABLE }) add("Low forecast rain chance")
                if (slice.all { it.wind == HazardTier.FAVORABLE }) add("Lower forecast wind")
                if (slice.all { it.air == HazardTier.FAVORABLE }) add("Favorable modeled air quality")
                if (missingTotal > 0) add("Some environmental fields unavailable for part of this window")
            }
            val label = when (worst) {
                HazardTier.FAVORABLE -> "Comparatively favorable forecast window"
                HazardTier.CAUTION -> "Comparatively better window (use caution)"
                else -> "Limited window (elevated hazards present)"
            }
            candidates += OutdoorWindowCandidate(
                start = slice.first().start,
                end = slice.first().start.plus(request.duration),
                duration = request.duration,
                worstTier = worst,
                cautionHours = cautions,
                missingCount = missingTotal,
                daylightFull = daylightFull,
                reasons = reasons,
                concerns = concerns,
                label = label
            )
        }

        // Strict lexicographic ordering:
        // 1. Lowest worst severity rank (Favorable < Caution < Unfavorable)
        // 2. Fewer caution/unfavorable hours
        // 3. Fewer missing fields
        // 4. Daylight preference (if applicable)
        // 5. Chronological tie-break
        val ranked = candidates
            .filter { it.worstTier != HazardTier.UNFAVORABLE || it.concerns.isEmpty() }
            .sortedWith(
                compareBy<OutdoorWindowCandidate> { it.worstTier.rank }
                    .thenBy { it.cautionHours }
                    .thenBy { it.missingCount }
                    .thenBy { if (wantsDaylight && !it.daylightFull) 1 else 0 }
                    .thenBy { it.start }
            )

        val nonOverlapping = mutableListOf<OutdoorWindowCandidate>()
        for (candidate in ranked) {
            if (nonOverlapping.none { it.start < candidate.end && candidate.start < it.end }) {
                nonOverlapping += candidate
            }
            if (nonOverlapping.size == 3) break
        }

        val hasAlert = rows.any { it.alerts == HazardTier.DISQUALIFYING }
        val best = nonOverlapping.firstOrNull()
        val statusSummary = when {
            hasAlert && best == null -> "No qualifying outdoor window — active official alerts or severe hazards cover the available horizon."
            best == null -> "No qualifying outdoor window found for ${request.duration.toMinutes()} min based on available forecast data."
            else -> "${best.label}. Relative forecast comparison only — not a guarantee of safety."
        }
        val aqiCovered = rows.count { it.air != HazardTier.UNKNOWN }
        val coverageNote = "${rows.size} forecast hours evaluated · hourly modeled AQI available for $aqiCovered/${rows.size} hours."

        return OutdoorActivityPlan(
            hourlyRows = rows,
            bestWindow = best,
            alternateWindows = nonOverlapping.drop(1),
            statusSummary = statusSummary,
            coverageNote = coverageNote,
            hasDisqualifyingAlert = hasAlert
        )
    }
}
