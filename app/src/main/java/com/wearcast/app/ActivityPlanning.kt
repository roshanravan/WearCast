package com.wearcast.app

import java.time.Duration
import java.time.Instant
import java.time.ZoneId

enum class ActivityProfile(val label: String, vararg val variants: String) {
    EVERYDAY("Everyday", "General"),
    WALKING("Walking", "Casual", "Brisk", "Commuting"),
    CYCLING("Cycling", "Road", "Mountain", "Recreational", "Commuting", "E-bike"),
    HIKING("Hiking", "Trail", "Mountain", "Winter"),
    RUNNING("Running", "Jogging", "Endurance", "Trail"),
    CAMPING("Camping", "Daytime", "Overnight"),
    FISHING("Fishing", "Shore", "Boat", "Fly", "Ice"),
    WINTER_SPORTS("Winter sports", "Skiing", "Snowboarding", "Snowshoeing"),
    GOLF("Golf", "Walking", "Cart"),
    OUTDOOR_WORK("Outdoor work", "Light work", "Moderate work", "Heavy work"),
    PHOTOGRAPHY("Photography", "Walking", "Stationary", "Night"),
    LEISURE("Outdoor leisure", "Casual", "Picnic", "Spectating"),
    MOTORCYCLING("Motorcycling", "Urban", "Daily commuting", "Highway", "Long-distance touring", "Sport",
        "Cruiser", "Adventure", "Dual-sport", "Off-road", "Enduro", "Motocross", "Scooter commuting",
        "Electric", "Weekend riding", "Passenger")
}

enum class Exertion { LIGHT, MODERATE, INTENSE }

data class ActivityRequest(
    val profile: ActivityProfile = ActivityProfile.EVERYDAY,
    val variant: String = profile.variants.first(),
    val exertion: Exertion = Exertion.LIGHT,
    val duration: Duration = Duration.ofHours(1),
    val sensitivity: Int = 0,
    val motorcycle: MotorcycleSetup? = null,
    val style: Set<String> = emptySet()
) {
    init {
        require(variant in profile.variants)
        require(!duration.isZero && !duration.isNegative)
    }
}

data class ForecastHour(
    val start: Instant,
    val apparent: Double?,
    val temperature: Double?,
    val rain: Double?,
    val wind: Double?,
    val gusts: Double? = null,
    val windDirection: Double? = null,
    val visibility: Double? = null,
    val uv: Double? = null,
    val humidity: Double? = null,
    val dewPoint: Double? = null,
    val snowDepth: Double? = null,
    val freezingLevel: Double? = null,
    val daylight: Boolean? = null,
    val code: Int? = null,
    val precipitationMm: Double? = null
)

data class HourlyForecast(
    val zone: ZoneId,
    val hours: List<ForecastHour>,
    val updated: Instant?,
    val elevation: Double?,
    val daylight: Map<java.time.LocalDate, Pair<Instant, Instant>> = emptyMap(),
    val freshSeconds: Long = 10800
) {
    fun window(start: Instant, duration: Duration): List<ForecastHour> {
        val end = start.plus(duration)
        val selected = hours.filter { it.start < end && it.start.plusSeconds(3600) > start }
        if (selected.isEmpty() || selected.first().start > start ||
            selected.last().start.plusSeconds(3600) < end ||
            selected.zipWithNext().any { (a, b) -> a.start.plusSeconds(3600) != b.start }
        ) return emptyList()
        return selected
    }

    fun isStale(now: Instant): Boolean = updated == null || updated.plusSeconds(freshSeconds) < now
}

data class ActivityWindow(
    val start: Instant,
    val end: Instant,
    val reasons: List<String>,
    val concerns: List<String>,
    val incomplete: Boolean,
    val stale: Boolean
)

object ActivityPlanner {
    fun assess(forecast: HourlyForecast, request: ActivityRequest, start: Instant, now: Instant, alerts: List<OfficialAlert> = emptyList(), aqi: Int? = null): ActivityWindow? {
        val hours = forecast.window(start, request.duration)
        if (hours.isEmpty()) return null
        val cycling = request.profile == ActivityProfile.CYCLING
        val windLimit = if (cycling) 30 else 40
        val rainLimit = 40
        val end = start.plus(request.duration)
        val daylightBounds = forecast.daylight[start.atZone(forecast.zone).toLocalDate()]
        val wholeWindowDaylight = daylightBounds?.let { start >= it.first && end <= it.second }
            ?: hours.all { it.daylight == true }
        val warnings = alerts.filter { it.expires > start && (it.effective == null || it.effective < end) }
        val concerns = buildList {
            warnings.forEach { add("Official warning · " + it.title) }
            if (aqi != null && aqi > 100) add("Recent US AQI is elevated. Check local guidance before prolonged exertion.")
            if (hours.any { it.precipitationMm?.let { amount -> amount >= 2 } == true }) add("Rain accumulation may affect clothing and footing")
            if (hours.any { it.snowDepth?.let { depth -> depth > .02 } == true }) add("Snow is present at the forecast grid")
            if (hours.any { it.uv?.let { uv -> uv >= 6 } == true }) add("Strong UV exposure during the outing")
            if (hours.any { (it.temperature ?: it.apparent)?.let { temperature -> temperature >= 24 } == true &&
                    it.humidity?.let { humidity -> humidity >= 80 } == true }) add("Warm, humid conditions may increase discomfort")
            val temperatures = hours.mapNotNull { it.apparent ?: it.temperature }
            if (temperatures.isNotEmpty() && temperatures.max() - temperatures.min() >= 8) add("Temperature changes substantially across the outing")
            if (hours.any { (it.code ?: 0) >= 95 }) add("Thunderstorms in the forecast. Check official alerts and plan indoor shelter.")
            if (hours.any { (it.rain ?: 0.0) >= rainLimit }) add("Elevated precipitation chance")
            if (hours.any { (it.gusts ?: it.wind ?: 0.0) >= windLimit }) add("Exposed sections may be windy")
            if (hours.any { (it.visibility ?: Double.MAX_VALUE) < 1000 }) add("Reduced visibility")
            if (hours.any { (it.apparent ?: it.temperature ?: 0.0) >= 35 }) add("High heat exposure")
            if (hours.any { (it.apparent ?: it.temperature ?: 0.0) <= -20 }) add("Very cold conditions")
            if ((daylightBounds != null && !wholeWindowDaylight || hours.any { it.daylight == false }) && request.variant != "Night" && request.variant != "Overnight") add("Part of the window is after dark")
        }
        val stale = forecast.isStale(now)
        val reasons = buildList {
            if (stale || warnings.isNotEmpty()) return@buildList
            if (wholeWindowDaylight) add("Daylight throughout")
            if (hours.all { it.rain != null && it.rain < rainLimit }) add("Lower forecast precipitation chance")
            if (hours.all { it.gusts != null && it.gusts < windLimit }) add("Lower forecast gusts")
        }
        val incomplete = hours.any {
            it.gusts == null || it.rain == null || it.code == null || it.daylight == null ||
                it.visibility == null || (it.apparent == null && it.temperature == null)
        }
        return ActivityWindow(start, start.plus(request.duration), reasons, concerns, incomplete, stale)
    }

    fun suggest(forecast: HourlyForecast, request: ActivityRequest, now: Instant, alerts: List<OfficialAlert> = emptyList(), aqi: Int? = null): List<ActivityWindow> {
        if (forecast.isStale(now)) return emptyList()
        val ranked = forecast.hours.asSequence().map { it.start }.filter { it >= now }
            .filter { start -> alerts.none { alert -> alert.expires > start &&
                (alert.effective == null || alert.effective < start.plus(request.duration)) } }
            .mapNotNull { assess(forecast, request, it, now, alerts, aqi) }
            .sortedWith(compareBy<ActivityWindow> { it.concerns.size }.thenBy { it.incomplete }
                .thenByDescending { it.reasons.size }.thenBy { it.start })
        val selected = mutableListOf<ActivityWindow>()
        for (window in ranked) {
            if (selected.none { it.start < window.end && window.start < it.end }) selected.add(window)
            if (selected.size == 3) break
        }
        return selected
    }
}
