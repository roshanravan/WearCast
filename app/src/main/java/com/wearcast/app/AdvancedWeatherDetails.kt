package com.wearcast.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.time.Instant
import java.time.format.DateTimeFormatter

@Composable
internal fun AdvancedWeatherDetails(root: JSONObject, forecast: HourlyForecast, city: String, aqi: Int,
    fahrenheit: Boolean, advancedEnabled: Boolean, onAdvanced: (Boolean) -> Unit, advancedAir: Boolean, onAdvancedAir: (Boolean) -> Unit, onClose: () -> Unit) {
    val mph = LocalMph.current
    val now = remember(root) { Instant.now() }
    val values = remember(root, forecast, aqi) { weatherDetailValues(root, forecast, aqi, now) }
    val reading = root.weatherForNow(forecast, now)
    var expanded by rememberSaveable { mutableStateOf("Temperature & comfort") }
    val fields = weatherDetailFields.filter { it.group !in setOf("Forecast", "Hourly forecast", "Daily forecast") && it.key !in setOf("wind_ms", "wind_knots", "gust_ms", "gust_knots", "visibility_m", "sunrise_epoch", "sunset_epoch", "weather_detail_schema") &&
        if (fahrenheit) it.key !in setOf("dewpoint_c", "precip_mm", "snow_depth_cm", "freezing_level_m", "visibility_km")
        else it.key !in setOf("dewpoint_f", "precip_in", "snow_depth_in", "freezing_level_ft", "visibility_mi") }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onClose) { Text("Back to Home") }
            Text("Weather details", style = MaterialTheme.typography.headlineMedium)
            Text(city, style = MaterialTheme.typography.titleMedium)
            Text("${root.sourceName()} · ${forecast.zone}")
            Text(if (forecast.isStale(now)) "Stale cached forecast" else "Cached forecast · ${reading?.basis?.label ?: "Current conditions unavailable"}", style = MaterialTheme.typography.bodySmall)
            Text("${temperature(reading?.hour?.temperature, fahrenheit)} · Feels ${temperature(reading?.hour?.apparent, fahrenheit)}", style = MaterialTheme.typography.titleLarge)
            FilterChip(advancedEnabled, { onAdvanced(!advancedEnabled) }, { Text("Additional forecast measurements") })
            Text("Optional additional forecast request for this city on refresh. Open-Meteo supports these measurements where the selected model provides them.", style = MaterialTheme.typography.bodySmall)
            FilterChip(advancedAir, { onAdvancedAir(!advancedAir) }, { Text("Additional air quality and pollen") })
            Text("Independent modeled CAMS air fields. Pollen depends on region and season; an unavailable value does not mean zero.", style = MaterialTheme.typography.bodySmall)
            Text("Hourly fields describe the forecast interval containing the current time. Missing measurements are unavailable for this cached source.", style = MaterialTheme.typography.bodySmall)
            fields.groupBy { it.group }.forEach { (group, metrics) ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { expanded = if (expanded == group) "" else group }) {
                            Text(if (expanded == group) "$group −" else "$group +", style = MaterialTheme.typography.titleMedium)
                        }
                        if (expanded == group) metrics.forEach { metric ->
                            Text(metric.label, style = MaterialTheme.typography.labelMedium)
                            val display = if (metric.unit == "Unix seconds") values[metric.key]?.toLongOrNull()?.let {
                                Instant.ofEpochSecond(it).atZone(forecast.zone).format(DateTimeFormatter.ofPattern("EEE, MMM d · HH:mm"))
                            } ?: "Unavailable" else metric.formatted(values)
                            Text(display, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            Text("Forecast", style = MaterialTheme.typography.titleMedium)
            var series by rememberSaveable { mutableStateOf("Temperature") }
            var horizon by rememberSaveable { mutableStateOf("Hourly") }
            Choices("Coverage", listOf("Hourly", "Daily"), horizon) { horizon = it }
            if (horizon == "Hourly") {
                Choices("Measurement", listOf("Temperature", "Wind", "Rain chance"), series) { series = it }
                val start = Instant.ofEpochSecond((now.epochSecond + 3599) / 3600 * 3600)
                val byTime = forecast.hours.associateBy { it.start }
                val hours = (0..23).map { start.plusSeconds(it * 3600L) }
                val samples = hours.map { instant -> byTime[instant]?.let { hour -> when (series) {
                    "Wind" -> hour.wind?.let { if (mph) it / 1.609344 else it }
                    "Rain chance" -> hour.rain
                    else -> hour.temperature?.let { if (fahrenheit) it * 1.8 + 32 else it }
                } } }
                val unit = when(series) { "Wind" -> if (mph) "mph" else "km/h"; "Rain chance" -> "%"; else -> if (fahrenheit) "°F" else "°C" }
                ForecastSeriesChart(samples, "$series ($unit)")
                val format = DateTimeFormatter.ofPattern("EEE HH:mm")
                hours.zip(samples).forEach { (instant, value) ->
                    Text("${instant.atZone(forecast.zone).format(format)} · ${value?.let { "%.1f".format(java.util.Locale.ROOT, it) + " $unit" } ?: "Unavailable"}")
                }
            } else {
                val daily = indexedForecastValues(forecast, now, 6)
                for (index in 0..6) {
                    val prefix = "d" + index.toString().padStart(2, '0')
                    val high = daily["${prefix}_high_c"]?.toDoubleOrNull()
                    val low = daily["${prefix}_low_c"]?.toDoubleOrNull()
                    Text("${daily["${prefix}_date"]} · ${temperature(low, fahrenheit)} / ${temperature(high, fahrenheit)}")
                }
            }
    }
}


@Composable
private fun ForecastSeriesChart(values: List<Double?>, label: String) {
    val samples = values.filterNotNull()
    if (samples.isEmpty()) {
        Text("No values available for this forecast series.")
        return
    }
    val low = samples.min(); val high = samples.max()
    val color = MaterialTheme.colorScheme.primary
    Text("$label · ${"%.1f".format(java.util.Locale.ROOT, low)}–${"%.1f".format(java.util.Locale.ROOT, high)}", style = MaterialTheme.typography.labelMedium)
    Canvas(Modifier.fillMaxWidth().height(100.dp).semantics { contentDescription = "$label chart. Numeric forecast values follow." }) {
        val range = (high - low).takeIf { it > 0 } ?: 1.0
        fun point(index: Int, value: Double) = Offset(size.width * index / (values.size - 1).coerceAtLeast(1),
            size.height - ((value - low) / range * size.height).toFloat())
        values.forEachIndexed { index, value ->
            if (value != null) {
                val current = point(index, value)
                drawCircle(color, radius = 2.dp.toPx(), center = current)
                if (index > 0) values[index - 1]?.let { drawLine(color, point(index - 1, it), current, strokeWidth = 2.dp.toPx()) }
            }
        }
    }
}
