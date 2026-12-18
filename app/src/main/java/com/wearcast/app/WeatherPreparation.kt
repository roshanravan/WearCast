package com.wearcast.app

import java.time.Instant

enum class RecommendationMode(val label: String) {
    ACTIVITY_WINDOW("Activity window"), CURRENT_NOW("What to Wear Now"), FULL_DAY("Full day");

    internal fun hours(forecast: HourlyForecast, current: CurrentWeather?, now: Instant, request: ActivityRequest) =
        when (this) {
            ACTIVITY_WINDOW -> forecast.window(now, request.duration)
            CURRENT_NOW -> listOfNotNull(current?.hour)
            FULL_DAY -> forecast.byLocalDay()[now.atZone(forecast.zone).toLocalDate()].orEmpty()
        }

    companion object {
        fun from(value: String?) = entries.firstOrNull { it.name == value } ?: ACTIVITY_WINDOW
    }
}

private val rainyCodes = setOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99)
private val thunderstormCodes = setOf(95, 96, 99)
private val freezingRainCodes = setOf(56, 57, 66, 67)
private val heavyRainCodes = setOf(55, 65, 82)
private val snowCodes = setOf(71, 73, 75, 77, 85, 86)

internal fun ForecastHour.hasPrecipitation(): Boolean =
    code in rainyCodes || (precipitationMm ?: 0.0) > 0

internal fun ForecastHour.hasThunderstorm(): Boolean = code in thunderstormCodes
internal fun ForecastHour.hasFreezingRain(): Boolean = code in freezingRainCodes
internal fun ForecastHour.hasHeavyRain(): Boolean = code in heavyRainCodes
internal fun ForecastHour.hasSnow(): Boolean = code in snowCodes || (snowDepth ?: 0.0) > 0.02
internal fun ForecastHour.peakWind(): Double? = listOfNotNull(wind, gusts).maxOrNull()

internal data class WeatherPreparation(val carry: List<String>, val precautions: List<String>)

internal enum class ClothingPeriod(val label: String) {
    MORNING("Morning"), AFTERNOON("Afternoon"), EVENING("Evening"), NIGHT("Night");

    companion object {
        fun at(hour: Int) = when (hour) {
            in 6..10 -> MORNING
            in 11..15 -> AFTERNOON
            in 16..20 -> EVENING
            else -> NIGHT
        }
    }
}

internal data class ClothingPeriodAdvice(val period: ClothingPeriod, val start: Instant, val end: Instant, val outfit: Outfit)

internal fun clothingTimeline(
    hours: List<ForecastHour>, forecast: HourlyForecast, now: Instant,
    engine: RecommendationEngine, request: ActivityRequest
): List<ClothingPeriodAdvice> {
    val intervals = mutableListOf<MutableList<ForecastHour>>()
    fun period(hour: ForecastHour) = ClothingPeriod.at(hour.start.atZone(forecast.zone).hour)
    for (hour in hours) {
        if (now >= hour.start.plusSeconds(3600)) continue
        val latest = intervals.lastOrNull()
        val prior = latest?.lastOrNull()
        if (latest != null && prior != null && prior.start.plusSeconds(3600) == hour.start && period(prior) == period(hour)) {
            latest.add(hour)
        } else {
            intervals.add(mutableListOf(hour))
        }
    }
    return intervals.map { interval ->
        val first = interval.first()
        ClothingPeriodAdvice(period(first), first.start, interval.last().start.plusSeconds(3600), engine.recommend(request, interval))
    }
}

internal fun prepareForLater(
    forecast: HourlyForecast, current: ForecastHour?, now: Instant,
    request: ActivityRequest = ActivityRequest(), aqi: Int? = null
): WeatherPreparation {
    if (forecast.isStale(now)) return WeatherPreparation(emptyList(), emptyList())
    val localDate = now.atZone(forecast.zone).toLocalDate()
    val later = forecast.hours.filter { it.start > now && it.start.atZone(forecast.zone).toLocalDate() == localDate }
    val conditions = listOfNotNull(current) + later
    val storm = current?.hasThunderstorm() == true || later.any(ForecastHour::hasThunderstorm)
    val wetHours = later.filter { it.hasPrecipitation() || (it.rain ?: 0.0) >= 40 }
    val freezing = current?.hasFreezingRain() == true || later.any(ForecastHour::hasFreezingRain)
    val umbrella = request.profile in setOf(ActivityProfile.EVERYDAY, ActivityProfile.WALKING) &&
        wetHours.isNotEmpty() && wetHours.all { hour ->
            hour.peakWind()?.let { it < 25 } == true &&
                !hour.hasHeavyRain() && !hour.hasFreezingRain()
        }
    val currentUv = current?.takeIf { it.daylight != false }?.uv
    val laterUv = later.filter { it.daylight != false }.mapNotNull(ForecastHour::uv).maxOrNull()
    val heat = conditions.any { (it.apparent ?: it.temperature ?: 0.0) >= 35 }
    val strongWind = conditions.any { (it.peakWind() ?: 0.0) >= 50 }
    val reducedVisibility = conditions.any { it.visibility?.let { metres -> metres in 0.0..1000.0 } == true }
    val snowy = conditions.any(ForecastHour::hasSnow)
    val carry = buildList {
        if (wetHours.isNotEmpty() && current?.hasPrecipitation() != true && !storm && !freezing) {
            add(if (umbrella) "Pack a compact umbrella or waterproof shell for possible rain later today."
                else "Pack a waterproof shell for possible rain later today.")
        }
        if (laterUv != null && laterUv >= 3 && (currentUv ?: 0.0) < 3)
            add("Pack a hat, UV-protective sunglasses and broad-spectrum sunscreen for later today.")
        if (heat) add("Carry drinking water if you will be outdoors.")
    }
    val precautions = buildList {
        if (storm) add("Thunderstorms are indicated. Check official local alerts and move indoors if you hear thunder.")
        if (freezing) add("Freezing rain is indicated. Check local ice advisories and postpone travel if routes are unsafe.")
        if (snowy && !freezing) add("Snow or snow cover is indicated. Choose footwear with suitable traction and check route conditions.")
        if (strongWind) add("Strong wind is indicated. Use a secured wind-resistant layer and reassess exposed routes.")
        if (reducedVisibility) add("Visibility may be reduced. Use visible layers or lighting if you must go out and reassess your route.")
        if (current?.hasHeavyRain() == true) add("Heavy rain is indicated. Consider waterproof footwear and avoid flooded routes.")
        if (heat) add("High heat is indicated. Plan shade, water and breaks, and reduce strenuous outdoor activity.")
        if ((currentUv ?: 0.0) >= 8) {
            add("Very high or extreme UV is indicated now. Seek shade and reduce midday exposure.")
        } else if ((laterUv ?: 0.0) >= 8) {
            add("Very high or extreme UV is forecast. Plan shade and reduce midday exposure.")
        }
        if (aqi != null && aqi >= 101) add(if (aqi <= 150) {
            "Air quality may affect sensitive groups. Check local guidance and reduce prolonged or heavy outdoor exertion if affected."
        } else "Unhealthy air quality is indicated. Check local guidance and reduce prolonged or heavy outdoor exertion.")
    }
    return WeatherPreparation(carry, precautions)
}

internal fun freshUsAqi(value: Int, updatedMillis: Long, now: Instant): Int? {
    val age = now.toEpochMilli() - updatedMillis
    return value.takeIf { it in 0..500 && updatedMillis > 0 && age in 0..WeatherService.STALE_MILLIS }
}


/** Keep timeline additions and removals in the same presentation terminology as the complete outfit. */
internal fun layerChanges(previous: Outfit, current: Outfit): Pair<String, String> {
    val priorIds = previous.items.mapTo(mutableSetOf()) { it.id }
    val currentIds = current.items.mapTo(mutableSetOf()) { it.id }
    val additions = current.items.filter { it.id !in priorIds }.joinToString { current.label(it) }
    val removals = previous.items.filter { it.id !in currentIds }.joinToString { previous.label(it) }
    return additions to removals
}
