package com.wearcast.app

import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.json.JSONObject

object WeatherService {
    const val STALE_MILLIS = 3 * 60 * 60 * 1000L
    fun request(url: String): JSONObject {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            return JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }
}

fun JSONObject.number(key: String): Double? = optDouble(key).takeIf(Double::isFinite)

fun JSONObject.hourlyForecast(updated: Long): HourlyForecast {
    val zone = runCatching { ZoneId.of(optString("timezone")) }.getOrElse {
        ZoneOffset.ofTotalSeconds(optInt("utc_offset_seconds").coerceIn(-64800, 64800))
    }
    val hourly = optJSONObject("hourly")
    val times = hourly?.optJSONArray("time")
    val epoch = hourly?.optJSONArray("epoch_time")
    val hours = buildList {
        if (hourly == null || times == null) return@buildList
        val offsetsUsed = mutableMapOf<LocalDateTime, Int>()
        for (index in 0 until times.length()) {
            val instant = runCatching {
                if (epoch != null) Instant.ofEpochSecond(epoch.getLong(index))
                else {
                    val local = LocalDateTime.parse(times.getString(index))
                    val offsets = zone.rules.getValidOffsets(local)
                    val occurrence = offsetsUsed.getOrDefault(local, 0)
                    val offset = offsets.getOrNull(occurrence) ?: return@runCatching null
                    offsetsUsed[local] = occurrence + 1
                    local.toInstant(offset)
                }
            }.getOrNull() ?: continue
            fun number(name: String) = hourly.optJSONArray(name)?.optDouble(index)?.takeIf(Double::isFinite)
            add(
                ForecastHour(instant, number("apparent_temperature"), number("temperature_2m"),
                    number("precipitation_probability")?.takeIf { it in 0.0..100.0 }, number("wind_speed_10m")?.takeIf { it >= 0 }, number("wind_gusts_10m")?.takeIf { it >= 0 },
                    number("wind_direction_10m"), number("visibility"), number("uv_index"),
                    number("relative_humidity_2m"), number("dew_point_2m"), number("snow_depth"),
                    number("freezing_level_height"), number("is_day")?.let { it == 1.0 },
                    number("weather_code")?.toInt(), number("precipitation")?.takeIf { it >= 0 })
            )
        }
    }.distinctBy { it.start }.sortedBy { it.start }
    val day = optJSONObject("daily")
    val sunrise = day?.optJSONArray("sunrise")
    val sunset = day?.optJSONArray("sunset")
    val daylight = buildMap {
        for (index in 0 until (sunrise?.length() ?: 0)) {
            val dawn = sunrise?.optLong(index, Long.MIN_VALUE)?.takeUnless { it == Long.MIN_VALUE } ?: continue
            val dusk = sunset?.optLong(index, Long.MIN_VALUE)?.takeUnless { it == Long.MIN_VALUE } ?: continue
            val from = Instant.ofEpochSecond(dawn)
            val to = Instant.ofEpochSecond(dusk)
            put(from.atZone(zone).toLocalDate(), from to to)
        }
    }
    return HourlyForecast(zone, hours, updated.takeIf { it > 0 }?.let(Instant::ofEpochMilli), number("elevation"), daylight, if (optString("wc_source") in setOf("nws", "hrrr")) 3600 else 10800)
}

fun HourlyForecast.byLocalDay(): Map<LocalDate, List<ForecastHour>> = hours.groupBy { it.start.atZone(zone).toLocalDate() }

internal enum class CurrentWeatherBasis(val label: String) {
    OBSERVATION("Weather observation"),
    MODEL("Modeled current conditions"),
    HOURLY("Hourly forecast estimate")
}

internal data class CurrentWeather(
    val hour: ForecastHour,
    val basis: CurrentWeatherBasis,
    val stale: Boolean
)

internal fun JSONObject.weatherForNow(forecast: HourlyForecast, now: Instant): CurrentWeather? {
    val hourly = forecast.hours.lastOrNull { it.start <= now && now < it.start.plusSeconds(3600) }
    val stale = forecast.isStale(now)
    val current = optJSONObject("current")
    val kind = optString("current_kind")
    if (current != null && kind != "Hourly forecast") {
        val stamp = current.number("epoch_time")?.let { runCatching { Instant.ofEpochSecond(it.toLong()) }.getOrNull() }
            ?: runCatching {
                val local = LocalDateTime.parse(current.optString("time"))
                forecast.zone.rules.getValidOffsets(local).singleOrNull()?.let(local::toInstant)
            }.getOrNull()
        val temperature = current.number("temperature_2m")
        val apparent = current.number("apparent_temperature")
        if (stamp != null && stamp <= now && (temperature != null || apparent != null) &&
            now < stamp.plusSeconds(if (kind == "Observation") 7200 else 3600)) {
            return CurrentWeather(ForecastHour(
                start = stamp, apparent = apparent, temperature = temperature, rain = null,
                wind = current.number("wind_speed_10m")?.takeIf { it >= 0 } ?: hourly?.wind,
                gusts = current.number("wind_gusts_10m")?.takeIf { it >= 0 } ?: hourly?.gusts,
                visibility = hourly?.visibility,
                uv = hourly?.uv, humidity = current.number("relative_humidity_2m") ?: hourly?.humidity,
                snowDepth = hourly?.snowDepth,
                daylight = current.number("is_day")?.let { it == 1.0 } ?: hourly?.daylight,
                code = current.number("weather_code")?.toInt(),
                precipitationMm = current.number("precipitation")?.takeIf { it >= 0 }
            ), if (kind == "Observation") CurrentWeatherBasis.OBSERVATION else CurrentWeatherBasis.MODEL, stale)
        }
    }
    return hourly?.takeIf { it.temperature != null || it.apparent != null }
        ?.let { CurrentWeather(it.copy(rain = null), CurrentWeatherBasis.HOURLY, stale) }
}

internal fun futureDays(days: Map<LocalDate, List<ForecastHour>>, today: LocalDate) =
    days.entries.filter { it.key > today && it.value.isNotEmpty() }.sortedBy { it.key }.take(7)
