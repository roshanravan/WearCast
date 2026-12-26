@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.wearcast.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt

@Composable
internal fun AdvancedWeatherDetails(
    root: JSONObject,
    forecast: HourlyForecast,
    city: String,
    aqi: Int,
    fahrenheit: Boolean,
    advancedEnabled: Boolean,
    onAdvanced: (Boolean) -> Unit,
    advancedAir: Boolean,
    onAdvancedAir: (Boolean) -> Unit,
    alertFields: Map<String, String>,
    heading: Int?,
    onHeading: (Int?) -> Unit,
    alertReading: AlertReading = AlertReading(emptyList(), false),
    detailsSettings: WeatherDetailsSettings = WeatherDetailsSettings(),
    onDetailsSettings: (WeatherDetailsSettings) -> Unit = {},
    audiences: Set<EnvironmentalAudience> = setOf(EnvironmentalAudience.GENERAL_ADULT),
    onAudiences: (Set<EnvironmentalAudience>) -> Unit = {},
    ownedWardrobe: List<WardrobeItem>? = null,
    onCompare: (() -> Unit)? = null,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val mph = LocalMph.current
    val speedUnit = if (mph) "mph" else "km/h"
    val tempUnit = if (fahrenheit) "°F" else "°C"
    val now by produceState(Instant.now()) {
        while (true) {
            value = Instant.now()
            kotlinx.coroutines.delay(60_000 - value.toEpochMilli() % 60_000)
        }
    }
    val calculated by produceState(emptyMap<String, String>(), root, forecast, aqi, heading, now) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            snapshotValues(root, forecast, aqi, now, heading)
        }
    }
    val values = calculated + alertFields
    val reading = remember(root, forecast, now) { root.weatherForNow(forecast, now) }
    val advisory = remember(root, forecast, aqi, now, alertReading.alerts, audiences, advancedAir, ownedWardrobe) {
        evaluateEnvironmentalAdvisory(
            root = root,
            forecast = forecast,
            rawUsAqi = aqi,
            now = now,
            alerts = alertReading.alerts,
            audiences = audiences,
            advancedAirEnabled = advancedAir,
            ownedWardrobe = ownedWardrobe
        )
    }
    var advisorActivity by rememberSaveable { mutableStateOf(ActivityProfile.WALKING) }
    var advisorMinutes by rememberSaveable { mutableIntStateOf(60) }
    val activityPlan = remember(root, forecast, advisorActivity, advisorMinutes, now, alertReading.alerts, aqi, audiences) {
        OutdoorActivityAdvisor.evaluate(
            root = root,
            forecast = forecast,
            request = ActivityRequest(advisorActivity, duration = Duration.ofMinutes(advisorMinutes.toLong())),
            now = now,
            alerts = alertReading.alerts,
            rawUsAqi = aqi,
            audiences = audiences
        )
    }

    var headingText by rememberSaveable(city) { mutableStateOf(heading?.toString().orEmpty()) }
    var customizeOpen by rememberSaveable { mutableStateOf(false) }
    var horizon by rememberSaveable { mutableStateOf("Hourly") }

    val timeFormat = remember { DateTimeFormatter.ofPattern("ha") }
    val dateTimeFormat = remember { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT) }
    val shortTimeFormat = remember { DateTimeFormatter.ofPattern("EEE, MMM d · HH:mm") }
    val upcoming12 = remember(forecast, now.epochSecond / 3600) {
        val first = Instant.ofEpochSecond((now.epochSecond + 3599) / 3600 * 3600)
        val byStart = forecast.hours.associateBy { it.start }
        (0..11).map { offset ->
            val t = first.plusSeconds(offset * 3600L)
            t to byStart[t]
        }
    }

    val mode = detailsSettings.mode
    val isCompact = mode == WeatherDetailsMode.COMPACT
    val isProfessional = mode == WeatherDetailsMode.PROFESSIONAL
    val syntheticFixtureLabel = remember(root) { root.optString("wc_synthetic_fixture", "").ifBlank { null } }

    fun doubleValue(key: String): Double? = values[key]?.toDoubleOrNull()?.takeIf(Double::isFinite)
    fun longValue(key: String): Long? = values[key]?.toLongOrNull()
    fun formatEpoch(epoch: Long?): String =
        epoch?.let { Instant.ofEpochSecond(it).atZone(forecast.zone).format(shortTimeFormat) } ?: "Unavailable"
    fun toTempDisplay(c: Double?): Double? = c?.let { if (fahrenheit) it * 1.8 + 32 else it }
    fun toSpeedDisplay(kmh: Double?): Double? = kmh?.let { if (mph) it / 1.609344 else it }

    val visibleFieldsByGroup = remember(fahrenheit, mph) {
        snapshotMeasurements.filter { field ->
            field.group !in setOf("Forecast", "Hourly forecast", "Daily forecast") &&
                field.key !in setOf("visibility_m", "sunrise_epoch", "sunset_epoch", "weather_detail_schema") &&
                if (field.unit in setOf("km/h", "mph")) {
                    if (mph) field.key !in unitPairs.keys else field.key !in unitPairs.values
                } else if (fahrenheit) field.key !in unitPairs.keys else field.key !in unitPairs.values
        }.groupBy { it.group }
    }

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
    Column(Modifier.fillMaxWidth().widthIn(max = 860.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onClose) { Text("Back to Home") }
            TextButton(onClick = { customizeOpen = !customizeOpen }) {
                Text(if (customizeOpen) "Done customizing" else "Customize layout")
            }
        }

        if (syntheticFixtureLabel != null) {
            Surface(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Text(
                    "Synthetic fixture: $syntheticFixtureLabel (test scenario — not live weather)",
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }

        // Hero Weather Details Header
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Weather details", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "$city · ${now.atZone(forecast.zone).format(dateTimeFormat)} (${forecast.zone.id})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val vis = weatherVisual(reading?.hour?.code, reading?.hour?.daylight)
                    WearIcon(vis.icon, vis.label, size = 34)
                    Column {
                        Text(
                            "${temperature(reading?.hour?.temperature, fahrenheit)} · Feels ${temperature(reading?.hour?.apparent, fahrenheit)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${vis.label} · ${root.sourceName()}" + if (forecast.isStale(now)) " · Stale cache" else "",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WeatherDetailsMode.entries.forEach { option ->
                        FilterChip(
                            selected = detailsSettings.mode == option,
                            onClick = { onDetailsSettings(detailsSettings.copy(mode = option)) },
                            label = { Text(option.label) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Hourly", "Daily").forEach { tab ->
                        FilterChip(selected = horizon == tab, onClick = { horizon = tab }, label = { Text(tab) })
                    }
                }
            }
        }

        if (customizeOpen) {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    WeatherDetailsAppearanceEditor(detailsSettings, onDetailsSettings)
                }
            }
        }

        // Urgent Official Warnings ALWAYS prominently visible near top regardless of section order
        if (alertReading.alerts.isNotEmpty()) {
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Active official weather warning", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    alertReading.alerts.forEach { alert ->
                        Text("${alert.title} · ${alert.severity} · Expires ${alert.expires.atZone(forecast.zone).format(shortTimeFormat)}")
                    }
                }
            }
        }

        // Daily Forecast Overview strip when Daily tab is selected
        if (horizon == "Daily") {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("7-day forecast summary", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                    val daily = remember(forecast, now) { indexedForecastValues(forecast, now, 6) }
                    for (index in 0..6) {
                        val prefix = "d" + index.toString().padStart(2, '0')
                        val high = daily["${prefix}_high_c"]?.toDoubleOrNull()
                        val low = daily["${prefix}_low_c"]?.toDoubleOrNull()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(daily["${prefix}_date"].orEmpty(), style = MaterialTheme.typography.bodyMedium)
                            Text("${temperature(low, fahrenheit)} / ${temperature(high, fahrenheit)}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Render every section in user order, with Source+ ALWAYS pinned last
        val ordered = detailsSettings.orderedSections()
        ordered.forEach { section ->
            val collapsed = section in detailsSettings.collapsed || (isCompact && section !in setOf(WeatherDetailSection.TEMPERATURE, WeatherDetailSection.ADVISORY) && section in detailsSettings.collapsed)
            SectionCard(
                title = section.label,
                subtitle = sectionSubtitle(section, values, advisory, fahrenheit, mph),
                expanded = !collapsed,
                onToggle = { onDetailsSettings(detailsSettings.toggleCollapsed(section)) }
            ) {
                when (section) {
                    WeatherDetailSection.TEMPERATURE -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Actual", style = MaterialTheme.typography.labelSmall)
                                Text(temperature(reading?.hour?.temperature, fahrenheit), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("Feels like", style = MaterialTheme.typography.labelSmall)
                                Text(temperature(reading?.hour?.apparent, fahrenheit), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = VisualAccentSky)
                            }
                        }
                        val low = doubleValue("low_c") ?: forecast.byLocalDay()[now.atZone(forecast.zone).toLocalDate()]?.mapNotNull { it.temperature }?.minOrNull()
                        val high = doubleValue("high_c") ?: forecast.byLocalDay()[now.atZone(forecast.zone).toLocalDate()]?.mapNotNull { it.temperature }?.maxOrNull()
                        val mean = doubleValue("mean_c")
                        Text(
                            "Daily range: ${temperature(low, fahrenheit)} low · ${temperature(high, fahrenheit)} high" +
                                (mean?.let { " · Mean ${temperature(it, fahrenheit)}" }.orEmpty()),
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (!isCompact) {
                            DualHourlyLineChart(
                                labels = upcoming12.map { it.first.atZone(forecast.zone).format(timeFormat).lowercase() },
                                primary = upcoming12.map { toTempDisplay(it.second?.temperature) },
                                primaryLabel = "Actual",
                                primaryColor = VisualAccentGold,
                                secondary = upcoming12.map { toTempDisplay(it.second?.apparent) },
                                secondaryLabel = "Feels like",
                                secondaryColor = VisualAccentSky,
                                unit = tempUnit,
                                chartDescription = "Hourly actual and feels-like temperature"
                            )
                        }
                        val dew = doubleValue("dewpoint_c")
                        val chill = doubleValue("wind_chill_c")
                        val heat = doubleValue("heat_index_c")
                        val frost = doubleValue("frost_point_c")
                        val trend = doubleValue("temp_change_3h_c")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Dew point: ${temperature(dew, fahrenheit)}", style = MaterialTheme.typography.bodySmall)
                            chill?.let { Text("Wind chill: ${temperature(it, fahrenheit)}", style = MaterialTheme.typography.bodySmall) }
                            heat?.let { Text("Heat index: ${temperature(it, fahrenheit)}", style = MaterialTheme.typography.bodySmall) }
                            frost?.let { Text("Frost point: ${temperature(it, fahrenheit)}", style = MaterialTheme.typography.bodySmall) }
                            trend?.let {
                                val delta = if (fahrenheit) it * 1.8 else it
                                Text("3h trend: ${if (delta >= 0) "+" else ""}${"%.1f".format(java.util.Locale.ROOT, delta)} $tempUnit", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (isProfessional) MetricList(visibleFieldsByGroup["Temperature & comfort"].orEmpty(), values, ::formatEpoch)
                    }

                    WeatherDetailSection.WIND -> {
                        val windVal = toSpeedDisplay(reading?.hour?.wind ?: doubleValue("wind_kmh"))
                        val gustVal = toSpeedDisplay(reading?.hour?.gusts ?: doubleValue("gust_kmh"))
                        val dirDeg = doubleValue("wind_dir_deg") ?: reading?.hour?.windDirection
                        WindCompassVisual(
                            speedDisplay = windVal,
                            gustDisplay = gustVal,
                            unit = speedUnit,
                            directionFromDeg = dirDeg,
                            cardinal = values["wind_dir_cardinal"],
                            beaufortLabel = values["beaufort_label"],
                            travelHeadingDeg = heading
                        )
                        if (!isCompact) {
                            DualHourlyLineChart(
                                labels = upcoming12.map { it.first.atZone(forecast.zone).format(timeFormat).lowercase() },
                                primary = upcoming12.map { toSpeedDisplay(it.second?.wind) },
                                primaryLabel = "Sustained",
                                primaryColor = VisualAccentSky,
                                secondary = upcoming12.map { toSpeedDisplay(it.second?.gusts) },
                                secondaryLabel = "Gusts",
                                secondaryColor = VisualAccentAmber,
                                unit = speedUnit,
                                chartDescription = "Hourly wind speed and gusts"
                            )
                        }
                        OutlinedTextField(
                            value = headingText,
                            onValueChange = { headingText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Travel heading (0–359° true north)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onHeading(headingText.toIntOrNull()) },
                                enabled = headingText.toIntOrNull()?.let { it in 0..359 } == true
                            ) { Text("Set heading") }
                            TextButton(onClick = { headingText = ""; onHeading(null) }) { Text("Clear") }
                        }
                        if (heading != null) {
                            val hw = values[if (mph) "headwind_mph" else "headwind_kmh"]?.toDoubleOrNull()
                            val tw = values[if (mph) "tailwind_mph" else "tailwind_kmh"]?.toDoubleOrNull()
                            val cw = values[if (mph) "crosswind_mph" else "crosswind_kmh"]?.toDoubleOrNull()
                            val side = values["crosswind_side"].orEmpty()
                            Text(
                                "Heading $heading° · Headwind ${hw?.roundToInt() ?: "—"} · Tailwind ${tw?.roundToInt() ?: "—"} · Crosswind ${cw?.roundToInt() ?: "—"} $speedUnit ($side)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (isProfessional) MetricList(visibleFieldsByGroup["Wind intelligence"].orEmpty(), values, ::formatEpoch)
                    }

                    WeatherDetailSection.RAIN_SNOW -> {
                        val rainPct = doubleValue("rain_chance")
                        val dayPrecip = values[if (fahrenheit) "day_precip_in" else "day_precip_mm"]?.toDoubleOrNull()
                        val precipUnit = if (fahrenheit) "in" else "mm"
                        val daySnow = values[if (fahrenheit) "day_snowfall_in" else "day_snowfall_cm"]?.toDoubleOrNull()
                        val snowUnit = if (fahrenheit) "in" else "cm"
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Rain chance", style = MaterialTheme.typography.labelSmall)
                                Text(rainPct?.let { "${it.roundToInt()}%" } ?: "Unavailable", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = VisualAccentSky)
                            }
                            Column {
                                Text("Daily total", style = MaterialTheme.typography.labelSmall)
                                Text(dayPrecip?.let { "${"%.1f".format(java.util.Locale.ROOT, it)} $precipUnit" } ?: "—", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("Snowfall", style = MaterialTheme.typography.labelSmall)
                                Text(daySnow?.let { "${"%.1f".format(java.util.Locale.ROOT, it)} $snowUnit" } ?: "—", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (!isCompact) {
                            PrecipProbabilityBars(
                                hours = upcoming12.map { it.first.atZone(forecast.zone).format(timeFormat).lowercase() to it.second?.rain },
                                amountsMm = upcoming12.map { it.second?.precipitationMm }
                            )
                        }
                        val nextStart = longValue("next_precip_start_epoch")
                        val nextEnd = longValue("next_precip_end_epoch")
                        if (nextStart != null) {
                            Text("Next forecast precipitation: ${formatEpoch(nextStart)}" + (nextEnd?.let { " – ${formatEpoch(it)}" }.orEmpty()), style = MaterialTheme.typography.bodySmall)
                        }
                        val freezingLevel = values[if (fahrenheit) "freezing_level_ft" else "freezing_level_m"]?.toDoubleOrNull()
                        val snowLevel = values[if (fahrenheit) "snow_level_ft" else "snow_level_m"]?.toDoubleOrNull()
                        val altUnit = if (fahrenheit) "ft" else "m"
                        if (freezingLevel != null || snowLevel != null) {
                            Text(
                                "Altitude levels: Freezing ${freezingLevel?.roundToInt()?.let { "$it $altUnit" } ?: "—"} · Snow level ${snowLevel?.roundToInt()?.let { "$it $altUnit" } ?: "—"} ASL",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (isProfessional) MetricList(visibleFieldsByGroup["Rain & snow"].orEmpty(), values, ::formatEpoch)
                    }

                    WeatherDetailSection.ATMOSPHERE -> {
                        val humidity = doubleValue("humidity")
                        val clouds = doubleValue("cloud_cover_pct")
                        val visKm = doubleValue(if (fahrenheit) "visibility_mi" else "visibility_km")
                        val visUnit = if (fahrenheit) "mi" else "km"
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            CircularPercentRing(humidity, "Humidity", VisualAccentSky)
                            CircularPercentRing(clouds, "Cloud cover", VisualAccentTeal)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(visKm?.let { "${"%.1f".format(java.util.Locale.ROOT, it)} $visUnit" } ?: "—", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("Visibility", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        val msl = doubleValue(if (fahrenheit) "pressure_msl_inhg" else "pressure_msl_hpa")
                        val pUnit = if (fahrenheit) "inHg" else "hPa"
                        val pTrend = values["pressure_trend"]
                        val pChange = doubleValue("pressure_change_3h_hpa")
                        Text(
                            "Sea-level pressure: ${msl?.let { "${"%.1f".format(java.util.Locale.ROOT, it)} $pUnit" } ?: "Unavailable"}" +
                                (pTrend?.let { " · $it" }.orEmpty()) +
                                (pChange?.let { " (${if (it >= 0) "+" else ""}${"%.1f".format(java.util.Locale.ROOT, it)} hPa / 3h)" }.orEmpty()),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (!isCompact) {
                            CloudLayerDiagram(doubleValue("cloud_low_pct"), doubleValue("cloud_mid_pct"), doubleValue("cloud_high_pct"))
                        }
                        val cape = doubleValue("cape_j_kg")
                        val lightning = doubleValue("lightning_potential")
                        if (cape != null || lightning != null) {
                            Text(
                                "Model indicators (not official warnings): CAPE ${cape?.roundToInt()?.let { "$it J/kg" } ?: "—"} · Lightning potential ${lightning?.roundToInt()?.let { "$it J/kg" } ?: "—"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("Atmospheric pressure is shown for weather context only, not medical or headache prediction.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (isProfessional) MetricList(visibleFieldsByGroup["Atmosphere"].orEmpty(), values, ::formatEpoch)
                    }

                    WeatherDetailSection.AIR_QUALITY -> {
                        // Separate US AQI & European AQI scales — NEVER conflated
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                advisory.usAqi.value?.toString() ?: "—",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = advisory.usAqiCategory?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.onSurface
                            )
                            Column(Modifier.weight(1f)) {
                                Text("US AQI · ${advisory.usAqiCategory?.label ?: advisory.usAqi.availability.label}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("${advisory.usAqi.source} · ${advisory.usAqi.freshnessLabel}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        UsAqiScaleVisual(advisory.usAqi.value, advisory.usAqiCategory)
                        Text(advisory.dominantPollutantNote, style = MaterialTheme.typography.bodySmall)

                        if (advisory.euAqi.isUsable) {
                            HorizontalDivider()
                            Text(
                                "European AQI (separate EEA / CAMS scale): ${advisory.euAqi.value?.roundToInt()} · ${advisory.euAqiCategory?.label.orEmpty()}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            EuAqiScaleVisual(advisory.euAqi.value, advisory.euAqiCategory)
                        }

                        if (!advancedAir) {
                            FilterChip(false, { onAdvancedAir(true) }, { Text("Enable detailed pollutants, subindices & pollen") })
                        } else {
                            HorizontalDivider()
                            Text("Raw modeled pollutant concentrations (distinct units; not cross-ranked)", style = MaterialTheme.typography.labelMedium)
                            advisory.pollutants.filter { isProfessional || !it.contextOnly || it.value != null }.forEach { p ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(p.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    Text(
                                        p.value?.let { "${"%.1f".format(java.util.Locale.ROOT, it)} ${p.unit}".trim() } ?: "Unavailable",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (p.key == "carbon_monoxide" && p.value != null) {
                                    Text(p.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (isProfessional) MetricList(visibleFieldsByGroup["Air quality"].orEmpty(), values, ::formatEpoch)
                    }

                    WeatherDetailSection.POLLEN -> {
                        Text(advisory.pollenStatus, style = MaterialTheme.typography.bodySmall)
                        if (!advancedAir) {
                            FilterChip(false, { onAdvancedAir(true) }, { Text("Enable optional CAMS air & pollen") })
                        }
                        if (advisory.pollenReadings.isNotEmpty()) {
                            val maxCount = (advisory.pollenReadings.values.maxOrNull() ?: 100.0).coerceAtLeast(50.0)
                            advisory.pollenReadings.forEach { (species, count) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(species, style = MaterialTheme.typography.bodyMedium)
                                    Text("${count.roundToInt()} grains/m³", style = MaterialTheme.typography.bodySmall)
                                }
                                Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth((count / maxCount).toFloat().coerceIn(0f, 1f))
                                            .fillMaxHeight()
                                            .background(VisualAccentTeal)
                                    )
                                }
                            }
                        }
                        Text("Pollen counts depend on European CAMS seasonal coverage. Unavailable never means zero.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    WeatherDetailSection.ADVISORY -> {
                        val accentColor = when (advisory.severity) {
                            AdvisorySeverity.AVOID_OR_OFFICIAL_ALERT -> VisualAccentMaroon
                            AdvisorySeverity.CONSIDER_INDOORS -> VisualAccentCoral
                            AdvisorySeverity.REDUCE_EXPOSURE -> VisualAccentAmber
                            AdvisorySeverity.CAUTION -> VisualAccentGold
                            AdvisorySeverity.FAVORABLE -> VisualAccentGreen
                            AdvisorySeverity.INSUFFICIENT_DATA -> VisualUnknownGray
                        }
                        Surface(
                            Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = when (advisory.severity) {
                                AdvisorySeverity.AVOID_OR_OFFICIAL_ALERT -> MaterialTheme.colorScheme.errorContainer
                                AdvisorySeverity.CONSIDER_INDOORS, AdvisorySeverity.REDUCE_EXPOSURE -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            }
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Box(Modifier.fillMaxWidth().height(4.dp).background(accentColor))
                                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = accentColor.copy(alpha = 0.25f)) {
                                            Text(
                                                advisory.severity.label,
                                                Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (advisory.dominantPollutant != DominantPollutant.UNKNOWN) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)) {
                                                Text(
                                                    "Dominant: ${advisory.dominantPollutant.label}",
                                                    Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                    Text(advisory.headline, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(advisory.summary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        Text("Audience considerations (stored locally only)", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            EnvironmentalAudience.entries.forEach { aud ->
                                val selected = aud in audiences
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = if (aud == EnvironmentalAudience.GENERAL_ADULT) {
                                            setOf(EnvironmentalAudience.GENERAL_ADULT)
                                        } else {
                                            val updated = if (selected) audiences - aud else (audiences - EnvironmentalAudience.GENERAL_ADULT) + aud
                                            updated.ifEmpty { setOf(EnvironmentalAudience.GENERAL_ADULT) }
                                        }
                                        onAudiences(next)
                                    },
                                    label = { Text(aud.label) }
                                )
                            }
                        }
                        advisory.actions.forEach { action -> Text("• $action", style = MaterialTheme.typography.bodySmall) }
                        ProtectiveGearSection(advisory.recommendedGear, compact = isCompact)
                        var showLimits by rememberSaveable { mutableStateOf(false) }
                        TextButton(onClick = { showLimits = !showLimits }) {
                            Text(if (showLimits) "Hide limitations & official sources" else "Limitations & authoritative sources")
                        }
                        if (showLimits) {
                            advisory.limitations.forEach { lim -> Text("• $lim", style = MaterialTheme.typography.bodySmall) }
                            Text("Ruleset ${advisory.rulesVersion} · Triggered: ${advisory.triggeredRuleIds.joinToString().ifBlank { "None" }}", style = MaterialTheme.typography.labelSmall)
                            advisory.sourceLinks.forEach { (title, url) ->
                                TextButton(onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                }) { Text("Source: $title") }
                            }
                        }
                        Text(advisory.disclaimer, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    WeatherDetailSection.SUN_UV -> {
                        val rise = longValue("astro_sunrise_epoch") ?: longValue("sunrise_epoch")
                        val set = longValue("astro_sunset_epoch") ?: longValue("sunset_epoch")
                        SolarArcVisual(
                            sunriseEpoch = rise,
                            sunsetEpoch = set,
                            solarNoonEpoch = longValue("solar_noon_epoch"),
                            civilDawnEpoch = longValue("civil_dawn_epoch"),
                            civilDuskEpoch = longValue("civil_dusk_epoch"),
                            sunElevationDeg = doubleValue("sun_elevation_deg"),
                            nowEpoch = now.epochSecond,
                            zone = forecast.zone
                        )
                        val daylightSec = longValue("daylight_seconds")
                        daylightSec?.let { s ->
                            Text("Daylight length: ${s / 3600}h ${(s % 3600) / 60}m · Elevation ${doubleValue("sun_elevation_deg")?.let { "${"%.1f".format(java.util.Locale.ROOT, it)}°" } ?: "—"} · Azimuth ${doubleValue("sun_azimuth_deg")?.let { "${"%.0f".format(java.util.Locale.ROOT, it)}°" } ?: "—"}", style = MaterialTheme.typography.bodySmall)
                        }
                        val goldenStart = longValue("golden_pm_start_epoch")
                        val goldenEnd = longValue("golden_pm_end_epoch")
                        if (goldenStart != null && goldenEnd != null) {
                            Text("Evening golden hour: ${formatEpoch(goldenStart)} – ${formatEpoch(goldenEnd)}", style = MaterialTheme.typography.bodySmall)
                        }
                        HorizontalDivider()
                        val uvNow = doubleValue("uv") ?: reading?.hour?.uv
                        val uvMax = doubleValue("uv_max")
                        val uvClear = doubleValue("uv_clear")
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("UV Index · ${uvNow?.let { "%.1f".format(java.util.Locale.ROOT, it) } ?: "Unavailable"}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Daily peak ${uvMax?.let { "%.1f".format(java.util.Locale.ROOT, it) } ?: "—"}", style = MaterialTheme.typography.bodySmall)
                        }
                        UvScaleBarVisual(uvNow, UvCategory.from(uvNow))
                        if (uvClear != null) Text("Clear-sky UV model: ${"%.1f".format(java.util.Locale.ROOT, uvClear)}", style = MaterialTheme.typography.bodySmall)
                        if (!isCompact) {
                            DualHourlyLineChart(
                                labels = upcoming12.map { it.first.atZone(forecast.zone).format(timeFormat).lowercase() },
                                primary = upcoming12.map { it.second?.uv },
                                primaryLabel = "Hourly UV",
                                primaryColor = VisualAccentAmber,
                                unit = "UV",
                                chartDescription = "Hourly UV index forecast"
                            )
                        }
                        if (isProfessional) MetricList(visibleFieldsByGroup["Sun & daylight"].orEmpty(), values, ::formatEpoch)
                    }

                    WeatherDetailSection.MOON -> {
                        val illum = doubleValue("moon_illumination_pct")
                        val phaseCode = values["moon_phase_code"]?.toIntOrNull()
                        val phaseName = values["moon_phase"]
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            MoonPhaseDiscVisual(illum, phaseCode, phaseName)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(phaseName ?: "Unavailable", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(illum?.let { "${it.roundToInt()}% illuminated" } ?: "Illumination unavailable", style = MaterialTheme.typography.bodySmall)
                                doubleValue("moon_age_days")?.let { Text("Lunar age: ${"%.1f".format(java.util.Locale.ROOT, it)} days", style = MaterialTheme.typography.bodySmall) }
                                Text("Moonrise: ${values["moonrise_local"] ?: "No event today"}", style = MaterialTheme.typography.bodySmall)
                                Text("Moonset: ${values["moonset_local"] ?: "No event today"}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (!isCompact) {
                            LunarEightPhaseStrip(phaseCode)
                            val nextFull = formatEpoch(longValue("next_full_moon_epoch"))
                            val nextNew = formatEpoch(longValue("next_new_moon_epoch"))
                            Text("Next full moon: $nextFull · Next new moon: $nextNew", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Local offline Astronomy Engine 2.1.19 calculation assuming an unobstructed horizon.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (isProfessional) MetricList(visibleFieldsByGroup["Moon intelligence"].orEmpty(), values, ::formatEpoch)
                    }

                    WeatherDetailSection.ACTIVITY_WINDOW -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(ActivityProfile.WALKING, ActivityProfile.RUNNING, ActivityProfile.CYCLING, ActivityProfile.HIKING, ActivityProfile.OUTDOOR_WORK).forEach { act ->
                                FilterChip(advisorActivity == act, { advisorActivity = act }, { Text(act.label) })
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(60, 120, 180).forEach { mins ->
                                FilterChip(advisorMinutes == mins, { advisorMinutes = mins }, { Text("${mins / 60}h") })
                            }
                        }
                        Text(activityPlan.statusSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        activityPlan.bestWindow?.let { best ->
                            val fmt = DateTimeFormatter.ofPattern("EEE HH:mm")
                            Surface(
                                Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "${best.label}: ${best.start.atZone(forecast.zone).format(fmt)} – ${best.end.atZone(forecast.zone).format(fmt)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    best.reasons.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                        }
                        if (!isCompact) {
                            ActivityHazardHeatmapVisual(activityPlan.hourlyRows, forecast.zone, activityPlan.bestWindow)
                        }
                        Text(activityPlan.coverageNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    WeatherDetailSection.WARNINGS -> {
                        Text("Status: ${values["alert_status"] ?: alertReading.presentation().label}", style = MaterialTheme.typography.titleSmall)
                        if (alertReading.alerts.isEmpty()) {
                            Text("No active official warnings returned for this location. Absence of alerts does not establish safety; always verify local conditions.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            alertReading.alerts.forEach { alert ->
                                Text("${alert.title} (${alert.severity})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${alert.issuer} · Expires ${alert.expires.atZone(forecast.zone).format(shortTimeFormat)}", style = MaterialTheme.typography.bodySmall)
                                if (alert.area.isNotBlank()) Text(alert.area, style = MaterialTheme.typography.bodySmall)
                                if (alert.instructions.isNotBlank()) Text(alert.instructions, style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(alert.url))) }
                                }) { Text("Open official NWS alert") }
                            }
                        }
                    }

                    WeatherDetailSection.SOURCE_PLUS -> {
                        // Source+ ALWAYS pinned last and collapsed by default
                        Text("Source attribution, model provenance, optional data toggles and comparison.", style = MaterialTheme.typography.bodySmall)
                        FilterChip(advancedEnabled, { onAdvanced(!advancedEnabled) }, { Text("Additional forecast measurements") })
                        Text("Optional forecast details for this city on refresh (pressure, clouds, 80–180 m wind, solar radiation, CAPE/lightning where supported).", style = MaterialTheme.typography.bodySmall)
                        FilterChip(advancedAir, { onAdvancedAir(!advancedAir) }, { Text("Additional air quality, subindices and pollen") })
                        Text("Independent modeled Open-Meteo / CAMS air quality, pollutant subindices, hourly AQI, and regional seasonal pollen.", style = MaterialTheme.typography.bodySmall)
                        if (onCompare != null) {
                            OutlinedButton(onClick = onCompare) { Text("Compare forecast sources") }
                        }
                        MetricList(visibleFieldsByGroup["Source"].orEmpty(), values, ::formatEpoch)
                    }
                }
            }
        }
    }
    }
}

private fun sectionSubtitle(
    section: WeatherDetailSection,
    values: Map<String, String>,
    advisory: EnvironmentalAdvisory,
    fahrenheit: Boolean,
    mph: Boolean
): String = when (section) {
    WeatherDetailSection.TEMPERATURE -> values[if (fahrenheit) "temp_f" else "temp_c"]?.toDoubleOrNull()?.let {
        "${it.roundToInt()} ${if (fahrenheit) "°F" else "°C"}"
    } ?: "Actual & feels like"
    WeatherDetailSection.WIND -> values[if (mph) "wind_mph" else "wind_kmh"]?.toDoubleOrNull()?.let {
        "${it.roundToInt()} ${if (mph) "mph" else "km/h"} ${values["wind_dir_cardinal"].orEmpty()}".trim()
    } ?: "Compass & gusts"
    WeatherDetailSection.RAIN_SNOW -> values["rain_chance"]?.toDoubleOrNull()?.let { "${it.roundToInt()}% rain chance" } ?: "Probability & totals"
    WeatherDetailSection.ATMOSPHERE -> values["humidity"]?.toDoubleOrNull()?.let { "${it.roundToInt()}% humidity" } ?: "Humidity, pressure & clouds"
    WeatherDetailSection.AIR_QUALITY -> advisory.usAqi.value?.let { "US AQI $it · ${advisory.usAqiCategory?.shortLabel.orEmpty()}" } ?: "Modeled air quality"
    WeatherDetailSection.POLLEN -> if (advisory.pollenReadings.isEmpty()) "Regional / seasonal" else "${advisory.pollenReadings.size} species"
    WeatherDetailSection.ADVISORY -> "${advisory.severity.label} · ${advisory.recommendedGear.size} gear items"
    WeatherDetailSection.SUN_UV -> advisory.uvValue?.let { "UV ${"%.1f".format(java.util.Locale.ROOT, it)}" } ?: "Solar arc & UV scale"
    WeatherDetailSection.MOON -> values["moon_phase"] ?: "Phase & events"
    WeatherDetailSection.ACTIVITY_WINDOW -> "Multi-hazard timeline"
    WeatherDetailSection.WARNINGS -> values["alert_status"] ?: "Official alerts"
    WeatherDetailSection.SOURCE_PLUS -> "Always last · ${values["actual_provider"] ?: "Source metadata"}"
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onToggle) {
                    Text(if (expanded) "Collapse −" else "Expand +")
                }
            }
            if (expanded) content()
        }
    }
}

@Composable
private fun MetricList(
    metrics: List<WeatherDetailField>,
    values: Map<String, String>,
    formatEpoch: (Long?) -> String
) {
    if (metrics.isEmpty()) return
    HorizontalDivider()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        metrics.forEach { metric ->
            val display = if (metric.unit == "Unix seconds") formatEpoch(values[metric.key]?.toLongOrNull())
            else metric.formatted(values)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(metric.label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(display, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
