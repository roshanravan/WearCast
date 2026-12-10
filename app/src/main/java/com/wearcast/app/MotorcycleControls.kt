package com.wearcast.app

import android.content.Context
import android.content.SharedPreferences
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
import java.util.UUID
import org.json.JSONObject

internal data class MotorcycleProfile(val id: String, val name: String)

internal class MotorcycleSetups(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences("motorcycle_setups", Context.MODE_PRIVATE))

    private fun names() = runCatching { JSONObject(prefs.getString("vehicles", "{}").orEmpty()) }.getOrElse { JSONObject() }

    fun profiles(): List<MotorcycleProfile> {
        val stored = names()
        return listOf(defaultProfile) + stored.keys().asSequence()
            .map { MotorcycleProfile(it, stored.getString(it)) }.sortedBy { it.name.lowercase() }.toList()
    }

    fun selected(variant: String): MotorcycleProfile =
        profiles().firstOrNull { it.id == prefs.getString("$variant.vehicle", null) } ?: defaultProfile

    fun create(name: String): MotorcycleProfile {
        val label = name.trim()
        val vehicles = names()
        require(label.isNotEmpty() && label.length <= 50 && vehicles.length() < 12)
        require(profiles().none { it.name.equals(label, ignoreCase = true) })
        val id = UUID.randomUUID().toString()
        prefs.edit().putString("vehicles", vehicles.put(id, label).toString()).apply()
        return MotorcycleProfile(id, label)
    }

    fun delete(profile: MotorcycleProfile) {
        require(profile != defaultProfile)
        val stored = names()
        stored.remove(profile.id)
        val changes = prefs.edit().putString("vehicles", stored.toString())
        for ((key, value) in prefs.all) {
            if (key.startsWith("vehicle.${profile.id}.") || (key.endsWith(".vehicle") && value == profile.id)) {
                changes.remove(key)
            }
        }
        changes.apply()
    }

    fun read(variant: String, profile: MotorcycleProfile = selected(variant)): MotorcycleSetup {
        val fallback = suggestedMotorcycleSetup(variant)
        val key = setupKey(variant, profile)
        return MotorcycleSetup(
            prefs.getInt(key + "speed", fallback.speedKmh).coerceIn(0, 160),
            prefs.getInt(key + "heading", -1).takeIf { it in 0..359 },
            MotorcycleWindshield.entries.firstOrNull { it.name == prefs.getString(key + "shield", null) } ?: fallback.windshield,
            MotorcycleFairing.entries.firstOrNull { it.name == prefs.getString(key + "fairing", null) } ?: fallback.fairing,
            prefs.getBoolean(key + "grips", false), prefs.getBoolean(key + "seat", false),
            prefs.getBoolean(key + "clothing", false),
            prefs.getInt(key + "rest", -1).takeIf { it in 0..1440 },
            prefs.getInt(key + "luggage", -1).takeIf { it in 0..300 },
            prefs.getInt(key + "elevation", -1).takeIf { it in 0..9000 }
        )
    }

    fun save(variant: String, profile: MotorcycleProfile, value: MotorcycleSetup) {
        val key = setupKey(variant, profile)
        prefs.edit().putString("$variant.vehicle", profile.id)
            .putInt(key + "speed", value.speedKmh).putInt(key + "heading", value.heading ?: -1)
            .putString(key + "shield", value.windshield.name).putString(key + "fairing", value.fairing.name)
            .putBoolean(key + "grips", value.heatedGrips).putBoolean(key + "seat", value.heatedSeat)
            .putBoolean(key + "clothing", value.heatedClothing)
            .putInt(key + "rest", value.restMinutes ?: -1)
            .putInt(key + "luggage", value.luggageLiters ?: -1)
            .putInt(key + "elevation", value.elevationGainMeters ?: -1).apply()
    }

    private fun setupKey(variant: String, profile: MotorcycleProfile) =
        if (profile == defaultProfile) "$variant." else "vehicle.${profile.id}.$variant."

    companion object { val defaultProfile = MotorcycleProfile("default", "Default motorcycle") }
}

internal fun readMotorcycleSetup(context: Context, variant: String): MotorcycleSetup = MotorcycleSetups(context).read(variant)

@Composable
internal fun MotorcycleSetupControl(context: Context, variant: String, value: MotorcycleSetup, onChange: (MotorcycleSetup) -> Unit) {
    val store = remember(context) { MotorcycleSetups(context) }
    var profiles by remember { mutableStateOf(store.profiles()) }
    var selected by remember(variant) { mutableStateOf(store.selected(variant)) }
    var editing by remember(variant) { mutableStateOf(false) }
    TextButton(onClick = { editing = true }) { Text("${selected.name} · ${value.speedKmh} km/h") }
    if (!editing) return
    var speed by remember { mutableStateOf(value.speedKmh.toString()) }
    var heading by remember { mutableStateOf(value.heading?.toString().orEmpty()) }
    var draft by remember { mutableStateOf(value) }
    var rest by remember { mutableStateOf(value.restMinutes?.toString().orEmpty()) }
    var luggage by remember { mutableStateOf(value.luggageLiters?.toString().orEmpty()) }
    var elevation by remember { mutableStateOf(value.elevationGainMeters?.toString().orEmpty()) }
    var newName by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    fun load(profile: MotorcycleProfile) {
        selected = profile
        draft = store.read(variant, profile)
        speed = draft.speedKmh.toString()
        heading = draft.heading?.toString().orEmpty()
        rest = draft.restMinutes?.toString().orEmpty()
        luggage = draft.luggageLiters?.toString().orEmpty()
        elevation = draft.elevationGainMeters?.toString().orEmpty()
    }
    val validSpeed = speed.toIntOrNull()?.takeIf { it in 0..160 }
    val validHeading = heading.toIntOrNull()?.takeIf { it in 0..359 }
    val validRest = rest.toIntOrNull()?.takeIf { it in 0..1440 }
    val validLuggage = luggage.toIntOrNull()?.takeIf { it in 0..300 }
    val validElevation = elevation.toIntOrNull()?.takeIf { it in 0..9000 }
    AlertDialog(onDismissRequest = { selected = store.selected(variant); editing = false }, title = { Text("Motorcycle setup") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Motorcycle")
                profiles.forEach { profile ->
                    FilterChip(selected == profile, { load(profile) }, { Text(profile.name) })
                }
                OutlinedTextField(newName, { newName = it.take(50) }, label = { Text("New motorcycle name") }, singleLine = true)
                TextButton(enabled = newName.isNotBlank() && profiles.size < 13 &&
                    profiles.none { it.name.equals(newName.trim(), ignoreCase = true) }, onClick = {
                    val profile = store.create(newName)
                    profiles = store.profiles()
                    newName = ""
                    load(profile)
                }) { Text("Add motorcycle") }
                if (selected != MotorcycleSetups.defaultProfile) TextButton(onClick = { confirmDelete = true }) {
                    Text("Remove motorcycle")
                }
                OutlinedTextField(speed, { speed = it.filter(Char::isDigit).take(3) },
                    label = { Text("Estimated riding speed (km/h)") }, isError = validSpeed == null)
                OutlinedTextField(heading, { heading = it.filter(Char::isDigit).take(3) },
                    label = { Text("Heading from north (optional)") }, isError = heading.isNotEmpty() && validHeading == null)
                OutlinedTextField(rest, { rest = it.filter(Char::isDigit).take(4) },
                    label = { Text("Total rest minutes (optional)") }, isError = rest.isNotEmpty() && validRest == null)
                OutlinedTextField(luggage, { luggage = it.filter(Char::isDigit).take(3) },
                    label = { Text("Luggage capacity in liters (optional)") }, isError = luggage.isNotEmpty() && validLuggage == null)
                OutlinedTextField(elevation, { elevation = it.filter(Char::isDigit).take(4) },
                    label = { Text("Elevation gain in meters (optional)") }, isError = elevation.isNotEmpty() && validElevation == null)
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
            TextButton(enabled = validSpeed != null && (heading.isEmpty() || validHeading != null) &&
                (rest.isEmpty() || validRest != null) && (luggage.isEmpty() || validLuggage != null) &&
                (elevation.isEmpty() || validElevation != null), onClick = {
                val next = draft.copy(speedKmh = requireNotNull(validSpeed), heading = validHeading,
                    restMinutes = validRest, luggageLiters = validLuggage, elevationGainMeters = validElevation)
                store.save(variant, selected, next)
                onChange(next)
                editing = false
            }) { Text("Save for $variant") }
        }, dismissButton = { TextButton(onClick = { selected = store.selected(variant); editing = false }) { Text("Cancel") } })
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Remove ${selected.name}?") },
        text = { Text("This removes the saved settings for this motorcycle across riding variants.") },
        confirmButton = { TextButton(onClick = {
            store.delete(selected)
            profiles = store.profiles()
            val remaining = store.selected(variant)
            load(remaining)
            onChange(store.read(variant, remaining))
            confirmDelete = false
        }) { Text("Remove") } }, dismissButton = {
            TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
        })
}
