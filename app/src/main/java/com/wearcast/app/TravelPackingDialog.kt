package com.wearcast.app

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

@Composable
internal fun TravelPackingDialog(
    places: PlaceStore, wardrobe: WardrobeStore, activeProfile: String, onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = context.getSharedPreferences("travelPacking", 0)
    val cities = remember { places.places() }
    var saved by remember {
        mutableStateOf(runCatching {
            val data = JSONArray(prefs.getString("lists", "[]"))
            (0 until data.length()).map { PackingList.read(data.getJSONObject(it)) }
        }.getOrDefault(emptyList()))
    }
    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf(places.active() ?: cities.firstOrNull()) }
    var from by remember { mutableStateOf(LocalDate.now().toString()) }
    var through by remember { mutableStateOf(from) }
    var stops by remember { mutableStateOf(emptyList<PackingStop>()) }
    var profiles by remember { mutableStateOf(emptyList<WardrobeProfile>()) }
    var selected by remember { mutableStateOf(setOf(activeProfile)) }
    var activities by remember { mutableStateOf(emptyList<PackingActivity>()) }
    var activityStop by remember { mutableStateOf<PackingStop?>(null) }
    var activity by remember { mutableStateOf(ActivityProfile.WALKING) }
    var variant by remember(activity) { mutableStateOf(activity.variants.first()) }
    var laundry by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PackingList?>(null) }
    var status by remember { mutableStateOf("") }
    var generating by remember { mutableStateOf(false) }
    var pendingExport by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteRequest by remember { mutableStateOf<PackingList?>(null) }
    var extraName by remember { mutableStateOf("") }
    var addingItem by remember { mutableStateOf(false) }
    LaunchedEffect(wardrobe) {
        profiles = withContext(Dispatchers.IO) { wardrobe.profiles() }
        selected = selected.intersect(profiles.map { it.id }.toSet()).ifEmpty { setOf(WardrobeStore.DEFAULT_PROFILE) }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val text = pendingExport
        pendingExport = null
        if (uri != null && text != null) scope.launch {
            val written = withContext(Dispatchers.IO) {
                runCatching {
                    requireNotNull(context.contentResolver.openOutputStream(uri)).bufferedWriter().use { it.write(text) }
                }.isSuccess
            }
            status = if (written) "Packing list exported." else "Could not export the list."
        }
    }
    fun save(lists: List<PackingList>) {
        saved = lists
        prefs.edit().putString("lists", JSONArray(lists.map(PackingList::json)).toString()).apply()
    }
    fun applyEdit(edited: PackingList) {
        result = edited
        if (saved.any { it.id == edited.id }) save(saved.map { if (it.id == edited.id) edited else it })
    }

    val scroll = key(result?.id) { rememberScrollState() }
    AlertDialog(
        onDismissRequest = onClose, title = { Text("Travel packing") },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        text = {
            Column(Modifier.verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val current = result
                if (current != null) {
                    Text(current.name, style = MaterialTheme.typography.titleMedium)
                    current.notes.forEach { Text(it) }
                    var previous: Pair<String, ClothingCategory>? = null
                    current.rows.forEachIndexed { index, row ->
                        val section = row.traveler to row.category
                        if (section != previous) {
                            Text("${row.traveler} · ${row.category.name.lowercase().replaceFirstChar(Char::uppercaseChar)}",
                                style = MaterialTheme.typography.titleSmall)
                            previous = section
                        }
                        fun replace(updated: PackingRow) {
                            applyEdit(current.copy(rows = current.rows.toMutableList().apply { set(index, updated) }))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(row.packed, { replace(row.copy(packed = it)) },
                                Modifier.semantics { contentDescription = "Packed: ${row.name}" })
                            Column(Modifier.weight(1f)) {
                                Text(row.name)
                                val missing = (row.quantity - row.ready).coerceAtLeast(0)
                                Text(if (missing > 0) "${row.quantity} to pack · $missing needed"
                                    else "${row.quantity} to pack · ready in wardrobe")
                            }
                            TextButton(onClick = { replace(row.copy(quantity = row.quantity - 1)) },
                                modifier = Modifier.semantics { contentDescription = "Pack one fewer ${row.name}" },
                                enabled = row.quantity > 1) { Text("−") }
                            TextButton(onClick = { replace(row.copy(quantity = row.quantity + 1)) },
                                modifier = Modifier.semantics { contentDescription = "Pack one more ${row.name}" },
                                enabled = row.quantity < 99) { Text("+") }
                        }
                    }
                    TextButton(onClick = { extraName = ""; addingItem = true }) { Text("Add a personal packing item") }
                    if (current.combinations.isNotEmpty()) {
                        Text("Reusable combinations", style = MaterialTheme.typography.titleSmall)
                        current.combinations.forEach { Text(it) }
                    }
                    TextButton(onClick = {
                        val otherLists = saved.filterNot { it.id == current.id }
                        if (otherLists.size >= 12) status = "Remove an old checklist before saving another."
                        else {
                            save(listOf(current) + otherLists)
                            status = "Packing list saved."
                        }
                    }) { Text("Save checklist") }
                    TextButton(onClick = {
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, current.shareText())
                        }, "Share packing list"))
                    }) { Text("Share checklist") }
                    TextButton(onClick = {
                        pendingExport = current.shareText()
                        export.launch("WearCast-packing.txt")
                    }) { Text("Export text") }
                    TextButton(onClick = { result = null; status = "" }) { Text("Back to trip setup") }
                } else {
                    saved.forEach { list ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { result = list; status = "" }, modifier = Modifier.weight(1f)) { Text(list.name) }
                            TextButton(onClick = { deleteRequest = list }) { Text("Remove") }
                        }
                    }
                    OutlinedTextField(name, { name = it.take(80) }, label = { Text("Trip name") }, singleLine = true)
                    Text("Destinations", style = MaterialTheme.typography.titleSmall)
                    if (cities.isEmpty()) Text("Save a city in WearCast before planning a trip.")
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        cities.forEach { place ->
                            FilterChip(city == place, { city = place }, { Text(place.name) })
                        }
                    }
                    OutlinedTextField(from, { from = it.take(10) }, label = { Text("Arrival (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(through, { through = it.take(10) }, label = { Text("Departure (YYYY-MM-DD)") }, singleLine = true)
                    TextButton(enabled = city != null && stops.size < 5, onClick = {
                        val start = runCatching { LocalDate.parse(from) }.getOrNull()
                        val end = runCatching { LocalDate.parse(through) }.getOrNull()
                        if (start == null || end == null || end < start || !end.isBefore(start.plusDays(60))) {
                            status = "Enter valid dates spanning at most 60 days for each destination."
                        } else {
                            stops = (stops + PackingStop(requireNotNull(city), start, end)).distinct()
                            status = ""
                        }
                    }) { Text("Add destination dates") }
                    stops.forEach { stop ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${stop.place.name} · ${stop.from} to ${stop.through}", Modifier.weight(1f))
                            TextButton(onClick = {
                                stops = stops - stop
                                activities = activities.filterNot { it.stop == stop }
                                if (activityStop == stop) activityStop = null
                            }) { Text("Remove") }
                        }
                    }
                    Text("Travelers", style = MaterialTheme.typography.titleSmall)
                    profiles.forEach { profile ->
                        FilterChip(profile.id in selected, {
                            if (profile.id in selected) selected -= profile.id
                            else if (selected.size < 6) selected += profile.id
                        }, { Text(profile.name) })
                    }
                    Text("Planned activities", style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        FilterChip(activityStop == null, { activityStop = null }, { Text("All destinations") })
                        stops.forEach { stop ->
                            FilterChip(activityStop == stop, { activityStop = stop },
                                { Text("${stop.place.name} · ${stop.from}") })
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        ActivityProfile.entries.forEach { profile ->
                            FilterChip(activity == profile, { activity = profile }, { Text(profile.label) })
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        activity.variants.forEach { option ->
                            FilterChip(variant == option, { variant = option }, { Text(option) })
                        }
                    }
                    TextButton(enabled = activities.size < 5, onClick = {
                        activities = (activities + PackingActivity(ActivityRequest(activity, variant), activityStop)).distinct()
                    }) { Text("Add activity") }
                    activities.forEach { plan ->
                        TextButton(onClick = { activities = activities - plan }) {
                            Text("${plan.request.profile.label} · ${plan.request.variant} · " +
                                "${plan.stop?.place?.name ?: "All destinations"} · Remove")
                        }
                    }
                    FilterChip(laundry, { laundry = !laundry }, { Text("Laundry available") })
                    Text("Uses the saved forecast for each destination, if still current. Refresh each city for newer coverage.")
                    Button(enabled = stops.isNotEmpty() && profiles.any { it.id in selected } && !generating,
                        onClick = {
                            val tripStops = stops
                            val tripActivities = activities
                            val tripProfiles = profiles.filter { it.id in selected }
                            val tripName = name.trim().ifEmpty { tripStops.first().place.name }
                            val hasLaundry = laundry
                            generating = true
                            scope.launch {
                                try {
                                    result = withContext(Dispatchers.IO) {
                                        val repository = WeatherRepository.get(context)
                                        val forecasts = tripStops.map { it.place }.distinctBy { it.id }.mapNotNull { place ->
                                            val cached = repository.cached(place).cached
                                            runCatching { place.id to org.json.JSONObject(cached.json).hourlyForecast(cached.updated) }.getOrNull()
                                        }.toMap()
                                        val travelers = tripProfiles.map {
                                            PackingTraveler(it, places.prefs.getInt(temperatureSensitivityKey(it.id), 0), wardrobe.items(it.id))
                                        }
                                        generatePackingList(tripName, tripStops, tripActivities, travelers, hasLaundry,
                                            forecasts, MasterCatalog.get(context), Instant.now())
                                    }
                                    status = ""
                                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    status = "Could not generate a packing list."
                                } finally {
                                    generating = false
                                }
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text(if (generating) "Planning…" else "Generate checklist") }
                }
                if (status.isNotEmpty()) Text(status)
            }
        }
    )
    deleteRequest?.let { list ->
        AlertDialog(onDismissRequest = { deleteRequest = null }, title = { Text("Remove ${list.name}?") },
            confirmButton = {
                TextButton(onClick = { save(saved.filterNot { it.id == list.id }); deleteRequest = null }) { Text("Remove") }
            }, dismissButton = { TextButton(onClick = { deleteRequest = null }) { Text("Cancel") } })
    }
    if (addingItem) AlertDialog(onDismissRequest = { addingItem = false }, title = { Text("Personal packing item") },
        text = { OutlinedTextField(extraName, { extraName = it.take(100) }, label = { Text("Item name") }, singleLine = true) },
        confirmButton = {
            TextButton(enabled = extraName.isNotBlank(), onClick = {
                result?.let { list ->
                    val row = PackingRow("Personal items", ClothingCategory.EQUIPMENT, extraName.trim(), 1, 0)
                    applyEdit(list.copy(rows = list.rows + row))
                }
                addingItem = false
            }) { Text("Add item") }
        }, dismissButton = { TextButton(onClick = { addingItem = false }) { Text("Cancel") } })
}
