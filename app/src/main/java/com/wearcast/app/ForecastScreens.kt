package com.wearcast.app

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.json.JSONObject
import kotlin.math.roundToInt

enum class DisplayMode(val label: String) { SIMPLE("Simple"), BALANCED("Balanced"), DETAILED("Detailed") }

fun temperature(value: Double?, fahrenheit: Boolean): String = value?.let {
    if (fahrenheit) "${(it * 1.8 + 32).roundToInt()} °F" else "${it.roundToInt()} °C"
} ?: "Unavailable"

private fun wind(value: Double?, fahrenheit: Boolean): String = value?.let {
    if (fahrenheit) "${(it / 1.609344).roundToInt()} mph" else "${it.roundToInt()} km/h"
} ?: "Unavailable"

private fun condition(code: Int?): String = when (code) {
    0 -> "Clear"
    1, 2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    in 51..57 -> "Drizzle"
    in 61..67, in 80..82 -> "Rain"
    in 71..77, 85, 86 -> "Snow"
    95, 96, 99 -> "Thunderstorms"
    else -> "Conditions unavailable"
}

@Composable
private fun ForecastCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun OutfitRows(outfit: Outfit, limit: Int = Int.MAX_VALUE) {
    outfit.rows().take(limit).forEach { (category, text) ->
        val colors = MaterialTheme.colorScheme
        val (icon, color) = when (category) {
            ClothingCategory.BASE, ClothingCategory.MIDDLE, ClothingCategory.OUTER -> "\u25A4" to colors.primary
            ClothingCategory.LOWER, ClothingCategory.FOOTWEAR, ClothingCategory.SOCKS -> "\u25A5" to colors.secondary
            ClothingCategory.ACCESSORY -> "\u25C8" to colors.tertiary
            ClothingCategory.EQUIPMENT -> "\u25A3" to colors.tertiary
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(icon, Modifier.clearAndSetSemantics {}.background(color.copy(alpha = 0.13f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp), color = color)
            Text(text)
        }
    }
}

@Composable
fun TodayForecast(
    root: JSONObject,
    forecast: HourlyForecast,
    catalog: ClothingCatalog,
    sensitivity: Int,
    fahrenheit: Boolean,
    aqi: Int,
    detail: DisplayMode,
    onShare: (String) -> Unit
) {
    val current = root.optJSONObject("current")
    val days = remember(forecast) { forecast.byLocalDay() }
    val today = Instant.now().atZone(forecast.zone).toLocalDate()
    val todayHours = days[today].orEmpty()
    val engine = remember(catalog) { RecommendationEngine(catalog) }
    val request = remember(sensitivity) { ActivityRequest(sensitivity = sensitivity) }
    val outfit = remember(engine, request, todayHours) { engine.recommend(request, todayHours) }
    val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
    ForecastCard(today.format(dateFormat)) {
        Text(temperature(current?.number("temperature_2m"), fahrenheit), style = MaterialTheme.typography.displayMedium)
        val code = current?.number("weather_code")?.toInt()
        val symbol = when (code) {
            0 -> if (current?.number("is_day") == 0.0) "\u263E" else "\u2600"
            1, 2, 3, 45, 48 -> "\u2601"
            71, 73, 75, 77, 85, 86 -> "\u2744"
            95, 96, 99 -> "\u26A1"
            null -> ""
            else -> "\u2614"
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (symbol.isNotBlank()) Text(symbol, Modifier.clearAndSetSemantics {}, color = MaterialTheme.colorScheme.primary)
            Text(condition(code))
        }
        Text("Feels like ${temperature(current?.number("apparent_temperature"), fahrenheit)}")
        if (detail != DisplayMode.SIMPLE) {
            Text("Wind · ${wind(current?.number("wind_speed_10m"), fahrenheit)}")
            val rain = todayHours.mapNotNull { it.rain }.maxOrNull()
            val uv = todayHours.mapNotNull { it.uv }.maxOrNull()
            Text("Today's precipitation chance · ${rain?.roundToInt()?.let { "$it%" } ?: "Unavailable"}")
            Text("Peak UV · ${uv?.roundToInt() ?: "Unavailable"} · US AQI · ${aqi.takeIf { it >= 0 } ?: "Unavailable"}")
            if (uv != null && uv >= 3) Text("Use sun protection.")
            if (aqi > 100) Text("Check local air quality guidance before prolonged exertion.")
        }
    }
    ForecastCard("What to wear") {
        OutfitRows(outfit, if (detail == DisplayMode.SIMPLE) 3 else Int.MAX_VALUE)
        outfit.advice.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        TextButton(onClick = { onShare(outfit.summary()) }) { Text("Share advice") }
    }
    days.entries.filter { it.key >= today }.take(7).forEach { (date, hours) ->
        key(date) {
            var expanded by rememberSaveable { mutableStateOf(false) }
            val values = hours.mapNotNull { it.temperature ?: it.apparent }
            val dominant = hours.mapNotNull { it.code }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
            OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
                Text("${date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))} · ${temperature(values.minOrNull(), fahrenheit)} / ${temperature(values.maxOrNull(), fahrenheit)} · ${condition(dominant)}")
            }
            if (expanded) {
                val periods = listOf("Morning" to 6..10, "Afternoon" to 11..15, "Evening" to 16..20, "Night" to (0..5))
                periods.forEach { (label, range) ->
                    val period = hours.filter { it.start.atZone(forecast.zone).hour.let { hour -> hour in range || label == "Night" && hour >= 21 } }
                    val wear = remember(period, request) { engine.recommend(request, period) }
                    ForecastCard(label) {
                        if (period.isEmpty()) Text("Forecast unavailable") else {
                            Text("Feels like ${temperature(period.mapNotNull { it.apparent }.minOrNull(), fahrenheit)}")
                            OutfitRows(wear, if (detail == DisplayMode.SIMPLE) 2 else 8)
                            if (detail == DisplayMode.DETAILED) wear.advice.forEach { Text(it) }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityForecast(
    context: Context,
    forecast: HourlyForecast,
    catalog: ClothingCatalog,
    sensitivity: Int,
    initial: ActivityProfile,
    fahrenheit: Boolean
) {
    var profile by rememberSaveable(initial) { mutableStateOf(initial.takeUnless { it == ActivityProfile.EVERYDAY } ?: ActivityProfile.WALKING) }
    var variant by rememberSaveable(profile) { mutableStateOf(profile.variants.first()) }
    var exertion by rememberSaveable(profile) { mutableStateOf(Exertion.MODERATE) }
    var minutes by rememberSaveable { mutableIntStateOf(60) }
    var start by rememberSaveable(forecast.zone) { mutableStateOf(LocalDateTime.now(forecast.zone).withSecond(0).withNano(0)) }
    var laterOffset by rememberSaveable(forecast.zone) { mutableStateOf(false) }
    val request = ActivityRequest(profile, variant, exertion, Duration.ofMinutes(minutes.toLong()), sensitivity)
    val offsets = forecast.zone.rules.getValidOffsets(start)
    val instant = offsets.getOrNull(if (laterOffset) 1 else 0)?.let(start::toInstant)
    val now = Instant.now()
    val hours = remember(forecast, instant, request.duration) { instant?.let { forecast.window(it, request.duration) }.orEmpty() }
    val engine = remember(catalog) { RecommendationEngine(catalog) }
    val outfit = remember(engine, request, hours) { engine.recommend(request, hours) }
    val suggestions = remember(forecast, request) { ActivityPlanner.suggest(forecast, request, now) }
    val selected = instant?.let { ActivityPlanner.assess(forecast, request, it, now) }
    val format = DateTimeFormatter.ofPattern("EEE, MMM d · HH:mm z")
    Text("Plan an activity", style = MaterialTheme.typography.headlineMedium)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ActivityProfile.entries.forEach { option ->
            FilterChip(profile == option, { profile = option }, { Text(option.label) })
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        profile.variants.forEach { option -> FilterChip(variant == option, { variant = option }, { Text(option) }) }
    }
    Text("Exertion")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Exertion.entries.forEach { option ->
            FilterChip(exertion == option, { exertion = option }, { Text(option.name.lowercase().replaceFirstChar { it.titlecase() }) })
        }
    }
    Text("Duration")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(30, 60, 120, 240, 480, 720, 1440).forEach { option ->
            FilterChip(minutes == option, { minutes = option }, { Text(if (option < 60) "$option min" else "${option / 60} hr") })
        }
    }
    Text("Start time · ${forecast.zone.id}")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = {
            DatePickerDialog(context, { _, year, month, day -> laterOffset = false; start = start.withDayOfMonth(1).withYear(year).withMonth(month + 1).withDayOfMonth(day) },
                start.year, start.monthValue - 1, start.dayOfMonth).show()
        }) { Text(start.toLocalDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))) }
        OutlinedButton(onClick = {
            TimePickerDialog(context, { _, hour, minute -> laterOffset = false; start = start.withHour(hour).withMinute(minute) }, start.hour, start.minute, false).show()
        }) { Text(start.toLocalTime().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))) }
    }
    if (offsets.size == 2) FilterChip(laterOffset, { laterOffset = !laterOffset }, { Text("Use second occurrence after clock change") })
    ForecastCard("Outfit and equipment") {
        when {
            offsets.isEmpty() -> Text("This local time is skipped by a clock change. Choose another time.")
            hours.isEmpty() -> Text("Hourly forecast coverage is unavailable for the full duration. General equipment guidance follows.")
            else -> Text("Feels like ${temperature(hours.mapNotNull { it.apparent }.minOrNull(), fahrenheit)}")
        }
        OutfitRows(outfit)
        outfit.advice.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        forecast.daylight[start.toLocalDate()]?.let { (sunrise, sunset) ->
            val clock = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
            Text("Sunrise ${sunrise.atZone(forecast.zone).format(clock)} · Sunset ${sunset.atZone(forecast.zone).format(clock)}")
        }
        selected?.concerns?.forEach { Text(it) }
        if (selected?.incomplete == true) Text("Some forecast fields are unavailable.")
        val first = hours.firstOrNull()
        if (first != null) {
            first.gusts?.let { Text("Gusts · ${wind(it, fahrenheit)}") }
            first.windDirection?.let { Text("Wind direction · ${it.roundToInt()}°") }
            first.visibility?.let { Text("Visibility · ${"%.1f".format(it / 1000)} km") }
            first.dewPoint?.let { Text("Dew point · ${temperature(it, fahrenheit)}") }
            first.snowDepth?.let { Text("Snow depth at forecast grid · ${(it * 100).roundToInt()} cm") }
            first.freezingLevel?.let { Text("Freezing level · ${it.roundToInt()} m") }
            forecast.elevation?.let { Text("Forecast elevation · ${it.roundToInt()} m") }
        }
    }
    ForecastCard("Suggested weather windows") {
        if (forecast.isStale(now)) Text("Cached forecast is stale. Refresh before relying on these comparisons.")
        if (suggestions.isEmpty()) Text("No contiguous forecast windows fit this duration.")
        suggestions.forEach { window ->
            val zoned = window.start.atZone(forecast.zone)
            TextButton(onClick = {
                start = zoned.toLocalDateTime()
                laterOffset = forecast.zone.rules.getValidOffsets(start).getOrNull(1) == zoned.offset
            }) { Text("${zoned.format(format)} – ${window.end.atZone(forecast.zone).format(format)}") }
            (window.reasons + window.concerns).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            if (window.incomplete) Text("Some forecast fields are unavailable.")
        }
        Text("Forecast comparisons are general guidance. Check official weather warnings and local conditions.")
    }
}
