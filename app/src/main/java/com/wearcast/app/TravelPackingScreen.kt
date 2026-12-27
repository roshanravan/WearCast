package com.wearcast.app

import android.content.Intent
import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun TravelPackingScreen(
    places: PlaceStore, wardrobe: WardrobeStore, activeProfile: String, modifier: Modifier = Modifier,
    onManageLocations: () -> Unit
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
    var name by rememberSaveable { mutableStateOf("") }
    var cityId by rememberSaveable { mutableStateOf(places.active()?.id ?: cities.firstOrNull()?.id) }
    val city = cities.firstOrNull { it.id == cityId } ?: cities.firstOrNull()
    var choosingCity by remember { mutableStateOf(false) }
    var from by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var through by rememberSaveable { mutableStateOf(from) }
    val stopSaver = listSaver<List<PackingStop>, String>(
        save = { stops -> stops.flatMap { listOf(it.place.id, it.from.toString(), it.through.toString()) } },
        restore = { values ->
            values.chunked(3).mapNotNull { row ->
                val place = cities.firstOrNull { it.id == row[0] } ?: return@mapNotNull null
                PackingStop(place, LocalDate.parse(row[1]), LocalDate.parse(row[2]))
            }
        }
    )
    var stops by rememberSaveable(stateSaver = stopSaver) { mutableStateOf(emptyList<PackingStop>()) }
    var profiles by remember { mutableStateOf(emptyList<WardrobeProfile>()) }
    val profileSaver = listSaver<Set<String>, String>(save = { it.toList() }, restore = { it.toSet() })
    var selected by rememberSaveable(stateSaver = profileSaver) { mutableStateOf(setOf(activeProfile)) }
    fun stopKey(stop: PackingStop) = "${stop.place.id}:${stop.from}:${stop.through}"
    val activitySaver = listSaver<List<PackingActivity>, String>(
        save = { entries -> entries.flatMap { listOf(it.request.profile.name, it.request.variant, it.stop?.let(::stopKey).orEmpty()) } },
        restore = { values ->
            values.chunked(3).mapNotNull { row ->
                val profile = ActivityProfile.entries.firstOrNull { it.name == row[0] } ?: return@mapNotNull null
                val stop = if (row[2].isEmpty()) null else stops.firstOrNull { stopKey(it) == row[2] } ?: return@mapNotNull null
                PackingActivity(ActivityRequest(profile, row[1]), stop)
            }
        }
    )
    var activities by rememberSaveable(stateSaver = activitySaver) { mutableStateOf(emptyList<PackingActivity>()) }
    var activityStopKey by rememberSaveable { mutableStateOf<String?>(null) }
    val activityStop = stops.firstOrNull { stopKey(it) == activityStopKey }
    var activity by rememberSaveable { mutableStateOf(ActivityProfile.WALKING) }
    var variant by rememberSaveable(activity) { mutableStateOf(activity.variants.first()) }
    var laundry by rememberSaveable { mutableStateOf(false) }
    val resultSaver = Saver<PackingList?, String>(
        save = { it?.json()?.toString() },
        restore = { runCatching { PackingList.read(org.json.JSONObject(it)) }.getOrNull() }
    )
    var result by rememberSaveable(stateSaver = resultSaver) { mutableStateOf<PackingList?>(null) }
    var remainingOnly by rememberSaveable(result?.id) { mutableStateOf(false) }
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

    fun pickDate(value: String, onDate: (String) -> Unit) {
        val date = runCatching { LocalDate.parse(value) }.getOrElse { LocalDate.now() }
        DatePickerDialog(context, { _, year, month, day ->
            onDate(LocalDate.of(year, month + 1, day).toString())
        }, date.year, date.monthValue - 1, date.dayOfMonth).show()
    }

    BackHandler(enabled = result != null) { result = null; status = "" }
    val scroll = rememberScrollState()
    LaunchedEffect(result?.id) { scroll.scrollTo(0) }
    Column(modifier.fillMaxWidth().verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Travel packing", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                val current = result
                if (current != null) {
                    Text(current.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                    Text("${current.rows.count { it.packed }} of ${current.rows.size} items packed",
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val otherLists = saved.filterNot { it.id == current.id }
                            if (otherLists.size >= 12) status = "Remove an old checklist before saving another."
                            else {
                                save(listOf(current) + otherLists)
                                status = "Packing list saved."
                            }
                        }) { Text("Save checklist") }
                        OutlinedButton(onClick = {
                            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, current.shareText())
                            }, "Share packing list"))
                        }) { Text("Share checklist") }
                        OutlinedButton(onClick = {
                            pendingExport = current.shareText()
                            export.launch("WearCast-packing.txt")
                        }) { Text("Export text") }
                    }
                    if (status.isNotEmpty()) Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    FilterChip(remainingOnly, { remainingOnly = !remainingOnly }, { Text("Show unpacked only") })
                    if (remainingOnly && current.rows.all { it.packed }) Text("Everything on this checklist is packed.")
                    Text("Forecast coverage and planning assumptions", style = MaterialTheme.typography.titleSmall)
                    current.notes.forEach { Text(it) }
                    val tripGear = remember(stops, current.id) {
                        val repo = WeatherRepository.get(context)
                        val now = Instant.now()
                        stops.map { it.place }.distinctBy { it.id }.flatMap { place ->
                            val cached = repo.cached(place).cached
                            runCatching {
                                val rootJson = org.json.JSONObject(cached.json)
                                val fc = rootJson.hourlyForecast(cached.updated)
                                evaluateEnvironmentalAdvisory(
                                    root = rootJson,
                                    forecast = fc,
                                    rawUsAqi = cached.aqi,
                                    now = now,
                                    advancedAirEnabled = places.prefs.getBoolean("weatherAirAdvanced:${place.id}", false)
                                ).recommendedGear
                            }.getOrDefault(emptyList())
                        }.distinctBy { it.gear.id }
                    }
                    if (tripGear.isNotEmpty()) {
                        ProtectiveGearSection(tripGear, compact = true)
                    }
                    var previous: Pair<String, ClothingCategory>? = null
                    current.rows.forEachIndexed { index, row ->
                        if (remainingOnly && row.packed) return@forEachIndexed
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
                    TextButton(onClick = { result = null; status = "" }) { Text("Back to trip setup") }
                } else {
                    if (saved.isNotEmpty()) Text("Saved checklists", style = MaterialTheme.typography.titleMedium)
                    saved.forEach { list ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { result = list; status = "" }, modifier = Modifier.weight(1f)) { Text(list.name) }
                            TextButton(onClick = { deleteRequest = list }) { Text("Remove") }
                        }
                    }
                    OutlinedTextField(name, { name = it.take(80) }, Modifier.fillMaxWidth(),
                        label = { Text("Trip name") }, singleLine = true)
                    Text("Destinations", style = MaterialTheme.typography.titleSmall)
                    if (cities.isEmpty()) {
                        Text("Save a city in WearCast before planning a trip.")
                        OutlinedButton(onClick = onManageLocations) { Text("Open location settings") }
                    }
                    if (city != null) Box(Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { choosingCity = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("City · ${city.name}", Modifier.weight(1f))
                            WearIcon(R.drawable.wc_chevron, size = 18)
                        }
                        DropdownMenu(expanded = choosingCity, onDismissRequest = { choosingCity = false }) {
                            cities.forEach { place ->
                                DropdownMenuItem(text = { Text(place.name) }, onClick = {
                                    cityId = place.id
                                    choosingCity = false
                                })
                            }
                        }
                    }
                    OutlinedTextField(from, { from = it.take(10) }, Modifier.fillMaxWidth(),
                        label = { Text("Arrival (YYYY-MM-DD)") }, singleLine = true,
                        trailingIcon = { IconButton(onClick = { pickDate(from) { from = it } }, modifier = Modifier.minimumInteractiveComponentSize().sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                            WearIcon(R.drawable.wc_calendar, "Pick arrival date")
                        } })
                    OutlinedTextField(through, { through = it.take(10) }, Modifier.fillMaxWidth(),
                        label = { Text("Departure (YYYY-MM-DD)") }, singleLine = true,
                        trailingIcon = { IconButton(onClick = { pickDate(through) { through = it } }, modifier = Modifier.minimumInteractiveComponentSize().sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                            WearIcon(R.drawable.wc_calendar, "Pick departure date")
                        } })
                    FilledTonalButton(enabled = city != null && stops.size < 5, onClick = {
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
                                if (activityStop == stop) activityStopKey = null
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
                        FilterChip(activityStop == null, { activityStopKey = null }, { Text("All destinations") })
                        stops.forEach { stop ->
                            FilterChip(activityStop == stop, { activityStopKey = stopKey(stop) },
                                { Text("${stop.place.name} · ${stop.from}") })
                        }
                    }
                    ActivityProfileSelector(activity, onSelect = { activity = it })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        activity.variants.forEach { option ->
                            FilterChip(variant == option, { variant = option }, { Text(option) })
                        }
                    }
                    FilledTonalButton(enabled = activities.size < 5, onClick = {
                        activities = (activities + PackingActivity(ActivityRequest(activity, variant), activityStop)).distinct()
                    }) { Text("Add activity") }
                    activities.forEach { plan ->
                        TextButton(onClick = { activities = activities - plan }) {
                            Text("${plan.request.profile.label} · ${plan.request.variant} · " +
                                "${plan.stop?.place?.name ?: "All destinations"} · Remove")
                        }
                    }
                    val occasion = OccasionPicker()
                    FilterChip(laundry, { laundry = !laundry }, { Text("Laundry available") })
                    Text("The checklist uses current cached forecasts where they cover your dates. Dates beyond that window use planning assumptions.")
                    if (stops.isEmpty()) Text("Add at least one destination to generate a checklist.",
                        style = MaterialTheme.typography.bodySmall)
                    else if (profiles.none { it.id in selected }) Text("Select at least one traveler.",
                        style = MaterialTheme.typography.bodySmall)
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
                                            PackingTraveler(it, places.prefs.getInt(temperatureSensitivityKey(it.id), 0), wardrobe.items(it.id), places.prefs.personalStyle(it.id) + occasion)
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
                if (current == null && status.isNotEmpty()) Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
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
