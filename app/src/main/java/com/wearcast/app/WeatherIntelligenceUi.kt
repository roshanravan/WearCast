package com.wearcast.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.concurrent.thread
import kotlin.math.roundToInt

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
    var first by remember(place) { mutableStateOf(repository.primary(place)) }
    var second by remember(place) { mutableStateOf(choices.firstOrNull { it != first && it.vendor != first.vendor } ?: choices.first { it != first }) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<WeatherComparison?>(null) }
    var ensemble by remember { mutableStateOf<List<EnsembleRange>>(emptyList()) }
    val dispatch = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val format = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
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
            Text("Forecast A")
            choices.forEach { item -> FilterChip(first == item, { first = item; result = null }, { Text(item.sourceLabel) }, enabled = !loading) }
            Text("Forecast B")
            choices.forEach { item -> FilterChip(second == item, { second = item; result = null }, { Text(item.sourceLabel) }, enabled = !loading) }
            Button(enabled = !loading && first != second, onClick = {
                val left = first
                val right = second
                loading = true
                message = ""
                result = null
                ensemble = emptyList()
                thread {
                    val outcome = runCatching { repository.compare(place, live, left, right, start, duration) }
                    dispatch.post {
                        result = outcome.getOrNull()
                        if (outcome.isFailure) message = "Comparison unavailable. A source may have limited coverage or be cooling down."
                        loading = false
                    }
                }
            }) { Text("Compare selected sources") }
            OutlinedButton(enabled = !loading, onClick = {
                loading = true
                message = ""
                result = null
                ensemble = emptyList()
                thread {
                    val outcome = runCatching { repository.ensemble(place) }
                    dispatch.post {
                        ensemble = outcome.getOrDefault(emptyList())
                        if (ensemble.isEmpty()) message = "Ensemble member data is unavailable."
                        loading = false
                    }
                }
            }) { Text("Show ECMWF ensemble range") }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (message.isNotBlank()) Text(message)
            result?.let { comparison ->
                Text("${comparison.overlap} shared hourly intervals · maxima across paired values")
                Text("Sources may share model inputs. Differences are not calibrated confidence intervals. Issuance times are not always available.")
                comparison.fields.forEach { field ->
                    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(10.dp)) {
                        Text(field.label, style = MaterialTheme.typography.titleSmall)
                        Text("${comparison.first} · ${value(field.first, field.unit)}")
                        Text("${comparison.second} · ${value(field.second, field.unit)}")
                        if (field.materialDifference) Text("Material disagreement", color = MaterialTheme.colorScheme.error)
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
internal fun OfficialAlertPanel(context: Context, reading: AlertReading, zone: ZoneId) {
    val format = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Official NWS warnings", style = MaterialTheme.typography.titleMedium)
            if (!reading.available) Text(if (reading.alerts.isEmpty()) "Alert feed unavailable for this location." else "Alert feed unavailable. Showing still-effective cached warnings.")
            else if (reading.alerts.isEmpty()) Text("The active NWS feed returned no warnings for this point. Check local conditions.")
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

