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
    WeatherDetailField("wind_80m_kmh", "Wind speed at 80 m", "km/h", "Wind intelligence"),
    WeatherDetailField("wind_80m_mph", "Wind speed at 80 m", "mph", "Wind intelligence"),
    WeatherDetailField("wind_80m_dir_deg", "Wind from at 80 m", "°", "Wind intelligence"),
    WeatherDetailField("wind_80m_dir_cardinal", "Wind from at 80 m", "", "Wind intelligence"),
    WeatherDetailField("wind_120m_kmh", "Wind speed at 120 m", "km/h", "Wind intelligence"),
    WeatherDetailField("wind_120m_mph", "Wind speed at 120 m", "mph", "Wind intelligence"),
    WeatherDetailField("wind_120m_dir_deg", "Wind from at 120 m", "°", "Wind intelligence"),
    WeatherDetailField("wind_120m_dir_cardinal", "Wind from at 120 m", "", "Wind intelligence"),
    WeatherDetailField("wind_180m_kmh", "Wind speed at 180 m", "km/h", "Wind intelligence"),
    WeatherDetailField("wind_180m_mph", "Wind speed at 180 m", "mph", "Wind intelligence"),
    WeatherDetailField("wind_180m_dir_deg", "Wind from at 180 m", "°", "Wind intelligence"),
    WeatherDetailField("wind_180m_dir_cardinal", "Wind from at 180 m", "", "Wind intelligence"),
    WeatherDetailField("pressure_change_3h_hpa", "MSL pressure change in 3 forecast hours", "hPa", "Atmosphere"),
    WeatherDetailField("pressure_trend", "MSL pressure trend", "", "Atmosphere"),
    WeatherDetailField("temp_change_3h_c", "Temperature change in 3 forecast hours", "°C", "Temperature & comfort"),
    WeatherDetailField("temp_change_3h_f", "Temperature change in 3 forecast hours", "°F", "Temperature & comfort"),
    WeatherDetailField("requested_provider", "Requested provider", "", "Source"),
    WeatherDetailField("forecast_issued_epoch", "Forecast issue time", "Unix seconds", "Source"),
    WeatherDetailField("weather_kind", "Current reading basis", "", "Source"),
    WeatherDetailField("timezone", "Forecast timezone", "", "Source"),
    WeatherDetailField("aq_freshness", "Air quality freshness", "", "Air quality"),
    WeatherDetailField("lightning_potential", "Model lightning potential (15-min estimate)", "J/kg", "Atmosphere"),
    WeatherDetailField("cape_j_kg", "Model CAPE", "J/kg", "Atmosphere"),
    WeatherDetailField("next_precip_start_epoch", "Next forecast precipitation start", "Unix seconds", "Rain & snow"),
    WeatherDetailField("next_precip_end_epoch", "Next forecast precipitation end", "Unix seconds", "Rain & snow"),
    WeatherDetailField("feels_high_c", "Full-day apparent high", "°C", "Temperature & comfort"),
    WeatherDetailField("feels_high_f", "Full-day apparent high", "°F", "Temperature & comfort"),
    WeatherDetailField("feels_low_c", "Full-day apparent low", "°C", "Temperature & comfort"),
    WeatherDetailField("feels_low_f", "Full-day apparent low", "°F", "Temperature & comfort"),
    WeatherDetailField("wind_dominant_deg", "Vector mean wind from", "°", "Wind intelligence"),
    WeatherDetailField("wind_dominant_cardinal", "Vector mean wind from", "", "Wind intelligence"),
    WeatherDetailField("day_rain_mm", "Full-day rain", "mm", "Rain & snow"),
    WeatherDetailField("day_rain_in", "Full-day rain", "in", "Rain & snow"),
    WeatherDetailField("day_showers_mm", "Full-day showers", "mm", "Rain & snow"),
    WeatherDetailField("day_showers_in", "Full-day showers", "in", "Rain & snow"),
    WeatherDetailField("day_snowfall_cm", "Full-day snowfall", "cm", "Rain & snow"),
    WeatherDetailField("day_snowfall_in", "Full-day snowfall", "in", "Rain & snow"),
    WeatherDetailField("precip_hours", "Full-day wet hours", "h", "Rain & snow"),
    WeatherDetailField("precip_rate_mm_h", "One-hour mean precipitation rate", "mm/h", "Rain & snow"),
    WeatherDetailField("precip_rate_in_h", "One-hour mean precipitation rate", "in/h", "Rain & snow"),
    WeatherDetailField("uv_clear_max", "Full-day peak clear-sky UV", "index", "Sun & daylight"),
    WeatherDetailField("sunshine_seconds", "Full-day modeled sunshine duration", "s", "Sun & daylight"),
    WeatherDetailField("solar_daily_mj_m2", "Full-day solar energy", "MJ/m²", "Sun & daylight"),
    WeatherDetailField("aq_carbon_dioxide", "Carbon dioxide", "ppm", "Air quality"),
    WeatherDetailField("aq_methane", "Methane", "μg/m³", "Air quality"),
    WeatherDetailField("aq_ammonia", "Ammonia", "μg/m³", "Air quality"),
    WeatherDetailField("alert_status", "Official NWS warning status", "", "Official warnings"),
    WeatherDetailField("alert_count", "Active official alerts", "", "Official warnings"),
    WeatherDetailField("alert_title", "Official warning title", "", "Official warnings"),
    WeatherDetailField("alert_severity", "Official warning severity", "", "Official warnings"),
    WeatherDetailField("alert_expires_epoch", "Official warning expiry", "Unix seconds", "Official warnings"),
    WeatherDetailField("alert_url", "Official warning link", "", "Official warnings"),
    WeatherDetailField("station_id", "Observation station", "", "Source"),
    WeatherDetailField("station_observed_epoch", "Station observation time", "Unix seconds", "Source"),
    WeatherDetailField("station_distance_km", "Distance to station", "km", "Source"),
    WeatherDetailField("frost_point_c", "Calculated frost point over ice", "°C", "Temperature & comfort"),
    WeatherDetailField("frost_point_f", "Calculated frost point over ice", "°F", "Temperature & comfort"),
    WeatherDetailField("headwind_kmh", "Headwind component", "km/h", "Wind intelligence"),
    WeatherDetailField("headwind_mph", "Headwind component", "mph", "Wind intelligence"),
    WeatherDetailField("tailwind_kmh", "Tailwind component", "km/h", "Wind intelligence"),
    WeatherDetailField("tailwind_mph", "Tailwind component", "mph", "Wind intelligence"),
    WeatherDetailField("crosswind_kmh", "Crosswind magnitude", "km/h", "Wind intelligence"),
    WeatherDetailField("crosswind_mph", "Crosswind magnitude", "mph", "Wind intelligence"),
    WeatherDetailField("wind_heading_deg", "Selected true-north heading", "°", "Wind intelligence"),
    WeatherDetailField("crosswind_side", "Wind from crosswind side", "", "Wind intelligence"),
    WeatherDetailField("snow_level_m", "Snowfall limit above sea level", "m", "Rain & snow"),
    WeatherDetailField("snow_level_ft", "Snowfall limit above sea level", "ft", "Rain & snow"),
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
    WeatherDetailField("uv_clear", "Clear-sky UV index", "", "Sun & daylight"),
    WeatherDetailField("env_advisory_level", "Environmental advisory level", "", "Environmental advisory"),
    WeatherDetailField("env_advisory_summary", "Environmental advisory summary", "", "Environmental advisory"),
    WeatherDetailField("env_aqi_scheme", "Active AQI standard", "", "Environmental advisory"),
    WeatherDetailField("env_aqi_category", "Active AQI category", "", "Environmental advisory"),
    WeatherDetailField("env_dominant_pollutant", "Verified dominant pollutant", "", "Environmental advisory"),
    WeatherDetailField("env_uv_category", "UV index category", "", "Environmental advisory"),
    WeatherDetailField("env_gear_summary", "Protective gear summary", "", "Environmental advisory"),
    WeatherDetailField("env_outdoor_window_status", "Outdoor window status", "", "Environmental advisory"),
    WeatherDetailField("env_outdoor_window_start_epoch", "Outdoor window start", "Unix seconds", "Environmental advisory"),
    WeatherDetailField("env_outdoor_window_end_epoch", "Outdoor window end", "Unix seconds", "Environmental advisory"),
    WeatherDetailField("env_data_freshness", "Environmental data freshness", "", "Environmental advisory"),
    WeatherDetailField("env_rules_version", "Environmental rules version", "", "Environmental advisory")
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

internal fun weatherDetailValues(root: JSONObject, forecast: HourlyForecast, aqi: Int, now: Instant, heading: Int? = null): Map<String, String> = buildMap {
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
    val feelsHigh = fullDay({ it.apparent }) { it.max() }; val feelsLow = fullDay({ it.apparent }) { it.min() }
    measure("feels_high_c", feelsHigh); measure("feels_high_f", cToF(feelsHigh))
    measure("feels_low_c", feelsLow); measure("feels_low_f", cToF(feelsLow))
    val mean = fullDay({ it.temperature }) { it.average() }
    measure("mean_c", mean); measure("mean_f", cToF(mean))
    if (daily.isNotEmpty() && daily.all { it.wind != null && it.windDirection != null && it.windDirection in 0.0..360.0 }) {
        val x = daily.sumOf { hour -> hour.wind!! * kotlin.math.cos(Math.toRadians(hour.windDirection!!)) }
        val y = daily.sumOf { hour -> hour.wind!! * kotlin.math.sin(Math.toRadians(hour.windDirection!!)) }
        if (kotlin.math.hypot(x, y) > 0.001) {
            val direction = (Math.toDegrees(kotlin.math.atan2(y, x)) + 360) % 360
            measure("wind_dominant_deg", direction); windCardinal(direction)?.let { put("wind_dominant_cardinal", it) }
        }
    }
    val total = fullDay({ it.precipitationMm }) { it.sum() }
    measure("precip_hours", fullDay({ it.precipitationMm }) { values -> values.count { it >= 0.1 }.toDouble() })
    measure("day_precip_mm", total); measure("day_precip_in", total?.div(25.4))
    measure("day_rain_chance_max", fullDay({ it.rain }) { it.max() })
    measure("uv_max", fullDay({ it.uv }) { it.max() })
    val windMax = fullDay({ it.wind }) { it.max() }; val gustMax = fullDay({ it.gusts }) { it.max() }
    measure("wind_max_kmh", windMax); measure("wind_max_mph", windMax?.div(1.609344))
    measure("gust_max_kmh", gustMax); measure("gust_max_mph", gustMax?.div(1.609344))
    val dew = hour?.dewPoint
    val frost = dew?.let(::calculatedFrostPointC)
    measure("frost_point_c", frost); measure("frost_point_f", cToF(frost))
    measure("dewpoint_c", dew)
    measure("dewpoint_f", dew?.let { it * 1.8 + 32 })
    val direction = hour?.windDirection?.takeIf { it in 0.0..360.0 }
    measure("wind_dir_deg", direction)
    direction?.let { windCardinal(it) }?.let { put("wind_dir_cardinal", it) }
    val wind = current?.wind ?: hour?.wind
    val gust = current?.gusts ?: hour?.gusts
    if (heading != null && heading in 0..359) {
        put("wind_heading_deg", heading.toString())
        val sustained = hour?.wind
        if (direction != null && sustained != null) putAll(windComponents(sustained, direction, heading))
    }
    measure("wind_ms", wind?.div(3.6)); measure("wind_knots", wind?.div(1.852))
    measure("gust_ms", gust?.div(3.6)); measure("gust_knots", gust?.div(1.852))
    wind?.let(::beaufortForce)?.let { put("beaufort", it.toString()); put("beaufort_label", beaufortLabels[it]) }
    val precip = hour?.precipitationMm?.takeIf { it >= 0 }
    measure("precip_mm", precip); measure("precip_in", precip?.div(25.4))
    measure("precip_rate_mm_h", precip); measure("precip_rate_in_h", precip?.div(25.4))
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
        for (key in listOf("pm2_5", "pm10", "carbon_monoxide", "nitrogen_dioxide", "sulphur_dioxide", "ozone", "dust", "aerosol_optical_depth", "carbon_dioxide", "methane", "ammonia")) measure("aq_$key", airDetails.number(key))
        for (name in listOf("alder", "birch", "grass", "mugwort", "olive", "ragweed")) measure("pollen_$name", airDetails.number("${name}_pollen"))
    }
    put("actual_provider", root.sourceName())
    WeatherRegistry.choice(root.optString("wc_requested_source"))?.let { put("requested_provider", it.sourceLabel) }
    parseInstant(root.optString("wc_issued"))?.let { put("forecast_issued_epoch", it.epochSecond.toString()) }
    root.weatherForNow(forecast, now)?.let { put("weather_kind", it.basis.label) }
    put("timezone", forecast.zone.id)
    if (root.optString("current_kind") == "Observation") {
        val observation = root.optJSONObject("current")
        observation?.optString("station_id")?.takeIf { it.isNotBlank() }?.let { put("station_id", it) }
        observation?.number("epoch_time")?.let { put("station_observed_epoch", it.toLong().toString()) }
        measure("station_distance_km", observation?.number("station_distance_km"))
    }
    if (airUpdated > 0) put("aq_freshness", if (freshUsAqi(aqi, airUpdated, now) != null) "current" else "stale")
    val next = forecast.hours.filter { it.start >= now }.take(24)
    val firstWet = next.firstOrNull { (it.precipitationMm ?: 0.0) >= 0.1 }
    if (firstWet != null) {
        put("next_precip_start_epoch", firstWet.start.epochSecond.toString())
        val wet = next.dropWhile { it.start < firstWet.start }.takeWhile { (it.precipitationMm ?: -1.0) >= 0.1 }
        if (wet.zipWithNext().all { (a,b) -> a.start.plusSeconds(3600) == b.start }) {
            val endOfWet = wet.last().start.plusSeconds(3600)
            if (next.any { it.start == endOfWet && it.precipitationMm != null && it.precipitationMm < 0.1 }) put("next_precip_end_epoch", endOfWet.epochSecond.toString())
        }
    }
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
        for (height in listOf(80, 120, 180)) {
            val speed = extra("wind_speed_${height}m"); val directionAtHeight = extra("wind_direction_${height}m")?.takeIf { it in 0.0..360.0 }
            measure("wind_${height}m_kmh", speed); measure("wind_${height}m_mph", speed?.div(1.609344))
            measure("wind_${height}m_dir_deg", directionAtHeight); directionAtHeight?.let(::windCardinal)?.let { put("wind_${height}m_dir_cardinal", it) }
        }
        measure("cape_j_kg", extra("cape"))
        val previous = forecast.hours.firstOrNull { it.start == hour.start.minusSeconds(10800) }
        if (previous?.temperature != null && hour.temperature != null) {
            val delta = hour.temperature - previous.temperature
            measure("temp_change_3h_c", delta); measure("temp_change_3h_f", delta * 1.8)
        }
        val snowLevel = extra("snowfall_height")
        measure("snow_level_m", snowLevel); measure("snow_level_ft", snowLevel?.div(0.3048))
        val msl = extra("pressure_msl"); val surface = extra("surface_pressure")
        val priorIndex = (0 until (times?.length() ?: 0)).firstOrNull { times?.optLong(it) == hour.start.minusSeconds(10800).epochSecond }
        val priorMsl = priorIndex?.let { supplement?.optJSONArray("pressure_msl")?.optDouble(it) }?.takeIf { it.isFinite() && it > 0 }
        if (msl != null && priorMsl != null) {
            val delta = msl - priorMsl
            measure("pressure_change_3h_hpa", delta)
            put("pressure_trend", when { delta >= 1 -> "Rising"; delta <= -1 -> "Falling"; else -> "Steady" })
        }
        measure("pressure_msl_hpa", msl); measure("pressure_msl_inhg", msl?.div(33.8638867))
        measure("pressure_surface_hpa", surface); measure("pressure_surface_inhg", surface?.div(33.8638867))
        for ((api, key) in mapOf("cloud_cover" to "cloud_cover_pct", "cloud_cover_low" to "cloud_low_pct", "cloud_cover_mid" to "cloud_mid_pct", "cloud_cover_high" to "cloud_high_pct")) measure(key, extra(api)?.takeIf { it in 0.0..100.0 })
        fun dailyExtra(api: String, aggregate: (List<Double>) -> Double): Double? {
            if (daily.isEmpty() || supplement == null || times == null) return null
            val indices = (0 until times.length()).associateBy { times.optLong(it) }
            val series = supplement.optJSONArray(api) ?: return null
            val samples = daily.mapNotNull { sample -> indices[sample.start.epochSecond]?.let { series.optDouble(it) }?.takeIf { it.isFinite() && it >= 0 } }
            return samples.takeIf { it.size == daily.size }?.let(aggregate)
        }
        val dayRain = dailyExtra("rain") { it.sum() }; val dayShowers = dailyExtra("showers") { it.sum() }; val daySnow = dailyExtra("snowfall") { it.sum() }
        measure("day_rain_mm", dayRain); measure("day_rain_in", dayRain?.div(25.4))
        measure("day_showers_mm", dayShowers); measure("day_showers_in", dayShowers?.div(25.4))
        measure("day_snowfall_cm", daySnow); measure("day_snowfall_in", daySnow?.div(2.54))
        measure("uv_clear_max", dailyExtra("uv_index_clear_sky") { it.max() })
        measure("sunshine_seconds", dailyExtra("sunshine_duration") { it.sum() })
        measure("solar_daily_mj_m2", dailyExtra("shortwave_radiation") { it.sum() * 0.0036 })
        val rain = extra("rain"); val showers = extra("showers"); val snowfall = extra("snowfall") ?: extra("nws_snowfall")?.div(10)
        measure("rain_mm", rain); measure("rain_in", rain?.div(25.4))
        measure("showers_mm", showers); measure("showers_in", showers?.div(25.4))
        measure("snowfall_cm", snowfall); measure("snowfall_in", snowfall?.div(2.54))
        measure("solar_w_m2", extra("shortwave_radiation")); measure("solar_direct_w_m2", extra("direct_radiation")); measure("solar_diffuse_w_m2", extra("diffuse_radiation"))
        measure("uv_clear", extra("uv_index_clear_sky"))
    }
    val lightning = root.optJSONObject("wc_lightning_15")
    val lightningTimes = lightning?.optJSONArray("time")
    val lightningIndex = (0 until (lightningTimes?.length() ?: 0)).firstOrNull { index ->
        val time = lightningTimes?.optLong(index) ?: return@firstOrNull false
        now.epochSecond >= time && now.epochSecond < time + 900
    }
    measure("lightning_potential", lightningIndex?.let { lightning?.optJSONArray("lightning_potential")?.optDouble(it) }?.takeIf { it >= 0 && it.isFinite() })
    val lat = root.number("wc_requested_lat"); val lon = root.number("wc_requested_lon")
    if (lat != null && lon != null) runCatching { astronomyValues(lat, lon, forecast.zone, now) }.getOrNull()?.let { putAll(it) }
    // General non-sensitive environmental summary (never exposes personal audience or lifestyle overrides).
    val generalAdvisory = evaluateEnvironmentalAdvisory(
        root = root,
        forecast = forecast,
        rawUsAqi = aqi,
        now = now,
        audiences = setOf(EnvironmentalAudience.GENERAL_ADULT),
        advancedAirEnabled = root.has("wc_air_details")
    )
    put("env_advisory_level", generalAdvisory.severity.label)
    put("env_advisory_summary", generalAdvisory.summary.take(180))
    generalAdvisory.activeAqiScheme?.let { put("env_aqi_scheme", it.label) }
    if (generalAdvisory.activeAqiCategoryLabel != "Unavailable") put("env_aqi_category", generalAdvisory.activeAqiCategoryLabel)
    if (generalAdvisory.dominantPollutant != DominantPollutant.UNKNOWN) put("env_dominant_pollutant", generalAdvisory.dominantPollutant.label)
    generalAdvisory.uvCategory?.let { put("env_uv_category", it.label) }
    if (generalAdvisory.recommendedGear.isNotEmpty()) {
        put("env_gear_summary", generalAdvisory.recommendedGear.take(4).joinToString(" · ") { it.gear.displayName })
    }
    val outdoorPlan = OutdoorActivityAdvisor.evaluate(
        root = root,
        forecast = forecast,
        request = ActivityRequest(),
        now = now,
        rawUsAqi = aqi,
        audiences = setOf(EnvironmentalAudience.GENERAL_ADULT)
    )
    put("env_outdoor_window_status", outdoorPlan.bestWindow?.label ?: outdoorPlan.statusSummary.take(120))
    outdoorPlan.bestWindow?.let { win ->
        put("env_outdoor_window_start_epoch", win.start.epochSecond.toString())
        put("env_outdoor_window_end_epoch", win.end.epochSecond.toString())
    }
    put("env_data_freshness", if (forecast.isStale(now)) "stale" else "current")
    put("env_rules_version", ENVIRONMENTAL_RULES_VERSION)
    put("weather_detail_schema", "2")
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
internal fun indexedForecastValues(forecast: HourlyForecast, now: Instant, requestedHours: Int, imperial: Boolean? = null, icons: Boolean = true): Map<String, String> {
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
            hour?.temperature?.let { if (imperial != true) put("${prefix}_temp_c", it.toString()); if (imperial != false) put("${prefix}_temp_f", (it*1.8+32).toString()) }
            hour?.rain?.let { put("${prefix}_rain_chance", it.toString()) }
            if (icons) hour?.code?.let { put("${prefix}_weather_icon", weatherVisual(it, hour.daylight).key) }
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
            high?.let { if (imperial != true) put("${prefix}_high_c", it.toString()); if (imperial != false) put("${prefix}_high_f", (it*1.8+32).toString()) }
            low?.let { if (imperial != true) put("${prefix}_low_c", it.toString()); if (imperial != false) put("${prefix}_low_f", (it*1.8+32).toString()) }
            dailyText += "$day · ${temperature(low, false)} / ${temperature(high, false)}"
        }
        put("daily_summary", dailyText.joinToString("\n"))
    }
}


internal fun officialAlertValues(enabled: Boolean, eligible: Boolean, reading: AlertReading): Map<String, String> = buildMap {
    put("alert_status", when { !enabled -> "Disabled"; !eligible -> "Outside NWS coverage"; !reading.available -> "Unavailable or stale"; reading.alerts.isEmpty() -> "No active alerts"; else -> "Active official alerts" })
    if (enabled && eligible && reading.available) {
        put("alert_count", reading.alerts.size.toString())
        reading.alerts.firstOrNull()?.let { alert ->
            put("alert_title", alert.title); put("alert_severity", alert.severity)
            put("alert_expires_epoch", alert.expires.epochSecond.toString()); put("alert_url", alert.url)
        }
    }
}


// WMO Magnus vapor-pressure approximation over water and ice, as documented by NPL.
internal fun calculatedFrostPointC(dewPointC: Double): Double? {
    if (!dewPointC.isFinite() || dewPointC !in -45.0..0.0) return null
    val logPressure = 17.62 * dewPointC / (243.12 + dewPointC)
    return 272.62 * logPressure / (22.46 - logPressure)
}

internal fun windComponents(speed: Double, direction: Double, heading: Int): Map<String, String> {
    if (!speed.isFinite() || speed < 0 || direction !in 0.0..360.0 || heading !in 0..359) return emptyMap()
    val angle = Math.toRadians(direction - heading)
    val along = speed * kotlin.math.cos(angle)
    val across = speed * kotlin.math.sin(angle)
    val head = along.coerceAtLeast(0.0); val tail = (-along).coerceAtLeast(0.0); val cross = kotlin.math.abs(across)
    return mapOf("headwind_kmh" to head.toString(), "headwind_mph" to (head/1.609344).toString(),
        "tailwind_kmh" to tail.toString(), "tailwind_mph" to (tail/1.609344).toString(), "crosswind_kmh" to cross.toString(),
        "crosswind_mph" to (cross/1.609344).toString(), "crosswind_side" to when { across > 0.001 -> "Right"; across < -0.001 -> "Left"; else -> "None" })
}


internal val snapshotMeasurements = listOf(
    WeatherDetailField("wind_kmh", "Wind speed", "km/h", "Wind intelligence"),
    WeatherDetailField("wind_mph", "Wind speed", "mph", "Wind intelligence"),
    WeatherDetailField("gust_kmh", "Wind gusts", "km/h", "Wind intelligence"),
    WeatherDetailField("gust_mph", "Wind gusts", "mph", "Wind intelligence"),
    WeatherDetailField("rain_chance", "Rain probability", "%", "Rain & snow"),
    WeatherDetailField("humidity", "Humidity", "%", "Atmosphere"),
    WeatherDetailField("uv", "UV index", "", "Sun & daylight"),
    WeatherDetailField("temp_c", "Air temperature", "°C", "Temperature & comfort"),
    WeatherDetailField("temp_f", "Air temperature", "°F", "Temperature & comfort"),
    WeatherDetailField("feels_c", "Feels like", "°C", "Temperature & comfort"),
    WeatherDetailField("feels_f", "Feels like", "°F", "Temperature & comfort")
) + weatherDetailFields

internal fun snapshotValues(root: JSONObject, forecast: HourlyForecast, aqi: Int, now: Instant, heading: Int? = null): Map<String, String> = buildMap {
    putAll(weatherDetailValues(root, forecast, aqi, now, heading))
    val reading = root.weatherForNow(forecast, now)?.hour
    val hourly = forecast.hours.firstOrNull { it.start <= now && now < it.start.plusSeconds(3600) }
    val values = mapOf("wind_kmh" to reading?.wind, "wind_mph" to reading?.wind?.div(1.609344),
        "gust_kmh" to reading?.gusts, "gust_mph" to reading?.gusts?.div(1.609344), "rain_chance" to hourly?.rain,
        "humidity" to reading?.humidity, "uv" to hourly?.uv, "temp_c" to reading?.temperature, "temp_f" to reading?.temperature?.let { it*1.8+32 },
        "feels_c" to reading?.apparent, "feels_f" to reading?.apparent?.let { it*1.8+32 })
    values.forEach { (key, value) -> if (value != null && value.isFinite()) put(key, value.toString()) }
}
