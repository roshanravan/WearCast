package com.wearcast.app

import java.time.Instant
import java.time.ZoneId
import org.json.JSONArray
import org.json.JSONObject

class NwsProvider(private val http: WeatherHttp, private val now: () -> Instant = Instant::now) : WeatherProvider {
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
            val station = stationList.optJSONObject(0)?.optJSONObject("properties")?.optString("stationIdentifier")
                ?.takeIf { it.matches(Regex("[A-Z0-9]{3,10}")) } ?: return@runCatching null
            val values = http.get("https://api.weather.gov/stations/$station/observations/latest", vendor).getJSONObject("properties")
            nwsObservation(values, zone, currentTime, hours.first())
        }.getOrNull()
        val payload = JSONObject().put("timezone", zone.id).put("hourly", canonicalHourly(zone, hours))
            .put("current", observed ?: hours.first().toCurrent(zone)).put("current_kind", if (observed != null) "Observation" else "Hourly forecast")
            .put("nws_daily", daily?.let(::JSONArray))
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

