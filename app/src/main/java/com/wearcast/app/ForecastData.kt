package com.wearcast.app

import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.json.JSONArray
import org.json.JSONObject

object WeatherService {
    const val STALE_MILLIS = 3 * 60 * 60 * 1000L
    private const val CURRENT = "temperature_2m,apparent_temperature,weather_code,is_day,wind_speed_10m,precipitation"
    private const val HOURLY = "temperature_2m,apparent_temperature,relative_humidity_2m,precipitation_probability,weather_code,wind_speed_10m,uv_index,wind_gusts_10m,wind_direction_10m,visibility,dew_point_2m,snow_depth,freezing_level_height,is_day"

    fun forecast(lat: Double, lon: Double, days: Int = 7): JSONObject {
        val path = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&timezone=auto&forecast_days=$days"
        // Local dates remain available in the response metadata. Hourly epoch timestamps are unambiguous at DST transitions.
        val raw = request("$path&timeformat=unixtime&current=$CURRENT&hourly=$HOURLY&daily=sunrise,sunset")
        val zone = ZoneId.of(raw.getString("timezone"))
        val current = raw.getJSONObject("current")
        current.put("time", LocalDateTime.ofInstant(Instant.ofEpochSecond(current.getLong("time")), zone).toString())
        val hourly = raw.getJSONObject("hourly")
        val epoch = hourly.getJSONArray("time")
        hourly.put("epoch_time", epoch)
        hourly.put("time", JSONArray((0 until epoch.length()).map {
            LocalDateTime.ofInstant(Instant.ofEpochSecond(epoch.getLong(it)), zone).toString()
        }))
        return raw
    }

    fun airQuality(lat: Double, lon: Double): Int =
        request("https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$lat&longitude=$lon&current=us_aqi")
            .optJSONObject("current")?.optInt("us_aqi", -1) ?: -1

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
                    number("precipitation_probability"), number("wind_speed_10m"), number("wind_gusts_10m"),
                    number("wind_direction_10m"), number("visibility"), number("uv_index"),
                    number("relative_humidity_2m"), number("dew_point_2m"), number("snow_depth"),
                    number("freezing_level_height"), number("is_day")?.let { it == 1.0 },
                    number("weather_code")?.toInt())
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
    return HourlyForecast(zone, hours, updated.takeIf { it > 0 }?.let(Instant::ofEpochMilli), number("elevation"), daylight)
}

fun HourlyForecast.byLocalDay(): Map<LocalDate, List<ForecastHour>> = hours.groupBy { it.start.atZone(zone).toLocalDate() }
