package com.wearcast.app

import io.github.cosinekitty.astronomy.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private fun Instant.astronomyTime() = Time(toEpochMilli() / 86400000.0 - 10957.5)
private fun Time.instant() = Instant.ofEpochMilli(toMillisecondsSince1970())
private data class AstronomyDay(val latitude: Double, val longitude: Double, val zone: ZoneId, val date: LocalDate)
private val astronomyDays = object : LinkedHashMap<AstronomyDay, Map<String, String>>(16, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<AstronomyDay, Map<String, String>>?) = size > 12
}

/** Offline calculations using Astronomy Engine 2.1.19, MIT, with a standard unobstructed horizon. */
internal fun astronomyValues(lat: Double, lon: Double, zone: ZoneId, now: Instant): Map<String, String> {
    if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return emptyMap()
    val observer = Observer(lat, lon, 0.0)
    val day = AstronomyDay(lat, lon, zone, now.atZone(zone).toLocalDate())
    val time = now.astronomyTime()
    val dayFields = synchronized(astronomyDays) { astronomyDays[day] } ?: calculateAstronomyDay(day, observer).also {
        synchronized(astronomyDays) { astronomyDays[day] = it }
    }
    return buildMap {
        putAll(dayFields)
        fun position(body: Body, prefix: String) {
            val eq = equator(body, time, observer, EquatorEpoch.OfDate, Aberration.Corrected)
            val horiz = horizon(time, observer, eq.ra, eq.dec, Refraction.None)
            put("${prefix}_elevation_deg", horiz.altitude.toString())
            put("${prefix}_azimuth_deg", horiz.azimuth.toString())
        }
        position(Body.Sun, "sun"); position(Body.Moon, "moon")
        val phase = moonPhase(time)
        val phaseNames = listOf("New Moon", "Waxing Crescent", "First Quarter", "Waxing Gibbous", "Full Moon", "Waning Gibbous", "Last Quarter", "Waning Crescent")
        val code = when {
            phase < 2 || phase >= 358 -> 0
            phase < 88 -> 1
            phase < 92 -> 2
            phase < 178 -> 3
            phase < 182 -> 4
            phase < 268 -> 5
            phase < 272 -> 6
            else -> 7
        }
        put("moon_phase", phaseNames[code]); put("moon_phase_code", code.toString())
        put("moon_illumination_pct", (illumination(Body.Moon, time).phaseFraction * 100).toString())
        searchMoonPhase(0.0, time, -35.0)?.let { put("moon_age_days", (time.ut - it.ut).toString()) }
        val nextKeys = listOf("next_new_moon_epoch", "next_first_quarter_epoch", "next_full_moon_epoch", "next_last_quarter_epoch")
        moonQuartersAfter(time).take(4).forEach { put(nextKeys[it.quarter], it.time.instant().epochSecond.toString()) }
        for ((key, direction) in listOf("next_sunrise_epoch" to Direction.Rise, "next_sunset_epoch" to Direction.Set)) {
            searchRiseSet(Body.Sun, observer, direction, time, 370.0)?.let { put(key, it.instant().epochSecond.toString()) }
        }
        val sunset = dayFields["astro_sunset_epoch"]?.toLongOrNull()
        val sunrise = dayFields["astro_sunrise_epoch"]?.toLongOrNull()
        if (sunset != null && sunrise != null && now.epochSecond in sunrise..sunset) put("daylight_remaining_s", (sunset - now.epochSecond).toString())
        put("astro_source", "Astronomy Engine 2.1.19 · local calculation")
        put("astro_epoch", now.epochSecond.toString()); put("astro_timezone", zone.id)
    }
}

private fun calculateAstronomyDay(day: AstronomyDay, observer: Observer): Map<String, String> {
    val from = day.date.atStartOfDay(day.zone).toInstant()
    val to = day.date.plusDays(1).atStartOfDay(day.zone).toInstant()
    val start = from.astronomyTime()
    val duration = (to.epochSecond - from.epochSecond) / 86400.0
    return buildMap {
        fun event(key: String, time: Time?, localLabel: String? = null) {
            val instant = time?.instant()?.takeIf { it >= from && it < to } ?: return
            put(key, instant.epochSecond.toString())
            if (localLabel != null) put(localLabel, instant.atZone(day.zone).format(DateTimeFormatter.ofPattern("HH:mm")))
        }
        event("astro_sunrise_epoch", searchRiseSet(Body.Sun, observer, Direction.Rise, start, duration))
        event("astro_sunset_epoch", searchRiseSet(Body.Sun, observer, Direction.Set, start, duration))
        event("moonrise_epoch", searchRiseSet(Body.Moon, observer, Direction.Rise, start, duration), "moonrise_local")
        event("moonset_epoch", searchRiseSet(Body.Moon, observer, Direction.Set, start, duration), "moonset_local")
        event("solar_noon_epoch", searchHourAngle(Body.Sun, observer, 0.0, start).time)
        for ((label, angle) in listOf("civil" to -6.0, "nautical" to -12.0, "astro" to -18.0)) {
            event("${label}_dawn_epoch", searchAltitude(Body.Sun, observer, Direction.Rise, start, duration, angle))
            event("${label}_dusk_epoch", searchAltitude(Body.Sun, observer, Direction.Set, start, duration, angle))
        }
        val windows = listOf(Triple("golden", -4.0, 6.0), Triple("blue", -6.0, -4.0))
        for ((label, lower, upper) in windows) {
            event("${label}_am_start_epoch", searchAltitude(Body.Sun, observer, Direction.Rise, start, duration, lower))
            event("${label}_am_end_epoch", searchAltitude(Body.Sun, observer, Direction.Rise, start, duration, upper))
            event("${label}_pm_start_epoch", searchAltitude(Body.Sun, observer, Direction.Set, start, duration, upper))
            event("${label}_pm_end_epoch", searchAltitude(Body.Sun, observer, Direction.Set, start, duration, lower))
        }
    }
}
