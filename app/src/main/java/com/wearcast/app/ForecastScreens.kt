package com.wearcast.app

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.delay
import org.json.JSONObject
import kotlin.math.roundToInt

enum class DisplayMode(val label: String) { SIMPLE("Simple"), BALANCED("Balanced"), DETAILED("Detailed") }

fun temperature(value: Double?, fahrenheit: Boolean): String = value?.let {
    if (fahrenheit) "${(it * 1.8 + 32).roundToInt()} °F" else "${it.roundToInt()} °C"
} ?: "Unavailable"

internal fun wind(value: Double?, fahrenheit: Boolean): String = value?.let {
    if (fahrenheit) "${(it / 1.609344).roundToInt()} mph" else "${it.roundToInt()} km/h"
} ?: "Unavailable"

@Composable
private fun ForecastCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun OutfitRows(outfit: Outfit, catalog: ClothingCatalog, limit: Int = Int.MAX_VALUE, owned: List<WardrobeItem>? = null) {
    val groups = remember(outfit) { outfit.items.groupBy { it.category } }
    val rows = remember(outfit, limit) { outfit.rows().take(limit) }
    val matches = remember(outfit.items, owned, catalog) {
        owned?.let { wardrobe -> outfit.items.associate { it.id to wardrobeMatch(it, wardrobe, catalog) } }
    }
    val unavailableMatches = remember(owned) {
        owned.orEmpty().filter { it.availability != GarmentAvailability.READY }.groupBy { it.catalogId }
    }
    rows.forEach { (category, text) ->
        val colors = MaterialTheme.colorScheme
        val tint = when (category) {
            ClothingCategory.ACCESSORY, ClothingCategory.EQUIPMENT -> colors.tertiary
            ClothingCategory.LOWER, ClothingCategory.FOOTWEAR, ClothingCategory.SOCKS -> colors.secondary
            else -> colors.primary
        }
        Text(text.substringBefore(" · "), style = MaterialTheme.typography.labelLarge, color = tint)
        groups[category].orEmpty().forEach { item ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (LocalIllustrations.current) Box(Modifier.background(tint.copy(alpha = 0.12f), RoundedCornerShape(10.dp)).padding(7.dp)) {
                    WearIcon(item.icon(), tint = tint)
                }
                val matched = matches?.get(item.id)
                val unavailable = if (matched == null) unavailableMatches[item.id].orEmpty()
                    .filter { it.category == item.category } else emptyList()
                val label = when {
                    matched != null && item.role == EquipmentRole.ESSENTIAL -> "${matched.garment.name} (essential · catalog link)"
                    matched != null && matched.exact -> "${matched.garment.name} (owned · catalog match)"
                    matched != null && matched.garment.catalogId == null ->
                        "${outfit.label(item)} · possible owned option: ${matched.garment.name} (your subtype and insulation)"
                    matched != null -> "${outfit.label(item)} · owned alternative: ${matched.garment.name} (same catalog layer properties)"
                    owned != null && item.role == EquipmentRole.ESSENTIAL -> "${outfit.label(item)} (essential · matching owned item needed)"
                    item.role == EquipmentRole.ESSENTIAL -> "${outfit.label(item)} (essential)"
                    owned != null && item.properties["uv"] != null -> "${outfit.label(item)} · check the UV rating on your label"
                    else -> outfit.label(item)
                }
                Column {
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                    if (item.role != EquipmentRole.ESSENTIAL && limit == Int.MAX_VALUE) Text(item.priorityLabel(), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    if (unavailable.isNotEmpty()) {
                        val reason = if (unavailable.all { it.availability == GarmentAvailability.LAUNDRY })
                            "Your catalog match is in laundry." else "Your catalog match is currently unavailable."
                        Text(reason, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherMetric(icon: Int, label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WearIcon(icon)
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium)
                Text(value, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun WeatherDetail(icon: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        WearIcon(icon, size = 18)
        Text(text)
    }
}

@Composable
private fun HourlyTimeline(hours: List<ForecastHour>, forecast: HourlyForecast, fahrenheit: Boolean) {
    val format = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    ForecastCard("${hours.size} hourly intervals") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(hours, key = { it.start.epochSecond }) { hour ->
                val visual = weatherVisual(hour.code, hour.daylight)
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(hour.start.atZone(forecast.zone).format(format), style = MaterialTheme.typography.labelMedium)
                        WearIcon(visual.icon, visual.label)
                        Text(temperature(hour.temperature ?: hour.apparent, fahrenheit))
                        hour.rain?.let { Text("${it.roundToInt()}% rain", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TodayForecast(
    wide: Boolean, dashboard: Dashboard, update: (Dashboard) -> Unit,
    root: JSONObject,
    forecast: HourlyForecast,
    catalog: ClothingCatalog,
    sensitivity: Int,
    fahrenheit: Boolean,
    aqi: Int,
    detail: DisplayMode,
    owned: List<WardrobeItem>? = null,
    activity: ActivityProfile,
    onActivity: (ActivityProfile) -> Unit,
    style: Set<String> = emptySet(),
    profileId: String,
    profileVibes: MutableMap<String, DatedVibe>,
    lifestyleProfile: LifestyleProfile = LifestyleProfile(id = profileId),
    lifestyleOverrides: MutableMap<String, TodayLifestyleOverride> = mutableMapOf(),
    locationId: String = "active",
    alerts: List<OfficialAlert> = emptyList(),
    audiences: Set<EnvironmentalAudience> = setOf(EnvironmentalAudience.GENERAL_ADULT),
    advancedAir: Boolean = false,
    onWeatherDetails: () -> Unit = {},
    onShare: (String) -> Unit
) {
    val days = remember(forecast) { forecast.byLocalDay() }
    val now by produceState(Instant.now()) {
        while (true) {
            value = Instant.now()
            delay(60_000 - value.toEpochMilli() % 60_000)
        }
    }
    val today = now.atZone(forecast.zone).toLocalDate()
    val todayHours = days[today].orEmpty()
    val engine = remember(catalog) { RecommendationEngine(catalog) }
    val selection = profileVibes[profileId]?.forDate(today) ?: VibeSelection()
    val resolvedLifestyle = remember(lifestyleProfile, lifestyleOverrides[profileId], profileId, locationId, forecast.zone, now) {
        resolveActiveLifestyle(lifestyleProfile, lifestyleOverrides[profileId], profileId, locationId, forecast.zone, now)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TodaysVibe(catalog.styleReference, today, selection) { next ->
            if (next.active) profileVibes[profileId] = DatedVibe(today, next) else profileVibes.remove(profileId)
        }
        TodaysLifestyleButton(
            durable = lifestyleProfile,
            override = lifestyleOverrides[profileId],
            profileId = profileId,
            locationId = locationId,
            zoneId = forecast.zone,
            now = now,
            fahrenheit = fahrenheit
        ) { next ->
            if (next != null) lifestyleOverrides[profileId] = next else lifestyleOverrides.remove(profileId)
        }
    }
    val request = ActivityRequest(activity, sensitivity = sensitivity, style = (selection.applyTo(style) + OccasionPicker()).withWardrobe(owned, catalog.styleReference))
    val nowWeather = remember(root, forecast, now) { root.weatherForNow(forecast, now) }
    val nowOutfit = remember(engine, request, nowWeather) {
        nowWeather?.takeUnless { it.stale }?.let { engine.recommend(request, listOf(it.hour)) }
    }
    val lifestylePlan = remember(nowOutfit, request, nowWeather, resolvedLifestyle) {
        if (nowOutfit != null && nowWeather != null) {
            resolveLifestyleGuidance(nowOutfit, request, listOf(nowWeather.hour), resolvedLifestyle)
        } else null
    }
    val environmentalAdvisory = remember(root, forecast, aqi, now, alerts, audiences, advancedAir, owned, resolvedLifestyle) {
        evaluateEnvironmentalAdvisory(
            root = root,
            forecast = forecast,
            rawUsAqi = aqi,
            now = now,
            alerts = alerts,
            audiences = audiences,
            advancedAirEnabled = advancedAir,
            ownedWardrobe = owned,
            unavoidableOutdoors = resolvedLifestyle.effective.preset in setOf(LifestylePreset.MOSTLY_OUTDOORS, LifestylePreset.OUTDOOR_WORKER)
        )
    }
    val outdoorPlan = remember(root, forecast, request, now, alerts, aqi, audiences) {
        OutdoorActivityAdvisor.evaluate(root, forecast, request, now, alerts, aqi, audiences, horizonHours = 16)
    }
    val preparation = remember(forecast, nowWeather?.hour, now, root, aqi, request) {
        prepareForLater(forecast, nowWeather?.hour, now, request, freshUsAqi(aqi, root.optLong("wc_aqi_updated", 0), now))
    }

    val current = nowWeather?.hour
    val visual = weatherVisual(current?.code, current?.daylight)
    val hero: @Composable () -> Unit = {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val foreground = MaterialTheme.colorScheme.onPrimaryContainer
            Text("What to Wear Now", style = MaterialTheme.typography.titleLarge, color = foreground)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WearIcon(visual.icon, size = 36, tint = foreground)
                Text("${temperature(current?.temperature, fahrenheit)} · ${visual.label}\nFeels like ${temperature(current?.apparent, fahrenheit)}",
                    style = MaterialTheme.typography.titleMedium, color = foreground)
            }
            OutlinedButton(onClick = onWeatherDetails) { Text("Weather details") }
            var expanded by rememberSaveable { mutableStateOf(false) }
        if (nowWeather?.stale == true) {
            Text("Stale cached weather. Refresh for current clothing advice.")
        } else if (nowWeather == null || nowOutfit == null) {
            Text("Current conditions unavailable. Refresh or check the daily forecast below.")
        } else {
            val timestamp = nowWeather.hour.start.atZone(forecast.zone)
                .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT))
            Text("${nowWeather.basis.label} · $timestamp · ${forecast.zone}", style = MaterialTheme.typography.bodySmall)
            if (!expanded) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    nowOutfit.items.forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (LocalIllustrations.current) WearIcon(item.icon(), size = 22, tint = foreground)
                            Text(if (item.role == EquipmentRole.ESSENTIAL) "${nowOutfit.label(item)} (essential)" else nowOutfit.label(item), Modifier.padding(start = 6.dp))
                        }
                    }
                }
            } else OutfitRows(nowOutfit, catalog, owned = owned)
            TextButton({ expanded = !expanded }) { Text(if (expanded) "Show summary" else "Full outfit · ${activity.label}") }
            nowOutfit.advice.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            if (expanded) {
                if (detail != DisplayMode.SIMPLE) {
                    Text("Why this recommendation?", style = MaterialTheme.typography.labelLarge)
                    val thermal = nowWeather.hour.apparent ?: nowWeather.hour.temperature
                    Text("Conditions at the displayed time guide your layers. Clothing input: ${temperature(thermal, fahrenheit)}.",
                        style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { onShare(nowOutfit.summary()) }) { WearIcon(R.drawable.wc_share); Spacer(Modifier.width(8.dp)); Text("Share advice") }
                }
            }
            if (expanded || nowOutfit == null) ActivityProfileSelector(activity, onActivity)
        }
    }
    if (lifestylePlan != null && lifestylePlan.changedFromLegacy) {
        LifestylePlanSummaryCard(lifestylePlan)
    }
    if (preparation.precautions.isNotEmpty()) {
        ForecastCard("Weather Precautions") { preparation.precautions.forEach { Text(it) } }
    }
    // Compact Environmental Advisory & Better Outdoor Window card (Home remains clothing-first)
    val syntheticFixture = remember(root) { root.optString("wc_synthetic_fixture", "").ifBlank { null } }
    val advisoryAccent = when (environmentalAdvisory.severity) {
        AdvisorySeverity.AVOID_OR_OFFICIAL_ALERT -> VisualAccentMaroon
        AdvisorySeverity.CONSIDER_INDOORS -> VisualAccentCoral
        AdvisorySeverity.REDUCE_EXPOSURE -> VisualAccentAmber
        AdvisorySeverity.CAUTION -> VisualAccentGold
        AdvisorySeverity.FAVORABLE -> VisualAccentGreen
        AdvisorySeverity.INSUFFICIENT_DATA -> VisualUnknownGray
    }
    OutlinedCard(onClick = onWeatherDetails, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(4.dp).background(advisoryAccent))
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WearIcon(R.drawable.wc_air, size = 18)
                        Text("Environmental Advisory", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
                    }
                    Text("Details & gear ›", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                if (syntheticFixture != null) {
                    Text(
                        "Synthetic fixture: $syntheticFixture",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(shape = RoundedCornerShape(6.dp), color = advisoryAccent.copy(alpha = 0.22f)) {
                        Text(
                            environmentalAdvisory.severity.label,
                            Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (environmentalAdvisory.dominantPollutant != DominantPollutant.UNKNOWN) {
                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(
                                environmentalAdvisory.dominantPollutant.label,
                                Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                Text(environmentalAdvisory.headline, style = MaterialTheme.typography.titleMedium)
                Text(environmentalAdvisory.summary, style = MaterialTheme.typography.bodySmall)
                if (environmentalAdvisory.recommendedGear.isNotEmpty()) {
                    Text(
                        "Gear: " + environmentalAdvisory.recommendedGear.take(3).joinToString(" · ") { it.gear.displayName },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                outdoorPlan.bestWindow?.let { win ->
                    val fmt = DateTimeFormatter.ofPattern("h a")
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            "${win.label} · ${win.start.atZone(forecast.zone).format(fmt)}–${win.end.atZone(forecast.zone).format(fmt)}",
                            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Text(
                    "Informational public-standard planning guidance (EPA/EEA/NWS/NIOSH) — not medical advice.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    }
    val metrics: @Composable () -> Unit = {
        val rain = todayHours.mapNotNull { it.rain }.maxOrNull()
        val uv = todayHours.mapNotNull { it.uv }.maxOrNull()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WeatherMetric(R.drawable.wc_wind, "Wind", wind(current?.wind, LocalMph.current), Modifier.weight(1f))
            WeatherMetric(R.drawable.wc_umbrella, "Rain today", rain?.roundToInt()?.let { "$it%" } ?: "Unavailable", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WeatherMetric(R.drawable.wc_uv, "Peak UV", uv?.roundToInt()?.toString() ?: "Unavailable", Modifier.weight(1f))
            WeatherMetric(R.drawable.wc_air, "US AQI", aqi.takeIf { it >= 0 }?.toString() ?: "Unavailable", Modifier.weight(1f))
        }
        if (current?.daylight != false && (current?.uv ?: 0.0) >= 3)
            Text("Use sun protection outdoors now.", style = MaterialTheme.typography.bodySmall)
        if (aqi >= 0) {
            val stamp = root.optLong("wc_aqi_updated", 0)
            val freshness = when {
                stamp <= 0 -> "Age unknown"
                System.currentTimeMillis() - stamp > WeatherService.STALE_MILLIS -> "Stale"
                else -> Instant.ofEpochMilli(stamp).atZone(forecast.zone).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
            }
            Text("US AQI · Open-Meteo / CAMS · $freshness", style = MaterialTheme.typography.bodySmall)
        }
    }
    val plan: @Composable () -> Unit = {
        preparation.carry.distinct().forEach { Text(it) }
        if (todayHours.isEmpty()) Text("No coverage for today.") else {
        var showEarlier by rememberSaveable { mutableStateOf(false) }
        val start = if (showEarlier) today.atStartOfDay(forecast.zone).toInstant() else now
        val timeline = remember(forecast, start, engine, request, todayHours) {
            clothingTimeline(todayHours, forecast, start, engine, request)
        }
        val hasEarlier = todayHours.any { it.start.plusSeconds(3600) <= now }
        if (timeline.isNotEmpty() || hasEarlier) ForecastCard("Layer changes") {
            val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
            if (hasEarlier) OutlinedButton(onClick = { showEarlier = !showEarlier }) {
                Text(if (showEarlier) "Hide earlier periods" else "Show earlier periods")
            }
            if (timeline.isEmpty()) Text("No remaining forecast periods today.")
            timeline.forEachIndexed { index, entry ->
                val time = entry.start.atZone(forecast.zone).format(timeFormat)
                val relevance = when {
                    now >= entry.end -> " · Earlier"
                    now >= entry.start -> " · Current period"
                    else -> ""
                }
                Text("${entry.period.label} · $time$relevance", style = MaterialTheme.typography.labelLarge)
                var show by rememberSaveable(entry.start.epochSecond) { mutableStateOf(false) }
                val previous = timeline.getOrNull(index - 1)?.outfit ?: nowOutfit.takeUnless { showEarlier }
                if (previous != null) {
                    val (additions, removals) = layerChanges(previous, entry.outfit)
                    when {
                        additions.isNotEmpty() && removals.isNotEmpty() -> Text("Consider replacing $removals with $additions.")
                        additions.isNotEmpty() -> Text("Consider adding $additions.")
                        removals.isNotEmpty() -> Text("Reassess whether you still need $removals.")
                        else -> Text("No change")
                    }
                }
                TextButton({ show = !show }) { Text(if (show) "Hide outfit" else "Period outfit") }
                if (show) OutfitRows(entry.outfit, catalog, owned = owned)
            }
        }
        val dailyOutfit = remember(engine, request, todayHours) {
            engine.recommend(request, RecommendationMode.FULL_DAY.hours(forecast, nowWeather, now, request))
        }
        var showFullDay by rememberSaveable { mutableStateOf(false) }
        ForecastCard("Full-day preparation") {
            OutlinedButton(onClick = { showFullDay = !showFullDay }) {
                Text(if (showFullDay) "Hide full-day outfit" else "Show full-day outfit")
            }
            if (showFullDay) {
                OutfitRows(dailyOutfit, catalog, owned = owned)
                root.optJSONArray("nws_daily")?.objects()?.filter { it.optString("date") == today.toString() }
                    ?.mapNotNull { it.optString("summary").takeIf(String::isNotBlank) }?.distinct()
                    ?.forEach { Text(it) }
            }
        }
    }
    }
    val hourly: @Composable () -> Unit = {
        val upcoming = remember(forecast, now.epochSecond / 3600) {
            forecast.hours.asSequence().filter { it.start.plusSeconds(3600) > now && it.start < now.plusSeconds(86400) }.take(24).toList()
        }
        if (upcoming.isNotEmpty()) HourlyTimeline(upcoming, forecast, fahrenheit) else Text("No hourly coverage available.")
    }
    val future: @Composable () -> Unit = {
    val available = futureDays(days,today)
    Text("Future days available · ${available.size}")
    available.forEach { (date, hours) ->
        key(date) {
            var expanded by rememberSaveable { mutableStateOf(false) }
            val values = hours.mapNotNull { it.temperature ?: it.apparent }
            val dominant = hours.mapNotNull { it.code }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
            val dayVisual = weatherVisual(dominant)
            val relative = when (date) {
                today.plusDays(1) -> "Tomorrow"
                else -> date.format(DateTimeFormatter.ofPattern("EEEE"))
            }
            Card(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth().semantics {
                stateDescription = if (expanded) "Expanded" else "Collapsed"
            }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WearIcon(dayVisual.icon, size = 26)
                    Column(Modifier.weight(1f)) {
                        Text(relative, style = MaterialTheme.typography.titleMedium)
                        Text(date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)), style = MaterialTheme.typography.bodySmall)
                        Text(dayVisual.label, style = MaterialTheme.typography.bodySmall)
                        Text("${temperature(values.minOrNull(), fahrenheit)} / ${temperature(values.maxOrNull(), fahrenheit)}",
                            style = MaterialTheme.typography.labelLarge)
                    }
                    WearIcon(if (expanded) R.drawable.wc_up else R.drawable.wc_chevron)
                }
            }
            if (expanded) {
                root.optJSONArray("nws_daily")?.objects()?.filter { it.optString("date") == date.toString() }
                    ?.mapNotNull { it.optString("summary").takeIf(String::isNotBlank) }?.distinct()
                    ?.takeIf { it.isNotEmpty() }?.let { summaries ->
                        ForecastCard("NWS daily outlook") { summaries.forEach { Text(it) } }
                    }
                ClothingPeriod.entries.forEach { slot ->
                    val period = hours.filter { ClothingPeriod.at(it.start.atZone(forecast.zone).hour) == slot }
                    val wear = remember(period, request) { engine.recommend(request, period) }
                    ForecastCard(slot.label) {
                        if (period.isEmpty()) Text("Forecast unavailable") else {
                            Text("Feels like ${temperature(period.mapNotNull { it.apparent }.minOrNull(), fahrenheit)}")
                            OutfitRows(wear, catalog, if (detail == DisplayMode.SIMPLE) 2 else 8, owned)
                            if (detail == DisplayMode.DETAILED) wear.advice.forEach { Text(it) }
                        }
                    }
                }
            }
        }
    }
    }
    val snapshotPanel: @Composable () -> Unit = {
        val values by produceState(emptyMap<String, String>(), root, forecast, aqi, now) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { snapshotValues(root, forecast, aqi, now) }
        }
        dashboard.snapshotFields.forEach { key ->
            val displayKey = if (key.endsWith("_kmh")) { if (LocalMph.current) unitPairs[key] ?: key else key } else if (fahrenheit) unitPairs[key] ?: key else key
            val field = snapshotMeasurements.firstOrNull { it.key == displayKey }
            if (field != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(field.label, Modifier.weight(1f))
                Text(field.formatted(values))
            }
        }
        OutlinedButton(onClick = onWeatherDetails) { Text("View all weather details") }
    }
    val panels = sections.zip(listOf(metrics, plan, hourly, future)).toMap() + (WEATHER_SNAPSHOT to snapshotPanel)
    val panel: @Composable (String) -> Unit = { name ->
        key(name) {
            val token = "${dashboard.mode}:$name"
            val defaultOpen = dashboard.mode == "Comprehensive" || name == "Metrics" || name == WEATHER_SNAPSHOT
            val open = defaultOpen != (token in dashboard.folded)
            Disclosure(name, open, {
                val toggled = if (token in dashboard.folded) dashboard.folded - token else dashboard.folded + token
                update(dashboard.copy(folded = toggled))
            }, panels.getValue(name))
        }
    }
    val (left, right) = dashboard.visible.partition { it in sections.take(2) || it == WEATHER_SNAPSHOT }
    if (wide && right.isNotEmpty() && dashboard.mode != "Custom") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = sectionGap) {
                hero()
                left.forEach { panel(it) }
            }
            Column(Modifier.weight(1f), verticalArrangement = sectionGap) {
                right.forEach { panel(it) }
            }
        }
    } else {
        hero()
        dashboard.visible.forEach { panel(it) }
    }
}

@Composable
private fun Disclosure(title: String, open: Boolean, toggle: () -> Unit, content: @Composable () -> Unit) {
    OutlinedButton(toggle, Modifier.fillMaxWidth()) {
        Text(title, Modifier.weight(1f))
        WearIcon(if (open) R.drawable.wc_up else R.drawable.wc_chevron, if (open) "Collapse" else "Expand")
    }
    if (open) content()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActivityForecast(
    context: Context,
    forecast: HourlyForecast,
    catalog: ClothingCatalog,
    sensitivity: Int,
    initial: ActivityProfile,
    fahrenheit: Boolean,
    alerts: List<OfficialAlert> = emptyList(),
    aqi: Int? = null,
    owned: List<WardrobeItem>? = null,
    comfortHistory: ComfortHistory? = null,
    plannerPreferences: PlannerPreferences? = null,
    style: Set<String> = emptySet(),
    root: JSONObject? = null,
    audiences: Set<EnvironmentalAudience> = setOf(EnvironmentalAudience.GENERAL_ADULT),
    advancedAir: Boolean = false,
    onCompare: (Instant, Duration) -> Unit
) {
    val defaults = remember(initial, plannerPreferences) {
        if (initial == ActivityProfile.EVERYDAY) plannerPreferences?.read() else null
    }
    var profile by rememberSaveable(initial) { mutableStateOf(defaults?.activity ?: initial.takeUnless {
        it == ActivityProfile.EVERYDAY
    } ?: ActivityProfile.WALKING) }
    var variant by rememberSaveable(profile) { mutableStateOf(defaults?.takeIf { it.activity == profile }?.variant ?: profile.variants.first()) }
    var exertion by rememberSaveable(profile) { mutableStateOf(defaults?.takeIf { it.activity == profile }?.exertion ?: Exertion.MODERATE) }
    var minutes by rememberSaveable { mutableIntStateOf(defaults?.minutes ?: 60) }
    var savedDefaults by remember(plannerPreferences) { mutableStateOf(plannerPreferences?.read()) }
    var start by rememberSaveable(forecast.zone) { mutableStateOf(LocalDateTime.now(forecast.zone).withSecond(0).withNano(0)) }
    var laterOffset by rememberSaveable(forecast.zone) { mutableStateOf(false) }
    var storedMotorcycle by remember(variant, context) { mutableStateOf(readMotorcycleSetup(context, variant)) }
    val motorcycle = storedMotorcycle.takeIf { profile == ActivityProfile.MOTORCYCLING }
    val request = ActivityRequest(profile, variant, exertion, Duration.ofMinutes(minutes.toLong()), sensitivity, motorcycle, (style + OccasionPicker()).withWardrobe(owned, catalog.styleReference))
    val offsets = forecast.zone.rules.getValidOffsets(start)
    val instant = offsets.getOrNull(if (laterOffset) 1 else 0)?.let(start::toInstant)
    val now = Instant.now()
    val hours = remember(forecast, instant, request.duration) { instant?.let { forecast.window(it, request.duration) }.orEmpty() }
    val engine = remember(catalog) { RecommendationEngine(catalog) }
    val outfit = remember(engine, request, hours) { engine.recommend(request, hours) }
    val suggestions = remember(forecast, request, alerts, aqi) { ActivityPlanner.suggest(forecast, request, now, alerts, aqi) }
    val selected = remember(forecast, request, instant, alerts, aqi) { instant?.let { ActivityPlanner.assess(forecast, request, it, now, alerts, aqi) } }
    val format = DateTimeFormatter.ofPattern("EEE, MMM d · HH:mm z")
    Text("Plan an activity", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
    ActivityProfileSelector(profile, onSelect = { profile = it })
    Text("Activity type", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        profile.variants.forEach { option -> FilterChip(variant == option, { variant = option }, { Text(option) }, leadingIcon = { WearIcon(profile.icon(option), size = 17) }) }
    }
    Text("Exertion", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Exertion.entries.forEach { option ->
            FilterChip(exertion == option, { exertion = option }, { Text(option.name.lowercase().replaceFirstChar { it.titlecase() }) })
        }
    }
    Text("Duration", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        plannerDurations.forEach { option ->
            FilterChip(minutes == option, { minutes = option }, { Text(if (option < 60) "$option min" else "${option / 60} hr") })
        }
    }
    if (plannerPreferences != null) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val selection = PlannerDefaults(profile, variant, exertion, minutes)
            TextButton(enabled = savedDefaults != selection, onClick = {
                plannerPreferences.save(selection)
                savedDefaults = selection
            }) { Text("Save as profile default") }
            if (savedDefaults != null) TextButton(onClick = {
                plannerPreferences.clear()
                savedDefaults = null
            }) { Text("Clear saved default") }
        }
    }
    Text("Start time · ${forecast.zone.id}", style = MaterialTheme.typography.titleSmall)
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
    if (instant != null) OutlinedButton(onClick = { onCompare(instant, request.duration) }) { Text("Compare for this activity") }
    if (motorcycle != null) ForecastCard("Riding exposure") {
        MotorcycleSetupControl(context, variant, motorcycle) { storedMotorcycle = it }
        val airflows = hours.mapNotNull { hour ->
            hour.wind?.takeIf { it.isFinite() && it >= 0 }?.let {
                estimatedRidingAirflow(motorcycle.speedKmh.toDouble(), it, motorcycle.heading, hour.windDirection)
            }
        }
        val ambient = hours.mapNotNull { it.temperature }.minOrNull()
        Text("Lowest air temperature · ${temperature(ambient, fahrenheit)}")
        if (airflows.isEmpty()) Text("Airflow estimate unavailable. Wind data are missing.")
        else {
            Text("Estimated open-air airflow · ${wind(airflows.minOf { it.low }, LocalMph.current)}–${wind(airflows.maxOf { it.high }, LocalMph.current)}")
            airflows.mapNotNull { it.crosswind }.maxOrNull()?.let { Text("Highest estimated crosswind · ${wind(it, LocalMph.current)}") }
            if (motorcycle.heading == null) {
                Text("Range covers possible wind directions. Add a heading if known.")
            }
            Text("Setup · ${motorcycle.windshield.label} windshield · ${motorcycle.fairing.label} fairing")
            Text("The estimate describes open air. Local shielding depends on the motorcycle, equipment and riding position.")
        }
    }
    ForecastCard("Outfit and equipment") {
        when {
            offsets.isEmpty() -> Text("This local time is skipped by a clock change. Choose another time.")
            hours.isEmpty() -> Text("Hourly forecast coverage is unavailable for the full duration. General equipment guidance follows.")
            else -> Text("Feels like ${temperature(hours.mapNotNull { it.apparent }.minOrNull(), fahrenheit)}")
        }
        if (motorcycle == null) OutfitRows(outfit, catalog, owned = owned)
        else {
            Text("Essential protective equipment", style = MaterialTheme.typography.titleMedium)
            OutfitRows(outfit.copy(items = outfit.items.filter { it.role == EquipmentRole.ESSENTIAL }), catalog, owned = owned)
            Text("Weather and trip preparation", style = MaterialTheme.typography.titleMedium)
            OutfitRows(outfit.copy(items = outfit.items.filter { it.role != EquipmentRole.ESSENTIAL }), catalog, owned = owned)
        }
        outfit.advice.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (comfortHistory != null) {
            val conditions = if (forecast.isStale(now)) null else comfortContext(request, hours, outfit.items)
            ComfortFeedbackControls(comfortHistory, conditions)
        }
        forecast.daylight[start.toLocalDate()]?.let { (sunrise, sunset) ->
            val clock = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
            WeatherDetail(R.drawable.wc_sunrise, "Sunrise ${sunrise.atZone(forecast.zone).format(clock)}")
            WeatherDetail(R.drawable.wc_sunset, "Sunset ${sunset.atZone(forecast.zone).format(clock)}")
        }
        selected?.concerns?.forEach { Text(it) }
        if (selected?.incomplete == true) Text("Some forecast fields are unavailable.")
        val first = hours.firstOrNull()
        if (first != null) {
            first.gusts?.let { WeatherDetail(R.drawable.wc_gust, "Gusts · ${wind(it, LocalMph.current)}") }
            first.windDirection?.let { Text("Wind direction · ${it.roundToInt()}°") }
            first.visibility?.let { WeatherDetail(R.drawable.wc_eye, "Visibility · ${"%.1f".format(it / 1000)} km") }
            first.humidity?.let { WeatherDetail(R.drawable.wc_drop, "Humidity · ${it.roundToInt()}%") }
            first.dewPoint?.let { Text("Dew point · ${temperature(it, fahrenheit)}") }
            first.snowDepth?.let { Text("Snow depth at forecast grid · ${(it * 100).roundToInt()} cm") }
            first.freezingLevel?.let { Text("Freezing level · ${it.roundToInt()} m") }
            forecast.elevation?.let { Text("Forecast elevation · ${it.roundToInt()} m") }
        }
    }
    ForecastCard("Suggested weather windows") {
        if (forecast.isStale(now)) Text("Refresh for suggested weather windows. Forecast data are stale or unavailable.")
        else if (suggestions.isEmpty()) Text("No contiguous forecast windows fit this duration.")
        suggestions.forEach { window ->
            val zoned = window.start.atZone(forecast.zone)
            TextButton(onClick = {
                start = zoned.toLocalDateTime()
                laterOffset = forecast.zone.rules.getValidOffsets(start).getOrNull(1) == zoned.offset
            }) { Text("${zoned.format(format)} – ${window.end.atZone(forecast.zone).format(format)}") }
            window.reasons.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            window.concerns.forEach { concern ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WearIcon(R.drawable.wc_info, size = 17, tint = MaterialTheme.colorScheme.error)
                    Text(concern, style = MaterialTheme.typography.bodySmall)
                }
            }
            HorizontalDivider()
            if (window.incomplete) Text("Some forecast fields are unavailable.")
        }
        Text("Forecast comparisons are general guidance. Check official weather warnings and local conditions.")
    }
    if (root != null) {
        val activityAdvisory = remember(root, forecast, aqi, now, alerts, audiences, advancedAir, owned) {
            evaluateEnvironmentalAdvisory(
                root = root,
                forecast = forecast,
                rawUsAqi = aqi ?: -1,
                now = now,
                alerts = alerts,
                audiences = audiences,
                advancedAirEnabled = advancedAir,
                ownedWardrobe = owned,
                unavoidableOutdoors = true
            )
        }
        val outdoorAdvisor = remember(root, forecast, request, now, alerts, aqi, audiences) {
            OutdoorActivityAdvisor.evaluate(root, forecast, request, now, alerts, aqi ?: -1, audiences)
        }
        ForecastCard("Environmental advisor & protective gear") {
            Text(activityAdvisory.headline, style = MaterialTheme.typography.titleSmall)
            Text(outdoorAdvisor.statusSummary, style = MaterialTheme.typography.bodySmall)
            if (outdoorAdvisor.hourlyRows.isNotEmpty()) {
                ActivityHazardHeatmapVisual(outdoorAdvisor.hourlyRows, forecast.zone, outdoorAdvisor.bestWindow)
            }
            ProtectiveGearSection(activityAdvisory.recommendedGear)
            Text(activityAdvisory.disclaimer, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComfortFeedbackControls(history: ComfortHistory, conditions: String?) {
    var enabled by remember(history) { mutableStateOf(history.enabled) }
    var revision by remember(history) { mutableIntStateOf(0) }
    var confirmation by remember(history, conditions) { mutableStateOf<ComfortVote?>(null) }
    var recorded by remember(history, conditions) { mutableStateOf(false) }
    FilterChip(enabled, { enabled = !enabled; history.enabled = enabled }, { Text("Learn from comfort feedback") })
    if (enabled) {
        val suggestion = remember(history, conditions, revision) { conditions?.let(history::suggestion) }
        when (suggestion) {
            ComfortVote.COLD -> Text("You often felt cold in similar conditions. Consider carrying an extra removable layer.")
            ComfortVote.WARM -> Text("You often felt warm in similar conditions. Consider ventilating removable layers when safe.")
            else -> Unit
        }
        Text("Feedback stays on this device for this wardrobe profile. Only report on an outfit you wore in similar conditions.")
        if (conditions == null) Text("A current forecast window is needed to match a comfort report.")
        else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ComfortVote.entries.forEach { vote ->
                    TextButton(onClick = { confirmation = vote }, enabled = !recorded) { Text(vote.label) }
                }
            }
        }
        val count = remember(history, revision) { history.count() }
        Text("$count saved comfort reports")
        if (count > 0) {
            val totals = remember(history, revision) { history.voteCounts() }
            Text(ComfortVote.entries.joinToString(" · ") { "${it.label}: ${totals[it] ?: 0}" },
                style = MaterialTheme.typography.bodySmall)
        }
        TextButton(enabled = count > 0, onClick = { history.reset(); revision++; recorded = false }) {
            Text("Reset comfort history")
        }
    }
    if (confirmation != null && conditions != null) confirmation?.let { vote ->
        AlertDialog(onDismissRequest = { confirmation = null }, title = { Text("Save comfort report?") },
            text = { Text("Report: ${vote.label} for this activity, outfit and forecast conditions.") },
            confirmButton = {
                TextButton(onClick = {
                    history.record(conditions, vote)
                    revision++
                    recorded = true
                    confirmation = null
                }) { Text("Save") }
            }, dismissButton = { TextButton(onClick = { confirmation = null }) { Text("Cancel") } })
    }
}

@Composable
internal fun ActivityProfileSelector(profile: ActivityProfile, onSelect: (ActivityProfile) -> Unit) {
    var choosingActivity by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        FilledTonalButton(onClick = { choosingActivity = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            WearIcon(profile.icon(), size = 22, tint = LocalContentColor.current)
            Spacer(Modifier.width(10.dp))
            Text("Activity · ${profile.label}", Modifier.weight(1f))
            WearIcon(R.drawable.wc_chevron, size = 18, tint = LocalContentColor.current)
        }
        DropdownMenu(expanded = choosingActivity, onDismissRequest = { choosingActivity = false },
            modifier = Modifier.heightIn(max = 400.dp)) {
            ActivityProfile.entries.forEach { option ->
                DropdownMenuItem(text = { Text(option.label) }, leadingIcon = { WearIcon(option.icon(), size = 20) },
                    trailingIcon = if (profile == option) {{ WearIcon(R.drawable.wc_star, "Selected", size = 16) }} else null,
                    onClick = { onSelect(option); choosingActivity = false })
            }
        }
    }
}
