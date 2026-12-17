package com.wearcast.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun WeatherPreferencesDialog(
    store: PlaceStore, repository: WeatherRepository, place: Place?, onDismiss: () -> Unit, onApply: () -> Unit
) {
    val prefs = store.prefs
    var scope by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    val key = if (scope && place != null) "weatherPreference:${place.id}" else "weatherPreference"
    val selected = remember(key, revision) { prefs.getString(key, null) }
    var fallback by remember { mutableStateOf(prefs.getBoolean("weatherFallback", false)) }
    var warnings by remember { mutableStateOf(prefs.getBoolean("weatherAlerts", false)) }
    var advanced by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Weather Intelligence") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Forecast source", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(!scope, { scope = false }, { Text("All locations") })
                if (place != null) FilterChip(scope, { scope = true }, { Text("This location") })
            }
            if (scope) Text(place?.name.orEmpty())
            FilterChip(selected == null, {
                prefs.edit().remove(key).apply()
                revision++
            }, { Text(if (scope) "Use global preference" else "Automatic · Best Match") })
            (if (advanced) WeatherRegistry.choices else listOf(WeatherRegistry.best, WeatherRegistry.nws)).forEach { choice ->
                val supported = !scope || place == null || choice.eligible(place)
                FilterChip(selected == choice.id, {
                    prefs.edit().putString(key, choice.id).apply()
                    revision++
                }, { Text(choice.sourceLabel) }, enabled = supported)
                Text(choice.scope, style = MaterialTheme.typography.bodySmall)
                if (!supported) Text("Outside the supported region for this location.", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { advanced = !advanced }) {
                Text(if (advanced) "Hide individual models" else "Show individual Open-Meteo models")
            }
            HorizontalDivider()
            FilterChip(fallback, {
                fallback = !fallback
                prefs.edit().putBoolean("weatherFallback", fallback).apply()
            }, { Text("Independent fallback") })
            Text("If the selected service fails, WearCast may request an eligible forecast from the other provider.")
            FilterChip(warnings, {
                warnings = !warnings
                prefs.edit().putBoolean("weatherAlerts", warnings).apply()
            }, { Text("Official NWS warnings") })
            Text("Checks available US warning feeds when you use the app. This is not an emergency notification service.")
            HorizontalDivider()
            Text("Provider access", style = MaterialTheme.typography.titleMedium)
            Text("Open-Meteo and NOAA/NWS use keyless public endpoints. Personal API keys are deferred while access, billing and distribution terms are reviewed.")
            WeatherVendor.entries.forEach {
                Text("${it.label} · ${repository.requestCount(it)} requests this UTC day in this process", style = MaterialTheme.typography.bodySmall)
            }
        }
    }, confirmButton = { TextButton(onClick = onApply) { Text("Done") } })
}

@Composable
internal fun WeatherComparisonDialog(
    repository: WeatherRepository, place: Place, live: Boolean, start: Instant, duration: Duration,
    zone: ZoneId, fahrenheit: Boolean, onClose: () -> Unit
) {
    val choices = remember(place) { WeatherRegistry.choices.filter { it.eligible(place) } }
    val primary = remember(place) { repository.primary(place) }
    var firstId by rememberSaveable(place.id) { mutableStateOf(primary.id) }
    var secondId by rememberSaveable(place.id) {
        mutableStateOf((choices.firstOrNull { it != primary && it.vendor != primary.vendor } ?: choices.first { it != primary }).id)
    }
    val first = choices.firstOrNull { it.id == firstId } ?: primary
    val second = choices.firstOrNull { it.id == secondId && it != first } ?: choices.first { it != first }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<WeatherComparison?>(null) }
    var ensemble by remember { mutableStateOf<List<EnsembleRange>>(emptyList()) }
    val scope = rememberCoroutineScope()
    val format = remember { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT) }
    fun compare(cachedOnly: Boolean) {
        loading = true
        message = ""
        result = null
        ensemble = emptyList()
        scope.launch {
            try {
                result = withContext(Dispatchers.IO) {
                    repository.compare(place, live, first, second, start, duration, cachedOnly)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                message = if (cachedOnly) "Both sources need a usable cached forecast for this location."
                else "Comparison unavailable. A source may have limited coverage or be cooling down."
            } finally {
                loading = false
            }
        }
    }
    fun value(v: Double?, unit: String): String {
        if (unit == "°C") return temperature(v, fahrenheit)
        if (v == null) return "Unavailable"
        if (unit == "km/h" && fahrenheit) return "${(v / 1.609344).roundToInt()} mph"
        return "${"%.1f".format(v)} $unit".trim()
    }
    AlertDialog(onDismissRequest = onClose, title = { Text("Compare forecasts") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(place.name, style = MaterialTheme.typography.titleMedium)
            Text("${start.atZone(zone).format(format)} – ${start.plus(duration).atZone(zone).format(format)}")
            ForecastSourcePicker("Forecast A", first, choices, second, !loading) {
                firstId = it.id
                result = null
                message = ""
            }
            ForecastSourcePicker("Forecast B", second, choices, first, !loading) {
                secondId = it.id
                result = null
                message = ""
            }
            Button(enabled = !loading, onClick = { compare(cachedOnly = false) }) { Text("Compare selected sources") }
            OutlinedButton(enabled = !loading, onClick = { compare(cachedOnly = true) }) { Text("Compare cached forecasts") }
            OutlinedButton(enabled = !loading, onClick = {
                loading = true
                message = ""
                result = null
                ensemble = emptyList()
                scope.launch {
                    try {
                        ensemble = withContext(Dispatchers.IO) { repository.ensemble(place) }
                        if (ensemble.isEmpty()) message = "Ensemble member data is unavailable."
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        message = "Ensemble member data is unavailable."
                    } finally {
                        loading = false
                    }
                }
            }) { Text("Show ECMWF ensemble range") }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (message.isNotBlank()) Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
            result?.let { comparison ->
                Text("Comparison coverage", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                Text("${comparison.overlap} shared hourly intervals. Each row shows the maximum across hours with values from both sources.")
                comparison.firstSource?.let { ComparisonSourceDetails("A", comparison.first, it, zone, format) }
                comparison.secondSource?.let { ComparisonSourceDetails("B", comparison.second, it, zone, format) }
                Text("Sources may share model inputs. Differences do not establish forecast confidence.",
                    style = MaterialTheme.typography.bodySmall)
                comparison.fields.forEach { field ->
                    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(field.label, style = MaterialTheme.typography.titleSmall)
                        if (field.comparable) {
                            Text("A · ${value(field.first, field.unit)}    B · ${value(field.second, field.unit)}")
                            Text("${field.pairedHours} of ${comparison.overlap} shared hours",
                                style = MaterialTheme.typography.bodySmall)
                            if (field.materialDifference) Text("Material disagreement", color = MaterialTheme.colorScheme.error)
                        } else {
                            Text("No paired values", style = MaterialTheme.typography.bodySmall)
                        }
                    } }
                }
                comparison.advice.forEach { Text(it) }
            }
            if (ensemble.isNotEmpty()) {
                Text("Open-Meteo · ECMWF member spread. This range is not a calibrated probability interval.")
                ensemble.forEach { range ->
                    Text("${range.hour.atZone(zone).format(format)} · ${temperature(range.low, fahrenheit)} to ${temperature(range.high, fahrenheit)} · ${range.members} members")
                }
            }
        }
    }, confirmButton = { TextButton(onClick = onClose) { Text("Close") } })
}

@Composable
private fun ComparisonSourceDetails(label: String, name: String, source: ComparisonSource,
                                    zone: ZoneId, format: DateTimeFormatter) {
    Text("$label · $name", style = MaterialTheme.typography.titleSmall)
    val fetched = source.fetched?.atZone(zone)?.format(format) ?: "Unavailable"
    Text("Fetched · $fetched" + if (source.stale) " · Stale" else "",
        style = MaterialTheme.typography.bodySmall)
    Text("Issued · ${source.issued?.atZone(zone)?.format(format) ?: "Unavailable"}",
        style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun ForecastSourcePicker(label: String, selected: WeatherChoice, choices: List<WeatherChoice>,
                                 other: WeatherChoice, enabled: Boolean, onSelect: (WeatherChoice) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(enabled = enabled, onClick = { open = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("$label · ${selected.sourceLabel}", Modifier.weight(1f))
            WearIcon(R.drawable.wc_chevron, size = 18, tint = LocalContentColor.current)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.heightIn(max = 360.dp)) {
            choices.forEach { choice ->
                DropdownMenuItem(text = { Text(choice.sourceLabel) }, enabled = choice != other, onClick = {
                    open = false
                    onSelect(choice)
                })
            }
        }
    }
}

@Composable
internal fun OfficialAlertPanel(context: Context, reading: AlertReading, zone: ZoneId) {
    val format = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
    val colors = MaterialTheme.colorScheme
    val state = reading.presentation()
    val (background, foreground) = when (state) {
        AlertPresentation.SEVERE_WARNING -> colors.errorContainer to colors.onErrorContainer
        AlertPresentation.WATCH, AlertPresentation.WARNING -> colors.tertiaryContainer to colors.onTertiaryContainer
        AlertPresentation.ADVISORY -> colors.secondaryContainer to colors.onSecondaryContainer
        else -> colors.surfaceVariant to colors.onSurfaceVariant
    }
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = background, contentColor = foreground)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Official NWS alerts", style = MaterialTheme.typography.titleMedium)
            Text(state.label, style = MaterialTheme.typography.labelLarge)
            if (!reading.available) Text(if (reading.alerts.isEmpty()) "Alert feed unavailable for this location." else "Alert feed unavailable. Showing still-effective cached warnings.")
            else if (reading.alerts.isEmpty()) Text("The NWS feed returned no active alerts for this point. Check local conditions.")
            reading.alerts.forEach { alert ->
                Text(alert.title, style = MaterialTheme.typography.titleSmall)
                Text("${alert.issuer} · ${alert.severity}")
                alert.effective?.let { Text("Effective ${it.atZone(zone).format(format)}") }
                Text("Expires ${alert.expires.atZone(zone).format(format)}")
                if (alert.area.isNotBlank()) Text(alert.area)
                if (alert.instructions.isNotBlank()) Text(alert.instructions)
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(alert.url))) }
                }) { Text("Official alert details") }
            }
        }
    }
}

