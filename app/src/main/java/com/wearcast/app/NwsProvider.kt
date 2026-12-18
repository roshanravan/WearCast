package com.wearcast.app

import java.time.Instant
import java.time.ZoneId
import org.json.JSONArray
import org.json.JSONObject

class NwsProvider(private val http: WeatherHttp, private val now: () -> Instant = Instant::now, private val advancedEnabled: (Place) -> Boolean = { false }) : WeatherProvider {
    override val vendor = WeatherVendor.NWS

    override fun forecast(place: Place, choice: WeatherChoice): ProviderForecast {
        val point = http.get("https://api.weather.gov/points/${place.coordinate()}", vendor).getJSONObject("properties")
        val zone = ZoneId.of(point.getString("timeZone"))
        val currentTime = now()
        val periods = http.get(point.getString("forecastHourly"), vendor).getJSONObject("properties")
        val hours = periods.getJSONArray("periods").objects().mapNotNull(::nwsHour)
            .filter { it.start.plusSeconds(3600).isAfter(currentTime) }
        require(hours.isNotEmpty()) { "NWS returned no upcoming hourly forecast" }
        val daily = runCatching {
            http.get(point.getString("forecast"), vendor).getJSONObject("properties")
                .getJSONArray("periods").objects().mapNotNull { item ->
                    val start = parseInstant(item.optString("startTime")) ?: return@mapNotNull null
                    JSONObject().put("date", start.atZone(zone).toLocalDate().toString())
                        .put("daylight", item.optBoolean("isDaytime"))
                        .put("temperature", nwsTemperature(item.number("temperature"), item.optString("temperatureUnit")))
                        .put("summary", item.optString("shortForecast"))
                }
        }.getOrNull()
        val observed = runCatching {
            val stationList = http.get(point.getString("observationStations"), vendor).getJSONArray("features")
            val stationFeature = stationList.optJSONObject(0) ?: return@runCatching null
            val station = stationFeature.optJSONObject("properties")?.optString("stationIdentifier")
                ?.takeIf { it.matches(Regex("[A-Z0-9]{3,10}")) } ?: return@runCatching null
            val values = http.get("https://api.weather.gov/stations/$station/observations/latest", vendor).getJSONObject("properties")
            nwsObservation(values, zone, currentTime, hours.first())?.apply {
                put("station_id", station)
                val coords = stationFeature.optJSONObject("geometry")?.optJSONArray("coordinates")
                val longitude = coords?.optDouble(0)?.takeIf { it in -180.0..180.0 }; val latitude = coords?.optDouble(1)?.takeIf { it in -90.0..90.0 }
                if (latitude != null && longitude != null) put("station_distance_km", stationDistanceKm(place.lat, place.lon, latitude, longitude))
            }
        }.getOrNull()
        val payload = JSONObject().put("timezone", zone.id).put("hourly", canonicalHourly(zone, hours))
            .put("current", observed ?: hours.first().toCurrent(zone)).put("current_kind", if (observed != null) "Observation" else "Hourly forecast")
            .put("nws_daily", daily?.let(::JSONArray))
        if (advancedEnabled(place)) runCatching {
            val grid = point.getString("forecastGridData")
            require(grid.startsWith("https://api.weather.gov/gridpoints/") && !grid.contains("?"))
            val properties = http.get(grid, vendor).getJSONObject("properties")
            payload.put("wc_advanced_hourly", normalizeNwsDetailGrid(properties, hours))
        }
        return ProviderForecast(payload, parseInstant(periods.optString("generatedAt")) ?: parseInstant(periods.optString("updateTime")))
    }
}

private fun nwsTemperature(value: Double?, unit: String): Double? = when (unit) {
    "F", "wmoUnit:degF" -> value?.let { (it - 32) / 1.8 }
    "C", "wmoUnit:degC" -> value
    else -> null
}

private fun nwsCondition(text: String): Int? {
    val value = text.lowercase(java.util.Locale.ROOT)
    return when {
        "lightning" in value || "thunder" in value || "tsra" in value -> 95
        "freezing drizzle" in value -> 56
        "freezing rain" in value || "fzra" in value || "rain_fzra" in value -> 66
        "heavy snow" in value -> 75
        "light snow" in value -> 71
        "snow" in value || "sleet" in value || "ice pellets" in value -> 73
        "freezing fog" in value -> 48
        "fog" in value || "mist" in value -> 45
        "drizzle" in value -> 51
        "heavy rain" in value || "heavy showers" in value -> 65
        "light rain" in value || "light showers" in value -> 61
        "rain" in value || "shower" in value -> 63
        "overcast" in value || "cloudy" in value && "mostly" in value -> 3
        "partly cloudy" in value || "partly sunny" in value -> 2
        "mostly sunny" in value || "mostly clear" in value || "few clouds" in value -> 1
        "clear" in value || value == "sunny" || value == "fair" -> 0
        "cloudy" in value -> 3
        else -> null
    }
}

internal fun nwsHour(period: JSONObject): ForecastHour? {
    val start = parseInstant(period.optString("startTime")) ?: return null
    val end = parseInstant(period.optString("endTime")) ?: return null
    if (end.epochSecond - start.epochSecond != 3600L) return null
    val wind = period.optString("windSpeed")
    // A speed range supplies a conservative sustained-wind upper bound. It is not a gust.
    val kmh = if (wind.endsWith(" mph")) Regex("\\d+(?:\\.\\d+)?").findAll(wind)
        .mapNotNull { it.value.toDoubleOrNull() }.maxOrNull()?.times(1.609344) else null
    val direction = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        .indexOf(period.optString("windDirection")).takeIf { it >= 0 }?.times(22.5)
    return ForecastHour(start, null, nwsTemperature(period.number("temperature"), period.optString("temperatureUnit")),
        period.optJSONObject("probabilityOfPrecipitation")?.number("value")?.takeIf { it in 0.0..100.0 }, kmh,
        windDirection = direction, humidity = period.optJSONObject("relativeHumidity")?.number("value")?.takeIf { it in 0.0..100.0 },
        dewPoint = period.optJSONObject("dewpoint")?.let { nwsTemperature(it.number("value"), it.optString("unitCode")) },
        daylight = period.opt("isDaytime") as? Boolean, code = nwsCondition(period.optString("shortForecast")))
}

internal fun nwsObservation(values: JSONObject, zone: ZoneId, now: Instant, forecast: ForecastHour): JSONObject? {
    val stamped = parseInstant(values.optString("timestamp")) ?: return null
    if (stamped.isAfter(now) || stamped.plusSeconds(5400).isBefore(now)) return null
    fun temperature(field: String) = values.optJSONObject(field)?.let { nwsTemperature(it.number("value"), it.optString("unitCode")) }
    val actual = temperature("temperature") ?: return null
    val wind = values.optJSONObject("windSpeed")?.let {
        when (it.optString("unitCode")) {
            "wmoUnit:km_h-1" -> it.number("value")
            "wmoUnit:m_s-1" -> it.number("value")?.times(3.6)
            else -> null
        }
    }
    return ForecastHour(stamped, temperature("heatIndex") ?: temperature("windChill"), actual, null, wind,
        daylight = forecast.daylight, code = nwsCondition(values.optString("textDescription"))).toCurrent(zone)
}



/** Additional grid values are kept outside the clothing forecast. Multi-hour period totals are not split. */
internal fun normalizeNwsDetailGrid(properties: JSONObject, hours: List<ForecastHour>): JSONObject {
    val result = JSONObject().put("epoch_time", JSONArray(hours.map { it.start.epochSecond }))
    val mappings = mapOf(
        "skyCover" to Triple("cloud_cover", "wmoUnit:percent", false),
        "visibility" to Triple("nws_visibility", "wmoUnit:m", false),
        "ceilingHeight" to Triple("nws_ceiling", "wmoUnit:m", false),
        "windGust" to Triple("nws_gust", "wmoUnit:km_h-1", false),
        "windDirection" to Triple("nws_direction", "wmoUnit:degree_(angle)", false),
        "quantitativePrecipitation" to Triple("nws_precipitation", "wmoUnit:mm", true),
        "iceAccumulation" to Triple("nws_ice", "wmoUnit:mm", true),
        "snowfallAmount" to Triple("nws_snowfall", "wmoUnit:mm", true)
    )
    for ((name, mapping) in mappings) {
        val (key, unit, total) = mapping
        val field = properties.optJSONObject(name) ?: continue
        if (field.optString("uom") != unit) continue
        val intervals = field.optJSONArray("values")?.objects().orEmpty().mapNotNull { sample ->
            val parts = sample.optString("validTime").split('/')
            if (parts.size != 2) return@mapNotNull null
            val start = parseInstant(parts[0]) ?: return@mapNotNull null
            val duration = runCatching { java.time.Duration.parse(parts[1]) }.getOrNull() ?: return@mapNotNull null
            if (duration.isNegative || duration.isZero || total && duration.seconds != 3600L) return@mapNotNull null
            val value = sample.number("value")?.takeIf { it >= 0 } ?: return@mapNotNull null
            Triple(start, start.plus(duration), value)
        }
        result.put(key, JSONArray(hours.map { hour ->
            intervals.singleOrNull { (start, end, _) -> hour.start >= start && hour.start.plusSeconds(3600) <= end }?.third ?: JSONObject.NULL
        }))
    }
    return result
}


private fun stationDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2-lat1); val dLon = Math.toRadians(lon2-lon1)
    val a = kotlin.math.sin(dLat/2).let { it*it } + kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) * kotlin.math.sin(dLon/2).let { it*it }
    return 6371.0088 * 2 * kotlin.math.asin(kotlin.math.sqrt(a.coerceIn(0.0,1.0)))
}
