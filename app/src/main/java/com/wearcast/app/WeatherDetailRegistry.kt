package com.wearcast.app

import org.json.JSONObject
import java.time.Instant
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.abs

/** Measurements from the existing normalized forecast cache; never performs network requests. */
internal data class WeatherDetailField(val key: String, val label: String, val unit: String, val group: String)

private val indexedHourlyFields = listOf(WeatherDetailField("start_epoch", "Interval start", "Unix seconds", "Hourly forecast"),
    WeatherDetailField("temp_c", "Temperature", "°C", "Hourly forecast"), WeatherDetailField("temp_f", "Temperature", "°F", "Hourly forecast"),
    WeatherDetailField("rain_chance", "Rain probability", "%", "Hourly forecast"), WeatherDetailField("weather_icon", "Weather icon", "", "Hourly forecast"))
private val indexedDailyFields = listOf(WeatherDetailField("date", "Local date", "", "Daily forecast"),
    WeatherDetailField("high_c", "High", "°C", "Daily forecast"), WeatherDetailField("high_f", "High", "°F", "Daily forecast"),
    WeatherDetailField("low_c", "Low", "°C", "Daily forecast"), WeatherDetailField("low_f", "Low", "°F", "Daily forecast"))
private fun indexPrefix(letter: String, index: Int) = letter + index.toString().padStart(2, '0')
private fun indexedFields(prefix: String, range: IntRange, fields: List<WeatherDetailField>) = range.flatMap { index ->
    fields.map { field -> field.copy(key = "${indexPrefix(prefix, index)}_${field.key}", label = "${indexPrefix(prefix, index).uppercase()} ${field.label}") }
}
internal val forecastDetailFields = indexedFields("h", 1..24, indexedHourlyFields) + indexedFields("d", 0..6, indexedDailyFields)

internal val weatherDetailFields = listOf(
    WeatherDetailField("astro_sunrise_epoch", "Calculated sunrise", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("astro_sunset_epoch", "Calculated sunset", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("solar_noon_epoch", "Solar noon", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("sun_elevation_deg", "Sun elevation", "°", "Sun & daylight"),
    WeatherDetailField("sun_azimuth_deg", "Sun azimuth", "°", "Sun & daylight"),
    WeatherDetailField("daylight_remaining_s", "Remaining daylight", "s", "Sun & daylight"),
    WeatherDetailField("next_sunrise_epoch", "Next sunrise", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("next_sunset_epoch", "Next sunset", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("civil_dawn_epoch", "Civil dawn", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("civil_dusk_epoch", "Civil dusk", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("nautical_dawn_epoch", "Nautical dawn", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("nautical_dusk_epoch", "Nautical dusk", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("astro_dawn_epoch", "Astro dawn", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("astro_dusk_epoch", "Astro dusk", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("golden_am_start_epoch", "Golden hour AM start", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("golden_am_end_epoch", "Golden hour AM end", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("golden_pm_start_epoch", "Golden hour PM start", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("golden_pm_end_epoch", "Golden hour PM end", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("blue_am_start_epoch", "Blue hour AM start", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("blue_am_end_epoch", "Blue hour AM end", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("blue_pm_start_epoch", "Blue hour PM start", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("blue_pm_end_epoch", "Blue hour PM end", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("moon_phase", "Moon phase", "", "Moon intelligence"),
    WeatherDetailField("moon_phase_code", "Moon phase code", "", "Moon intelligence"),
    WeatherDetailField("moon_age_days", "Moon age", "days", "Moon intelligence"),
    WeatherDetailField("moon_illumination_pct", "Illuminated disk", "%", "Moon intelligence"),
    WeatherDetailField("moonrise_epoch", "Moonrise", "Unix seconds", "Moon intelligence"),
    WeatherDetailField("moonrise_local", "Moonrise", "", "Moon intelligence"),
    WeatherDetailField("moonset_epoch", "Moonset", "Unix seconds", "Moon intelligence"),
    WeatherDetailField("moonset_local", "Moonset", "", "Moon intelligence"),
    WeatherDetailField("moon_elevation_deg", "Moon elevation", "°", "Moon intelligence"),
    WeatherDetailField("moon_azimuth_deg", "Moon azimuth", "°", "Moon intelligence"),
    WeatherDetailField("next_new_moon_epoch", "Next new moon", "Unix seconds", "Moon intelligence"),
    WeatherDetailField("next_first_quarter_epoch", "Next first quarter", "Unix seconds", "Moon intelligence"),
    WeatherDetailField("next_full_moon_epoch", "Next full moon", "Unix seconds", "Moon intelligence"),
    WeatherDetailField("next_last_quarter_epoch", "Next last quarter", "Unix seconds", "Moon intelligence"),
    WeatherDetailField("astro_source", "Astronomy source", "", "Source"),
    WeatherDetailField("astro_epoch", "Astronomy calculated time", "Unix seconds", "Source"),
    WeatherDetailField("astro_timezone", "Astronomy timezone", "", "Source"),
    WeatherDetailField("hourly_summary", "Hourly forecast summary", "", "Forecast"),
    WeatherDetailField("daily_summary", "Daily forecast summary", "", "Forecast"),
    WeatherDetailField("forecast_export_hours", "Selected forecast hours", "", "Forecast"),
    WeatherDetailField("wind_chill_c", "Calculated wind chill", "°C", "Temperature & comfort"),
    WeatherDetailField("wind_chill_f", "Calculated wind chill", "°F", "Temperature & comfort"),
    WeatherDetailField("heat_index_c", "Calculated heat index", "°C", "Temperature & comfort"),
    WeatherDetailField("heat_index_f", "Calculated heat index", "°F", "Temperature & comfort"),
    WeatherDetailField("mean_c", "Full-day mean temperature", "°C", "Temperature & comfort"),
    WeatherDetailField("mean_f", "Full-day mean temperature", "°F", "Temperature & comfort"),
    WeatherDetailField("day_precip_mm", "Full-day precipitation", "mm", "Rain & snow"),
    WeatherDetailField("day_precip_in", "Full-day precipitation", "in", "Rain & snow"),
    WeatherDetailField("day_rain_chance_max", "Maximum daily rain probability", "%", "Rain & snow"),
    WeatherDetailField("uv_max", "Daily maximum UV", "", "Sun & daylight"),
    WeatherDetailField("wind_max_kmh", "Daily maximum sustained wind", "km/h", "Wind intelligence"),
    WeatherDetailField("wind_max_mph", "Daily maximum sustained wind", "mph", "Wind intelligence"),
    WeatherDetailField("gust_max_kmh", "Daily maximum gust", "km/h", "Wind intelligence"),
    WeatherDetailField("gust_max_mph", "Daily maximum gust", "mph", "Wind intelligence"),
    WeatherDetailField("dewpoint_c", "Dew point", "°C", "Temperature & comfort"),
    WeatherDetailField("dewpoint_f", "Dew point", "°F", "Temperature & comfort"),
    WeatherDetailField("wind_dir_deg", "Wind from", "°", "Wind intelligence"),
    WeatherDetailField("wind_dir_cardinal", "Wind from", "", "Wind intelligence"),
    WeatherDetailField("wind_ms", "Wind speed", "m/s", "Wind intelligence"),
    WeatherDetailField("wind_knots", "Wind speed", "kn", "Wind intelligence"),
    WeatherDetailField("gust_ms", "Wind gusts", "m/s", "Wind intelligence"),
    WeatherDetailField("gust_knots", "Wind gusts", "kn", "Wind intelligence"),
    WeatherDetailField("beaufort", "Beaufort force", "", "Wind intelligence"),
    WeatherDetailField("beaufort_label", "Beaufort description", "", "Wind intelligence"),
    WeatherDetailField("precip_mm", "Hourly precipitation", "mm", "Rain & snow"),
    WeatherDetailField("precip_in", "Hourly precipitation", "in", "Rain & snow"),
    WeatherDetailField("snow_depth_cm", "Snow depth", "cm", "Rain & snow"),
    WeatherDetailField("snow_depth_in", "Snow depth", "in", "Rain & snow"),
    WeatherDetailField("freezing_level_m", "Freezing level above sea level", "m", "Rain & snow"),
    WeatherDetailField("freezing_level_ft", "Freezing level above sea level", "ft", "Rain & snow"),
    WeatherDetailField("visibility_m", "Visibility", "m", "Atmosphere"),
    WeatherDetailField("visibility_km", "Visibility", "km", "Atmosphere"),
    WeatherDetailField("visibility_mi", "Visibility", "mi", "Atmosphere"),
    WeatherDetailField("sunrise_epoch", "Sunrise", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("sunrise_local", "Sunrise", "", "Sun & daylight"),
    WeatherDetailField("sunset_epoch", "Sunset", "Unix seconds", "Sun & daylight"),
    WeatherDetailField("sunset_local", "Sunset", "", "Sun & daylight"),
    WeatherDetailField("daylight_seconds", "Daylight duration", "s", "Sun & daylight"),
    WeatherDetailField("aqi_eu", "European AQI", "", "Air quality"),
    WeatherDetailField("aq_pm2_5", "PM2.5", "μg/m³", "Air quality"),
    WeatherDetailField("aq_pm10", "PM10", "μg/m³", "Air quality"),
    WeatherDetailField("aq_carbon_monoxide", "Carbon monoxide", "μg/m³", "Air quality"),
    WeatherDetailField("aq_nitrogen_dioxide", "Nitrogen dioxide", "μg/m³", "Air quality"),
    WeatherDetailField("aq_sulphur_dioxide", "Sulphur dioxide", "μg/m³", "Air quality"),
    WeatherDetailField("aq_ozone", "Ozone", "μg/m³", "Air quality"),
    WeatherDetailField("aq_dust", "Dust", "μg/m³", "Air quality"),
    WeatherDetailField("aq_aerosol_optical_depth", "Aerosol optical depth", "", "Air quality"),
    WeatherDetailField("pollen_alder", "Alder pollen", "grains/m³", "Air quality"),
    WeatherDetailField("pollen_birch", "Birch pollen", "grains/m³", "Air quality"),
    WeatherDetailField("pollen_grass", "Grass pollen", "grains/m³", "Air quality"),
    WeatherDetailField("pollen_mugwort", "Mugwort pollen", "grains/m³", "Air quality"),
    WeatherDetailField("pollen_olive", "Olive pollen", "grains/m³", "Air quality"),
    WeatherDetailField("pollen_ragweed", "Ragweed pollen", "grains/m³", "Air quality"),
    WeatherDetailField("aq_valid_epoch", "Air forecast valid time", "Unix seconds", "Air quality"),
    WeatherDetailField("aqi_us", "US AQI", "", "Air quality"),
    WeatherDetailField("aq_provider", "Air quality source", "", "Air quality"),
    WeatherDetailField("aq_updated_epoch", "Air quality update", "Unix seconds", "Air quality"),
    WeatherDetailField("actual_provider", "Forecast source", "", "Source"),
    WeatherDetailField("fallback_active", "Alternate source", "", "Source"),
    WeatherDetailField("weather_valid_epoch", "Hourly interval start", "Unix seconds", "Source"),
    WeatherDetailField("ceiling_m", "Cloud ceiling", "m", "Atmosphere"),
    WeatherDetailField("ceiling_ft", "Cloud ceiling", "ft", "Atmosphere"),
    WeatherDetailField("ice_accum_mm", "Hourly ice accumulation", "mm", "Rain & snow"),
    WeatherDetailField("ice_accum_in", "Hourly ice accumulation", "in", "Rain & snow"),
    WeatherDetailField("weather_detail_schema", "Detail schema", "", "Source"),
    WeatherDetailField("pressure_msl_hpa", "Sea-level pressure", "hPa", "Atmosphere"),
    WeatherDetailField("pressure_msl_inhg", "Sea-level pressure", "inHg", "Atmosphere"),
    WeatherDetailField("pressure_surface_hpa", "Surface pressure", "hPa", "Atmosphere"),
    WeatherDetailField("pressure_surface_inhg", "Surface pressure", "inHg", "Atmosphere"),
    WeatherDetailField("cloud_cover_pct", "Cloud cover", "%", "Atmosphere"),
    WeatherDetailField("cloud_low_pct", "Low cloud cover", "%", "Atmosphere"),
    WeatherDetailField("cloud_mid_pct", "Middle cloud cover", "%", "Atmosphere"),
    WeatherDetailField("cloud_high_pct", "High cloud cover", "%", "Atmosphere"),
    WeatherDetailField("rain_mm", "Hourly rain", "mm", "Rain & snow"),
    WeatherDetailField("rain_in", "Hourly rain", "in", "Rain & snow"),
    WeatherDetailField("showers_mm", "Hourly showers", "mm", "Rain & snow"),
    WeatherDetailField("showers_in", "Hourly showers", "in", "Rain & snow"),
    WeatherDetailField("snowfall_cm", "Hourly snowfall", "cm", "Rain & snow"),
    WeatherDetailField("snowfall_in", "Hourly snowfall", "in", "Rain & snow"),
    WeatherDetailField("solar_w_m2", "Hourly mean shortwave radiation", "W/m²", "Sun & daylight"),
    WeatherDetailField("solar_direct_w_m2", "Hourly mean direct radiation", "W/m²", "Sun & daylight"),
    WeatherDetailField("solar_diffuse_w_m2", "Hourly mean diffuse radiation", "W/m²", "Sun & daylight"),
    WeatherDetailField("uv_clear", "Clear-sky UV index", "", "Sun & daylight")
) + forecastDetailFields

internal fun windCardinal(degrees: Double): String? {
    if (!degrees.isFinite() || degrees !in 0.0..360.0) return null
    val points = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
    return points[(degrees / 22.5).roundToInt() % 16]
}

internal fun beaufortForce(speedKmh: Double): Int? {
    if (!speedKmh.isFinite() || speedKmh < 0) return null
    // Standard Beaufort scale, expressed using metre-per-second boundaries.
    val boundaries = listOf(0.3, 1.6, 3.4, 5.5, 8.0, 10.8, 13.9, 17.2, 20.8, 24.5, 28.5, 32.7)
    return boundaries.count { speedKmh / 3.6 >= it }
}

private val beaufortLabels = listOf("Calm", "Light air", "Light breeze", "Gentle breeze", "Moderate breeze", "Fresh breeze", "Strong breeze", "Near gale", "Gale", "Strong gale", "Storm", "Violent storm", "Hurricane force")

internal fun weatherDetailValues(root: JSONObject, forecast: HourlyForecast, aqi: Int, now: Instant): Map<String, String> = buildMap {
    val hour = forecast.hours.firstOrNull { it.start <= now && now < it.start.plusSeconds(3600) }
    val current = root.weatherForNow(forecast, now)?.hour
    fun measure(key: String, value: Double?) {
        if (value != null && value.isFinite()) put(key, value.toString())
    }
    fun cToF(value: Double?) = value?.let { it * 1.8 + 32 }
    val chill = hour?.temperature?.let { temp -> hour.wind?.let { calculatedWindChillC(temp, it) } }
    val heat = hour?.temperature?.let { temp -> hour.humidity?.let { calculatedHeatIndexC(temp, it) } }
    measure("wind_chill_c", chill); measure("wind_chill_f", cToF(chill))
    measure("heat_index_c", heat); measure("heat_index_f", cToF(heat))
    val date = now.atZone(forecast.zone).toLocalDate()
    val start = date.atStartOfDay(forecast.zone).toInstant()
    val end = date.plusDays(1).atStartOfDay(forecast.zone).toInstant()
    val daily = forecast.window(start, java.time.Duration.between(start, end))
    fun fullDay(selector: (ForecastHour) -> Double?, aggregate: (List<Double>) -> Double): Double? {
        if (daily.isEmpty()) return null
        val samples = daily.mapNotNull(selector)
        return samples.takeIf { it.size == daily.size }?.let(aggregate)
    }
    val mean = fullDay({ it.temperature }) { it.average() }
    measure("mean_c", mean); measure("mean_f", cToF(mean))
    val total = fullDay({ it.precipitationMm }) { it.sum() }
    measure("day_precip_mm", total); measure("day_precip_in", total?.div(25.4))
    measure("day_rain_chance_max", fullDay({ it.rain }) { it.max() })
    measure("uv_max", fullDay({ it.uv }) { it.max() })
    val windMax = fullDay({ it.wind }) { it.max() }; val gustMax = fullDay({ it.gusts }) { it.max() }
    measure("wind_max_kmh", windMax); measure("wind_max_mph", windMax?.div(1.609344))
    measure("gust_max_kmh", gustMax); measure("gust_max_mph", gustMax?.div(1.609344))
    val dew = hour?.dewPoint
    measure("dewpoint_c", dew)
    measure("dewpoint_f", dew?.let { it * 1.8 + 32 })
    val direction = hour?.windDirection?.takeIf { it in 0.0..360.0 }
    measure("wind_dir_deg", direction)
    direction?.let { windCardinal(it) }?.let { put("wind_dir_cardinal", it) }
    val wind = current?.wind ?: hour?.wind
    val gust = current?.gusts ?: hour?.gusts
    measure("wind_ms", wind?.div(3.6)); measure("wind_knots", wind?.div(1.852))
    measure("gust_ms", gust?.div(3.6)); measure("gust_knots", gust?.div(1.852))
    wind?.let(::beaufortForce)?.let { put("beaufort", it.toString()); put("beaufort_label", beaufortLabels[it]) }
    val precip = hour?.precipitationMm?.takeIf { it >= 0 }
    measure("precip_mm", precip); measure("precip_in", precip?.div(25.4))
    val snow = hour?.snowDepth?.takeIf { it >= 0 }
    measure("snow_depth_cm", snow?.times(100)); measure("snow_depth_in", snow?.times(100)?.div(2.54))
    measure("freezing_level_m", hour?.freezingLevel); measure("freezing_level_ft", hour?.freezingLevel?.div(0.3048))
    val visibility = hour?.visibility?.takeIf { it >= 0 }
    measure("visibility_m", visibility); measure("visibility_km", visibility?.div(1000)); measure("visibility_mi", visibility?.div(1609.344))
    forecast.daylight[now.atZone(forecast.zone).toLocalDate()]?.let { (rise, set) ->
        if (set > rise) {
            val format = DateTimeFormatter.ofPattern("HH:mm")
            put("sunrise_epoch", rise.epochSecond.toString()); put("sunrise_local", rise.atZone(forecast.zone).format(format))
            put("sunset_epoch", set.epochSecond.toString()); put("sunset_local", set.atZone(forecast.zone).format(format))
            put("daylight_seconds", (set.epochSecond - rise.epochSecond).toString())
        }
    }
    val airUpdated = root.optLong("wc_aqi_updated", 0)
    freshUsAqi(aqi, airUpdated, now)?.let {
        put("aqi_us", it.toString()); put("aq_updated_epoch", Instant.ofEpochMilli(airUpdated).epochSecond.toString())
        put("aq_provider", root.optString("wc_aqi_source", "Open-Meteo / CAMS"))
    }
    val airDetails = root.optJSONObject("wc_air_details")
    val airValid = airDetails?.optLong("valid_epoch", 0) ?: 0
    if (airDetails != null && airValid > 0 && airValid <= now.epochSecond && now.epochSecond - airValid < 10800) {
        put("aq_valid_epoch", airValid.toString())
        measure("aqi_eu", airDetails.number("european_aqi"))
        for (key in listOf("pm2_5", "pm10", "carbon_monoxide", "nitrogen_dioxide", "sulphur_dioxide", "ozone", "dust", "aerosol_optical_depth")) measure("aq_$key", airDetails.number(key))
        for (name in listOf("alder", "birch", "grass", "mugwort", "olive", "ragweed")) measure("pollen_$name", airDetails.number("${name}_pollen"))
    }
    put("actual_provider", root.sourceName())
    put("fallback_active", root.optBoolean("wc_fallback").toString())
    hour?.let { put("weather_valid_epoch", it.start.epochSecond.toString()) }
    if (hour != null) {
        val supplement = root.optJSONObject("wc_advanced_hourly")
        val times = supplement?.optJSONArray("epoch_time")
        val index = (0 until (times?.length() ?: 0)).firstOrNull { times?.optLong(it) == hour.start.epochSecond }
        fun extra(key: String): Double? = index?.let { supplement?.optJSONArray(key)?.optDouble(it) }?.takeIf { it.isFinite() && it >= 0 }
        val nwsVisibility = extra("nws_visibility")
        if (visibility == null && nwsVisibility != null) { measure("visibility_m", nwsVisibility); measure("visibility_km", nwsVisibility / 1000); measure("visibility_mi", nwsVisibility / 1609.344) }
        val nwsGust = extra("nws_gust")
        if (gust == null && nwsGust != null) { measure("gust_ms", nwsGust / 3.6); measure("gust_knots", nwsGust / 1.852) }
        val nwsDirection = extra("nws_direction")?.takeIf { it in 0.0..360.0 }
        if (direction == null && nwsDirection != null) { measure("wind_dir_deg", nwsDirection); windCardinal(nwsDirection)?.let { put("wind_dir_cardinal", it) } }
        val nwsPrecip = extra("nws_precipitation")
        if (precip == null && nwsPrecip != null) { measure("precip_mm", nwsPrecip); measure("precip_in", nwsPrecip / 25.4) }
        val ceiling = extra("nws_ceiling"); val ice = extra("nws_ice")
        measure("ceiling_m", ceiling); measure("ceiling_ft", ceiling?.div(0.3048))
        measure("ice_accum_mm", ice); measure("ice_accum_in", ice?.div(25.4))
        val msl = extra("pressure_msl"); val surface = extra("surface_pressure")
        measure("pressure_msl_hpa", msl); measure("pressure_msl_inhg", msl?.div(33.8638867))
        measure("pressure_surface_hpa", surface); measure("pressure_surface_inhg", surface?.div(33.8638867))
        for ((api, key) in mapOf("cloud_cover" to "cloud_cover_pct", "cloud_cover_low" to "cloud_low_pct", "cloud_cover_mid" to "cloud_mid_pct", "cloud_cover_high" to "cloud_high_pct")) measure(key, extra(api)?.takeIf { it in 0.0..100.0 })
        val rain = extra("rain"); val showers = extra("showers"); val snowfall = extra("snowfall") ?: extra("nws_snowfall")?.div(10)
        measure("rain_mm", rain); measure("rain_in", rain?.div(25.4))
        measure("showers_mm", showers); measure("showers_in", showers?.div(25.4))
        measure("snowfall_cm", snowfall); measure("snowfall_in", snowfall?.div(2.54))
        measure("solar_w_m2", extra("shortwave_radiation")); measure("solar_direct_w_m2", extra("direct_radiation")); measure("solar_diffuse_w_m2", extra("diffuse_radiation"))
        measure("uv_clear", extra("uv_index_clear_sky"))
    }
    val lat = root.number("wc_requested_lat"); val lon = root.number("wc_requested_lon")
    if (lat != null && lon != null) runCatching { astronomyValues(lat, lon, forecast.zone, now) }.getOrNull()?.let { putAll(it) }
    put("weather_detail_schema", "1")
}

internal fun WeatherDetailField.formatted(values: Map<String, String>): String {
    val raw = values[key] ?: return "Unavailable"
    val value = if (unit == "Unix seconds") raw else raw.toDoubleOrNull()?.let {
        java.math.BigDecimal.valueOf(it).setScale(1, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    } ?: raw
    return if (unit.isBlank()) value else "$value $unit"
}


// NOAA/NWS wind chill index; only valid at <= 50°F and sustained wind > 3 mph.
internal fun calculatedWindChillC(temperatureC: Double, windKmh: Double): Double? {
    if (!temperatureC.isFinite() || !windKmh.isFinite() || temperatureC > 10 || windKmh <= 3 * 1.609344) return null
    val t = temperatureC * 1.8 + 32
    val v = (windKmh / 1.609344).pow(0.16)
    return (35.74 + 0.6215 * t - 35.75 * v + 0.4275 * t * v - 32) / 1.8
}

// NWS/WPC Rothfusz heat index with low- and high-humidity adjustments.
internal fun calculatedHeatIndexC(temperatureC: Double, humidity: Double): Double? {
    if (!temperatureC.isFinite() || humidity !in 0.0..100.0 || temperatureC !in 20.0..50.0) return null
    val t = temperatureC * 1.8 + 32
    val r = humidity
    val simple = (0.5 * (t + 61 + (t - 68) * 1.2 + r * 0.094) + t) / 2
    if (simple < 80) return null
    var index = -42.379 + 2.04901523*t + 10.14333127*r - 0.22475541*t*r - 0.00683783*t*t -
        0.05481717*r*r + 0.00122874*t*t*r + 0.00085282*t*r*r - 0.00000199*t*t*r*r
    if (r < 13 && t in 80.0..112.0) index -= (13-r)/4 * sqrt((17-abs(t-95))/17)
    if (r > 85 && t in 80.0..87.0) index += (r-85)/10 * (87-t)/5
    return (index-32)/1.8
}


/** Fixed chronological slots, including missing intervals. No additional weather acquisition. */
internal fun indexedForecastValues(forecast: HourlyForecast, now: Instant, requestedHours: Int): Map<String, String> {
    if (requestedHours !in setOf(6, 12, 24)) return emptyMap()
    val first = Instant.ofEpochSecond((now.epochSecond + 3599) / 3600 * 3600)
    val byStart = forecast.hours.associateBy { it.start }
    val date = now.atZone(forecast.zone).toLocalDate()
    val timeFormat = DateTimeFormatter.ofPattern("EEE HH:mm")
    return buildMap {
        put("forecast_export_hours", requestedHours.toString())
        val hourlyText = mutableListOf<String>()
        for (index in 1..requestedHours) {
            val prefix = indexPrefix("h", index)
            val start = first.plusSeconds((index - 1) * 3600L)
            put("${prefix}_start_epoch", start.epochSecond.toString())
            val hour = byStart[start]
            hour?.temperature?.let { put("${prefix}_temp_c", it.toString()); put("${prefix}_temp_f", (it*1.8+32).toString()) }
            hour?.rain?.let { put("${prefix}_rain_chance", it.toString()) }
            hour?.code?.let { put("${prefix}_weather_icon", weatherVisual(it, hour.daylight).key) }
            hourlyText += "${start.atZone(forecast.zone).format(timeFormat)} · ${temperature(hour?.temperature, false)}"
        }
        put("hourly_summary", hourlyText.joinToString("\n"))
        val dailyText = mutableListOf<String>()
        for (index in 0..6) {
            val prefix = indexPrefix("d", index)
            val day = date.plusDays(index.toLong())
            val start = day.atStartOfDay(forecast.zone).toInstant()
            val end = day.plusDays(1).atStartOfDay(forecast.zone).toInstant()
            put("${prefix}_date", day.toString())
            val hours = forecast.window(start, java.time.Duration.between(start, end))
            val temps = hours.mapNotNull { it.temperature }
            val high = temps.takeIf { it.isNotEmpty() && it.size == hours.size }?.maxOrNull()
            val low = temps.takeIf { it.isNotEmpty() && it.size == hours.size }?.minOrNull()
            high?.let { put("${prefix}_high_c", it.toString()); put("${prefix}_high_f", (it*1.8+32).toString()) }
            low?.let { put("${prefix}_low_c", it.toString()); put("${prefix}_low_f", (it*1.8+32).toString()) }
            dailyText += "$day · ${temperature(low, false)} / ${temperature(high, false)}"
        }
        put("daily_summary", dailyText.joinToString("\n"))
    }
}
