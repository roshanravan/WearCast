package com.wearcast.app

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

internal fun readMotorcycleSetup(context: Context, variant: String): MotorcycleSetup {
    val fallback = suggestedMotorcycleSetup(variant)
    val prefs = context.getSharedPreferences("motorcycle_setups", Context.MODE_PRIVATE)
    val key = "$variant."
    return MotorcycleSetup(
        prefs.getInt(key + "speed", fallback.speedKmh).coerceIn(0, 160),
        prefs.getInt(key + "heading", -1).takeIf { it in 0..359 },
        MotorcycleWindshield.entries.firstOrNull { it.name == prefs.getString(key + "shield", null) } ?: fallback.windshield,
        MotorcycleFairing.entries.firstOrNull { it.name == prefs.getString(key + "fairing", null) } ?: fallback.fairing,
        prefs.getBoolean(key + "grips", false), prefs.getBoolean(key + "seat", false),
        prefs.getBoolean(key + "clothing", false)
    )
}

@Composable
internal fun MotorcycleSetupControl(context: Context, variant: String, value: MotorcycleSetup, onChange: (MotorcycleSetup) -> Unit) {
    var editing by remember(variant) { mutableStateOf(false) }
    TextButton(onClick = { editing = true }) { Text("Motorcycle setup · ${value.speedKmh} km/h") }
    if (!editing) return
    var speed by remember { mutableStateOf(value.speedKmh.toString()) }
    var heading by remember { mutableStateOf(value.heading?.toString().orEmpty()) }
    var draft by remember { mutableStateOf(value) }
    val validSpeed = speed.toIntOrNull()?.takeIf { it in 0..160 }
    val validHeading = heading.toIntOrNull()?.takeIf { it in 0..359 }
    AlertDialog(onDismissRequest = { editing = false }, title = { Text("Motorcycle setup") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(speed, { speed = it.filter(Char::isDigit).take(3) },
                    label = { Text("Estimated riding speed (km/h)") }, isError = validSpeed == null)
                OutlinedTextField(heading, { heading = it.filter(Char::isDigit).take(3) },
                    label = { Text("Heading from north (optional)") }, isError = heading.isNotEmpty() && validHeading == null)
                Text("Windshield")
                MotorcycleWindshield.entries.forEach { shield ->
                    FilterChip(draft.windshield == shield, { draft = draft.copy(windshield = shield) }, { Text(shield.label) })
                }
                Text("Fairing")
                MotorcycleFairing.entries.forEach { fairing ->
                    FilterChip(draft.fairing == fairing, { draft = draft.copy(fairing = fairing) }, { Text(fairing.label) })
                }
                FilterChip(draft.heatedGrips, { draft = draft.copy(heatedGrips = !draft.heatedGrips) }, { Text("Heated grips installed") })
                FilterChip(draft.heatedSeat, { draft = draft.copy(heatedSeat = !draft.heatedSeat) }, { Text("Heated seat installed") })
                FilterChip(draft.heatedClothing, { draft = draft.copy(heatedClothing = !draft.heatedClothing) }, { Text("Heated clothing available") })
            }
        }, confirmButton = {
            TextButton(enabled = validSpeed != null && (heading.isEmpty() || validHeading != null), onClick = {
                val next = draft.copy(speedKmh = requireNotNull(validSpeed), heading = validHeading)
                val key = "$variant."
                context.getSharedPreferences("motorcycle_setups", Context.MODE_PRIVATE).edit()
                    .putInt(key + "speed", next.speedKmh).putInt(key + "heading", next.heading ?: -1)
                    .putString(key + "shield", next.windshield.name).putString(key + "fairing", next.fairing.name)
                    .putBoolean(key + "grips", next.heatedGrips).putBoolean(key + "seat", next.heatedSeat)
                    .putBoolean(key + "clothing", next.heatedClothing).apply()
                onChange(next)
                editing = false
            }) { Text("Save for $variant") }
        }, dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } })
}
