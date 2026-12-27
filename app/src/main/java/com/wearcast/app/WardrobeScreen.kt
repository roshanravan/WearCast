package com.wearcast.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.SharedPreferences
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class WardrobeArea(val label: String) {
    GARMENTS("Garments"), OUTFITS("Saved outfits"), PROFILES("Profiles"), BACKUP("Backup")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WardrobeScreen(store: WardrobeStore, catalog: ClothingCatalog, profileId: String, prefs: SharedPreferences,
    area: WardrobeArea, onArea: (WardrobeArea) -> Unit,
    onProfile: (String) -> Unit, onProfileDeleted: (String) -> Unit, onChanged: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var savedOutfits by remember { mutableStateOf(emptyList<SavedWardrobeOutfit>()) }
    var outfitName by remember { mutableStateOf("") }
    var outfitItems by remember { mutableStateOf(emptySet<String>()) }
    var pickingOutfit by remember { mutableStateOf(false) }
    var editingOutfit by remember { mutableStateOf<String?>(null) }
    var deletingProfile by remember { mutableStateOf(false) }
    var photosFor by remember { mutableStateOf<WardrobeItem?>(null) }
    var removingOutfit by remember { mutableStateOf<SavedWardrobeOutfit?>(null) }
    var profiles by remember { mutableStateOf(emptyList<WardrobeProfile>()) }
    var items by remember { mutableStateOf(emptyList<WardrobeItem>()) }
    var message by remember { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var favoriteOnly by rememberSaveable { mutableStateOf(false) }
    var alphabetical by rememberSaveable { mutableStateOf(false) }
    var availabilityFilter by rememberSaveable { mutableStateOf<GarmentAvailability?>(null) }
    var showAvailability by remember { mutableStateOf(false) }
    var categoryFilter by rememberSaveable { mutableStateOf<ClothingCategory?>(null) }
    var showCategories by remember { mutableStateOf(false) }
    var preferGrid by rememberSaveable { mutableStateOf(true) }
    var addingProfile by remember { mutableStateOf(false) }
    var profileName by remember { mutableStateOf("") }
    var addingTemplate by remember { mutableStateOf(false) }
    var templateSearch by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf<WardrobeItem?>(null) }
    var deleting by remember { mutableStateOf<WardrobeItem?>(null) }
    var duplicateAccepted by remember { mutableStateOf(false) }
    var describing by remember { mutableStateOf(false) }
    var smartScan by remember { mutableStateOf(false) }
    var productImport by remember { mutableStateOf(false) }
    var descriptionInput by remember { mutableStateOf("") }
    var proposed by remember { mutableStateOf(emptyList<WardrobeDraft>()) }
    var openProposal by remember { mutableStateOf<WardrobeDraft?>(null) }
    var includeBackupPhotos by rememberSaveable { mutableStateOf(false) }
    var includeBackupSettings by rememberSaveable { mutableStateOf(false) }
    var restoreBackupSettings by rememberSaveable { mutableStateOf(false) }

    suspend fun reload() {
        val snapshot = withContext(Dispatchers.IO) { Triple(store.profiles(), store.items(profileId), store.outfits(profileId)) }
        profiles = snapshot.first
        items = snapshot.second
        savedOutfits = snapshot.third
    }

    fun change(onSaved: () -> Unit = {}, action: () -> String) {
        scope.launch {
            try {
                message = withContext(Dispatchers.IO) { action() }
                onSaved()
                reload()
                onChanged()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                message = "Could not complete this wardrobe operation. Check the file or try again."
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(profileId) {
        draft = null
        deleting = null
        photosFor = null
        proposed = emptyList()
        openProposal = null
        items = emptyList()
        savedOutfits = emptyList()
        pickingOutfit = false
        deletingProfile = false
        removingOutfit = null
        reload()
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) change {
            val settings = if (includeBackupSettings) WardrobeProfileSettings(
                prefs.getInt(temperatureSensitivityKey(profileId), 0),
                prefs.getBoolean("personalizeWardrobe.$profileId", false),
                PlannerPreferences(context, profileId).read(), prefs.getString("style1.$profileId", null)
            ) else null
            val backup = store.export(profileId, includePhotos = includeBackupPhotos, settings = settings)
            requireNotNull(context.contentResolver.openOutputStream(uri)).bufferedWriter().use { it.write(backup) }
            "Wardrobe inventory exported."
        }
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) change {
            val csv = store.exportCsv(profileId)
            requireNotNull(context.contentResolver.openOutputStream(uri)).bufferedWriter().use { it.write(csv) }
            "Wardrobe inventory exported as CSV."
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) change {
            val bytes = requireNotNull(context.contentResolver.openInputStream(uri)).use {
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val size = it.read(buffer)
                    if (size < 0) break
                    require(output.size() + size <= WardrobeStore.MAX_BACKUP_CHARS)
                    output.write(buffer, 0, size)
                }
                output.toByteArray()
            }
            var appliedSettings = false
            val count = store.restore(profileId, bytes.decodeToString()) { settings ->
                if (restoreBackupSettings) {
                    val planner = PlannerPreferences(context, profileId)
                    settings.planner?.let(planner::save) ?: planner.clear()
                    prefs.edit().putInt(temperatureSensitivityKey(profileId), settings.sensitivity)
                        .also { editor -> settings.style?.let { editor.putString("style1.$profileId", it) } }
                        .putBoolean("personalizeWardrobe.$profileId", settings.personalized).apply()
                    appliedSettings = true
                }
            }
            if (appliedSettings) "Imported $count items and applied the backup’s profile settings."
            else "Imported $count items."
        }
    }

    profiles.firstOrNull { it.id == profileId }?.let { active ->
        Text("Profile · ${active.name}", style = MaterialTheme.typography.labelLarge)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WardrobeArea.entries.forEach { option ->
            FilterChip(area == option, { onArea(option) }, { Text(option.label) })
        }
    }
    if (message.isNotBlank()) Text(message)
    if (area == WardrobeArea.PROFILES) {
        Text("Local profiles", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            profiles.forEach { profile ->
                FilterChip(profile.id == profileId, { onProfile(profile.id) }, { Text(profile.name) })
            }
        }
        Button(onClick = { profileName = ""; addingProfile = true }) { Text("Add local profile") }
        if (profileId != WardrobeStore.DEFAULT_PROFILE) TextButton(onClick = { deletingProfile = true }) {
            Text("Delete this profile", color = MaterialTheme.colorScheme.error)
        }
    }
    if (area == WardrobeArea.GARMENTS) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { smartScan = true }) {
            WearIcon(R.drawable.wc_camera, size = 18, tint = LocalContentColor.current)
            Text("SmartScan", Modifier.padding(start = 8.dp))
        }
        Button(onClick = { addingTemplate = true; templateSearch = "" }) {
            WearIcon(R.drawable.wc_add, size = 18, tint = LocalContentColor.current)
            Text("Quick Add", Modifier.padding(start = 8.dp))
        }
    }
    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Search wardrobe") },
        placeholder = { Text("Name, brand or product code") }, singleLine = true)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(favoriteOnly, { favoriteOnly = !favoriteOnly }, { Text("Favorites only") })
        FilterChip(alphabetical, { alphabetical = !alphabetical },
            { Text(if (alphabetical) "Sort by name" else "Sort favorites first") })
        Box {
            TextButton(onClick = { showAvailability = true }) {
                Text(availabilityFilter?.name?.lowercase()?.replaceFirstChar(Char::uppercase) ?: "All availability")
            }
            DropdownMenu(expanded = showAvailability, onDismissRequest = { showAvailability = false }) {
                (listOf(null) + GarmentAvailability.entries).forEach { option ->
                    DropdownMenuItem(text = { Text(option?.name?.lowercase()?.replaceFirstChar(Char::uppercase)
                        ?: "All availability") }, onClick = {
                        availabilityFilter = option
                        showAvailability = false
                    })
                }
            }
        }
        Box {
            TextButton(onClick = { showCategories = true }) { Text(categoryFilter?.displayName() ?: "All categories") }
            DropdownMenu(expanded = showCategories, onDismissRequest = { showCategories = false }) {
                (listOf(null) + ClothingCategory.entries).forEach { option ->
                    DropdownMenuItem(text = { Text(option?.displayName() ?: "All categories") }, onClick = {
                        categoryFilter = option
                        showCategories = false
                    })
                }
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = {
            draft = WardrobeItem(profileId = profileId, name = "New garment", category = ClothingCategory.BASE,
                fields = mapOf("name_source" to "user", "category_source" to "user"))
            duplicateAccepted = false
        }) { Text("Manual entry") }
    }
    TextButton(onClick = { describing = true }) { Text("Describe several garments") }
    CloudWardrobeEntry { drafts ->
        val available = (40 - proposed.size).coerceAtLeast(0)
        proposed = proposed + drafts.take(available)
        if (drafts.size > available) message = "Review the current queue before adding more suggestions."
    }
    TextButton(onClick = { productImport = true }) { Text("Import manufacturer page") }
    if (smartScan) SmartScanDialog(catalog, onDrafts = { drafts, note ->
        val shown = drafts.take((40 - proposed.size).coerceAtLeast(0))
        proposed = proposed + shown
        message = listOf("${shown.size} new suggestions ready.", note,
            if (shown.size < drafts.size) "Review the current queue before scanning more items." else "")
            .filter(String::isNotBlank).joinToString(" ")
    }, onClose = { smartScan = false })
    if (productImport) ProductImportDialog(catalog,
        onDraft = { draft ->
            if (proposed.size < 40) proposed = proposed + draft
            else message = "Review the current queue before adding more suggestions."
        }, onClose = { productImport = false })
    if (describing) AlertDialog(onDismissRequest = { describing = false }, title = { Text("Describe garments") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(descriptionInput, { descriptionInput = it.take(2000) },
                    label = { Text("Use commas or new lines between items") }, minLines = 3)
                WardrobeDictation { descriptionInput = listOf(descriptionInput, it).filter(String::isNotBlank).joinToString("\n").take(2000) }
            }
        }, confirmButton = {
            TextButton(enabled = descriptionInput.isNotBlank(), onClick = {
                val drafts = wardrobeDrafts(descriptionInput, catalog)
                if (drafts.size <= (40 - proposed.size).coerceAtLeast(0)) {
                    proposed = proposed + drafts
                    describing = false
                    descriptionInput = ""
                } else {
                    message = "Review the current queue before adding more suggestions. Your description is still available."
                    describing = false
                }
            }) { Text("Review suggestions") }
        }, dismissButton = { TextButton(onClick = { describing = false }) { Text("Cancel") } })
    if (proposed.isNotEmpty()) Text("Review suggestions (${proposed.size})", style = MaterialTheme.typography.titleMedium)
    val reviewMatches = remember(proposed) { proposed.indices.map { wardrobeReviewMatches(proposed, it) } }
    proposed.forEachIndexed { index, suggestion ->
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${index + 1}. ${suggestion.name}", style = MaterialTheme.typography.titleMedium)
                Text("${garmentSourceLabel(suggestion.fields["name_source"])} · Quantity ${suggestion.quantity}",
                    style = MaterialTheme.typography.bodySmall)
                if (suggestion.ambiguousFields.isNotEmpty()) {
                    Text("Conflicting label values left blank: ${suggestion.ambiguousFields.joinToString()}.",
                        style = MaterialTheme.typography.bodySmall)
                }
                val matches = reviewMatches[index]
                if (matches.isNotEmpty()) {
                    val peers = matches.joinToString { (it.index + 1).toString() }
                    val differences = matches.flatMap(WardrobeReviewMatch::differences).distinct()
                    val details = if (differences.isEmpty()) "" else " Different ${differences.joinToString()}."
                    Text("Possible match with suggestion ${if (matches.size == 1) "" else "numbers "}$peers.$details",
                        style = MaterialTheme.typography.bodySmall)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        openProposal = suggestion
                        draft = WardrobeItem(profileId = profileId, catalogId = suggestion.template?.id,
                            name = suggestion.name, category = suggestion.proposedCategory(),
                            quantity = suggestion.quantity, fields = suggestion.fields + ("category_source" to when {
                                suggestion.template != null -> "catalog"
                                suggestion.identifiedCategory() == null -> "unconfirmed"
                                else -> suggestion.fields["category_hint_source"] ?: "description"
                            }))
                        duplicateAccepted = false
                    }) { Text("Review") }
                    TextButton(onClick = { proposed = proposed.filterIndexed { current, _ -> current != index } }) { Text("Reject") }
                }
            }
        }
    }
    if (items.isEmpty()) Text("Add clothing from the catalog or enter your own.")
    val filtered = remember(items, query, favoriteOnly, availabilityFilter, categoryFilter, alphabetical) {
        val search = query.trim()
        val productCode = canonicalProductCode(search)
        val matching = items.filter { item ->
            val matchesProductCode = productCode != null && item.fields["barcode"]?.let(::canonicalProductCode) == productCode
            (!favoriteOnly || item.favorite) && (availabilityFilter == null || item.availability == availabilityFilter) &&
                (categoryFilter == null || item.category == categoryFilter) &&
                (matchesProductCode ||
                    sequenceOf(item.name, item.category.displayName(), item.fields["brand"], item.fields["material"],
                        item.fields["color"], item.fields["subcategory"], item.fields["model"]).filterNotNull()
                        .any { it.contains(search, ignoreCase = true) })
        }
        if (alphabetical) matching.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }) else matching
    }
    if (items.isNotEmpty() && filtered.isEmpty()) Text("No wardrobe items match these filters.")
    if (filtered.isNotEmpty()) BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gridFits = maxWidth >= 470.dp && LocalDensity.current.fontScale <= 1.25f
        val columns = if (gridFits && preferGrid) 2 else 1
        val matchedIcons = remember(catalog) { catalog.items.associate { it.id to it.icon() } }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (gridFits) FilterChip(preferGrid, { preferGrid = !preferGrid }, { Text("Two-column layout") })
            filtered.chunked(columns).forEach { group ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.forEach { item ->
                        Surface(Modifier.weight(1f), shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer) {
                                        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                                            WearIcon(matchedIcons[item.catalogId] ?: item.category.icon(), size = 30,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(item.name, style = MaterialTheme.typography.titleMedium)
                                        val availability = when (item.availability) {
                                            GarmentAvailability.READY -> "Ready"
                                            GarmentAvailability.LAUNDRY -> "In laundry"
                                            GarmentAvailability.UNAVAILABLE -> "Unavailable"
                                        }
                                        Text("${item.category.displayName()} · $availability · Quantity ${item.quantity}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (item.favorite) WearIcon(R.drawable.wc_star, "Favorite", size = 18,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                FlowRow {
                                    TextButton(onClick = { draft = item; duplicateAccepted = false }) { Text("Edit") }
                                    TextButton(onClick = { photosFor = item }) { Text("Photos") }
                                    TextButton(onClick = { deleting = item }) { Text("Delete") }
                                }
                            }
                        }
                    }
                    if (group.size < columns) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    }
    if (area == WardrobeArea.OUTFITS) {
    Text("Saved outfits", style = MaterialTheme.typography.titleMedium)
    Button(enabled = items.isNotEmpty(), onClick = {
        editingOutfit = null
        outfitName = ""
        outfitItems = emptySet()
        pickingOutfit = true
    }) { Text("Create outfit") }
    if (savedOutfits.isEmpty()) Text("Save a combination of garments to use it again.")
    val itemsById = remember(items) { items.associateBy { it.id } }
    savedOutfits.forEach { outfit ->
        val members = outfit.itemIds.mapNotNull(itemsById::get)
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(outfit.name, style = MaterialTheme.typography.titleMedium)
                Text(members.joinToString(", ") { it.name }.ifBlank { "No garments remain." })
                val unavailable = members.filter { it.availability != GarmentAvailability.READY }
                if (unavailable.isNotEmpty()) Text("Not ready: ${unavailable.joinToString(", ") { it.name }}",
                    style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = items.isNotEmpty(), onClick = {
                        editingOutfit = outfit.id
                        outfitName = outfit.name
                        outfitItems = members.map(WardrobeItem::id).toSet()
                        pickingOutfit = true
                    }) { Text("Edit outfit") }
                    TextButton(onClick = { removingOutfit = outfit }) { Text("Remove outfit") }
                }
            }
        }
    }
    }
    if (pickingOutfit) AlertDialog(onDismissRequest = { pickingOutfit = false },
        title = { Text(if (editingOutfit == null) "New outfit" else "Edit outfit") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(outfitName, { outfitName = it.take(100) }, label = { Text("Outfit name") })
                items.forEach { item ->
                    FilterChip(item.id in outfitItems, {
                        outfitItems = if (item.id in outfitItems) outfitItems - item.id else outfitItems + item.id
                    }, { Text(item.name) })
                }
            }
        }, confirmButton = {
            TextButton(enabled = outfitName.isNotBlank() && outfitItems.isNotEmpty(), onClick = {
                val name = outfitName
                val members = outfitItems
                val outfitId = editingOutfit
                pickingOutfit = false
                change { store.saveOutfit(profileId, name, members, outfitId); "Outfit saved." }
            }) { Text("Save outfit") }
        }, dismissButton = { TextButton(onClick = { pickingOutfit = false }) { Text("Cancel") } })
    removingOutfit?.let { outfit ->
        AlertDialog(onDismissRequest = { removingOutfit = null }, title = { Text("Remove ${outfit.name}?") },
            text = { Text("The garments stay in your wardrobe.") },
            confirmButton = { TextButton(onClick = {
                removingOutfit = null
                change { store.deleteOutfit(profileId, outfit.id); "Outfit removed." }
            }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { removingOutfit = null }) { Text("Cancel") } })
    }
    if (deletingProfile) AlertDialog(onDismissRequest = { deletingProfile = false }, title = { Text("Delete local profile?") },
        text = { Text("This permanently removes this profile�s wardrobe and saved outfits.") },
        confirmButton = { TextButton(onClick = {
            deletingProfile = false
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { store.deleteProfile(profileId) }
                    onProfileDeleted(profileId)
                    onProfile(WardrobeStore.DEFAULT_PROFILE)
                    onChanged()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    message = "Could not remove the profile."
                }
            }
        }) { Text("Delete profile") } },
        dismissButton = { TextButton(onClick = { deletingProfile = false }) { Text("Cancel") } })

    if (area == WardrobeArea.BACKUP) {
    Text("Inventory files", style = MaterialTheme.typography.titleMedium)
    Text("JSON files contain the selected profile’s garments and outfits. Include photos only when saving to a destination you trust.")
    FilterChip(includeBackupPhotos, { includeBackupPhotos = !includeBackupPhotos }, { Text("Include photos in export") })
    FilterChip(includeBackupSettings, { includeBackupSettings = !includeBackupSettings },
        { Text("Include profile settings in export") })
    FilterChip(restoreBackupSettings, { restoreBackupSettings = !restoreBackupSettings },
        { Text("Apply profile settings on import") })
    Row {
        TextButton(onClick = { export.launch("WearCast-wardrobe.json") }) { Text("Export JSON") }
        TextButton(onClick = { import.launch(arrayOf("application/json", "text/plain")) }) { Text("Import JSON") }
    }
    TextButton(onClick = { exportCsv.launch("WearCast-inventory.csv") }) { Text("Export inventory CSV") }
    }

    if (addingProfile) AlertDialog(onDismissRequest = { addingProfile = false },
        title = { Text("New local profile") },
        text = { OutlinedTextField(profileName, { profileName = it.take(60) }, label = { Text("Name or nickname") }) },
        confirmButton = {
            TextButton(enabled = profileName.isNotBlank(), onClick = {
                val name = profileName
                addingProfile = false
                change { store.addProfile(name); "Profile created." }
            }) { Text("Create") }
        })

    if (addingTemplate) AlertDialog(onDismissRequest = { addingTemplate = false },
        title = { Text("Quick Add from catalog") },
        text = {
            Column {
                OutlinedTextField(templateSearch, { templateSearch = it }, label = { Text("Search templates") })
                val results = catalog.items.filter { it.name.contains(templateSearch.trim(), ignoreCase = true) || it.refinement.family.replace('_', ' ').replace(':', ' ').contains(templateSearch.trim(), true) || it.style?.aliases?.any { alias -> alias.contains(templateSearch.trim(), true) } == true }
                results.take(5).forEach { template ->
                    TextButton(onClick = {
                        draft = WardrobeItem(profileId = profileId, catalogId = template.id, name = template.clothingLabel(prefs.personalStyle(profileId).clothingPresentation()),
                            category = template.category, fields = mapOf("name_source" to "catalog", "category_source" to "catalog"))
                        addingTemplate = false
                        duplicateAccepted = false
                    }) { Text(template.clothingLabel(prefs.personalStyle(profileId).clothingPresentation())) }
                }
                if (results.isEmpty()) Text("No matching templates.")
                if (results.size > 5) Text("Refine your search to see more results.")
            }
        },
        confirmButton = { TextButton(onClick = { addingTemplate = false }) { Text("Close") } })

    draft?.let { item ->
        WardrobeEditor(item, catalog, duplicateAccepted,
            onDismiss = { draft = null; openProposal = null },
            onSave = { edited ->
                val productCode = edited.fields["barcode"]?.let(::canonicalProductCode)
                val duplicate = items.any { existing -> existing.id != edited.id &&
                    ((edited.catalogId != null && edited.catalogId == existing.catalogId) ||
                        (productCode != null && existing.fields["barcode"]?.let(::canonicalProductCode) == productCode) ||
                        edited.category == existing.category && edited.name.equals(existing.name, ignoreCase = true)) }
                if (duplicate && !duplicateAccepted) duplicateAccepted = true
                else {
                    val reviewed = openProposal
                    draft = null
                    openProposal = null
                    change(onSaved = {
                        if (reviewed != null) proposed = proposed.filter { it !== reviewed }
                    }) { store.save(edited); "Garment saved." }
                }
            })
    }

    photosFor?.let { item ->
        WardrobePhotosDialog(item, store, onClose = { photosFor = null }) { details ->
            photosFor = null
            draft = item.copy(fields = item.fields + details)
            duplicateAccepted = false
        }
    }
    deleting?.let { item ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete garment?") },
            text = { Text("${item.name} will be permanently removed from this wardrobe.") },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    change { store.delete(item.profileId, item.id); "Garment deleted." }
                }) { Text("Delete") }
            }, dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } })
    }
}

@Composable
private fun WardrobeEditor(item: WardrobeItem, catalog: ClothingCatalog, duplicate: Boolean, onDismiss: () -> Unit,
    onSave: (WardrobeItem) -> Unit) {
    var name by remember(item.id) { mutableStateOf(item.name) }
    var description by remember(item.id) { mutableStateOf(item.fields["description"].orEmpty()) }
    var category by remember(item.id) { mutableStateOf(item.category) }
    var quantity by remember(item.id) { mutableStateOf(item.quantity.toString()) }
    var favorite by remember(item.id) { mutableStateOf(item.favorite) }
    var availability by remember(item.id) { mutableStateOf(item.availability) }
    var categoryMenu by remember { mutableStateOf(false) }
    var availabilityMenu by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(setOf<String>()) }
    val context = LocalContext.current
    var lookupMessage by remember { mutableStateOf("") }
    var specs by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf(emptyList<WardrobeDraft>()) }
    var review by remember { mutableStateOf<WardrobeDraft?>(null) }
    var imported by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var acceptedSources by remember { mutableStateOf(emptyMap<String, String>()) }
    var acceptedCategory by remember { mutableStateOf<String?>(null) }
    var acceptedNameSource by remember { mutableStateOf<String?>(null) }
    var categoryConfirmed by remember { mutableStateOf(item.fields["category_source"] != "unconfirmed") }
    var attributes by remember(item.id) { mutableStateOf(item.fields) }
    val count = quantity.toIntOrNull()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
      Surface(Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp - 56).coerceAtLeast(180).dp)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("Garment details", style = MaterialTheme.typography.headlineSmall)
              TextButton(onClick = onDismiss) { Text("Cancel") }
          }
          Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it.take(120); acceptedNameSource = "user" }, modifier = Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true)
            item.catalogId?.let { id -> runCatching { catalog.item(id) }.getOrNull() }?.let { template ->
                if (template.refinement.family.isNotBlank()) Text("Catalog family · ${template.refinement.family.replace(':', ' ').replace('_', ' ')}", style = MaterialTheme.typography.bodySmall)
                template.refinement.guidance.forEach { Text(it.trim(), style = MaterialTheme.typography.bodySmall) }
                template.style?.possibleMaterials?.takeIf { it.isNotEmpty() }?.let { Text("Possible materials · ${it.joinToString()}. Check the actual label.", style = MaterialTheme.typography.bodySmall) }
            }
            item.fields["source_url"]?.let { source ->
                Text("Published source · ${item.fields["source_date"].orEmpty()}", style = MaterialTheme.typography.bodySmall)
                Text(source, style = MaterialTheme.typography.bodySmall)
            }
            OutlinedTextField(description, { description = it.take(500) }, modifier = Modifier.fillMaxWidth(), label = { Text("Notes") }, maxLines = 2)
            OutlinedTextField(quantity, { quantity = it.filter(Char::isDigit).take(2) }, modifier = Modifier.fillMaxWidth(), label = { Text("Quantity") }, singleLine = true)
            androidx.compose.foundation.layout.Box {
                TextButton(onClick = { categoryMenu = true }, enabled = item.catalogId == null) { Text(if (categoryConfirmed) category.displayName() else "Choose garment category") }
                androidx.compose.material3.DropdownMenu(categoryMenu, { categoryMenu = false }) {
                    ClothingCategory.entries.forEach { choice ->
                        androidx.compose.material3.DropdownMenuItem(text = { Text(choice.displayName()) }, onClick = {
                            category = choice
                            acceptedCategory = "user"
                            categoryConfirmed = true
                            categoryMenu = false
                        })
                    }
                }
            }
            androidx.compose.foundation.layout.Box {
                TextButton(onClick = { availabilityMenu = true }) { Text(availability.name.lowercase().replaceFirstChar(Char::uppercase)) }
                androidx.compose.material3.DropdownMenu(availabilityMenu, { availabilityMenu = false }) {
                    GarmentAvailability.entries.forEach { choice ->
                        androidx.compose.material3.DropdownMenuItem(text = { Text(choice.name.lowercase().replaceFirstChar(Char::uppercase)) }, onClick = {
                            availability = choice
                            availabilityMenu = false
                        })
                    }
                }
            }
            FilterChip(favorite, { favorite = !favorite }, { Text("Favorite") })
            Text("Garment identification", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(specs, { specs = it.take(4000) }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Paste specifications (optional)") }, minLines = 2, maxLines = 5)
            Button(onClick = {
                val proposed = describeGarment(name, specs)
                review = WardrobeDraft(name, 1, null, proposed)
            }) { Text("AutoFill from text") }
            OutlinedButton(onClick = { imported = true }) { Text("Research product / import URL") }
            OutlinedButton(enabled = name.isNotBlank(), onClick = {
                val intent = android.content.Intent(android.content.Intent.ACTION_WEB_SEARCH)
                    .putExtra(android.app.SearchManager.QUERY, name.trim())
                lookupMessage = if (runCatching { context.startActivity(intent) }.isSuccess) ""
                    else "No web search app is available. Search in your browser and paste the product URL."
            }) { Text("Search product name externally") }
            if (lookupMessage.isNotBlank()) Text(lookupMessage, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { scanning = true }) { Text("Scan label or barcode") }
            CloudWardrobeEntry(initialDescription = name) { candidates -> suggestions = candidates }
            if (suggestions.isNotEmpty()) {
                var reportAiOutput by remember { mutableStateOf(false) }
                val hasAiSuggestions = suggestions.any { candidate ->
                    candidate.fields.values.any { it in setOf("ai_visual", "openrouter_visual", "ai_text") }
                }
                Text("Choose the intended garment", style = MaterialTheme.typography.titleMedium)
                suggestions.forEach { candidate ->
                    OutlinedButton(onClick = { review = candidate; suggestions = emptyList() }) { Text(candidate.name) }
                }
                if (hasAiSuggestions) {
                    TextButton(onClick = { reportAiOutput = true }) { Text("Report AI output") }
                }
                if (reportAiOutput) ReportAiOutputDialog("Wardrobe AI garment suggestions") { reportAiOutput = false }
            }

            val sections = listOf(
                "General" to listOf("brand", "model", "subcategory", "size"),
                "Appearance" to listOf("color", "pattern", "fit", "sleeve", "hem", "collar", "closure"),
                "Materials and construction" to listOf("material", "construction", "fabric_weight"),
                "Thermal properties" to listOf("insulation", "warmth", "season"),
                "Weather protection" to listOf("wind", "water", "uv_rating", "upf", "certification"),
                "Performance" to listOf("breathability", "moisture", "quick_drying", "reflectivity", "traction"),
                "Activities" to listOf("activities"),
                "Product identification" to listOf("style_number", "sku", "variant", "barcode"),
                "Care" to listOf("care", "delicate"),
                "Convenience (confirmed details)" to listOf("pockets", "pocket_closure", "wrinkle_resistant", "walking_friendly", "packable", "bulk")
            )
            val labels = mapOf("brand" to "Brand", "model" to "Model", "material" to "Materials", "color" to "Color",
                "pattern" to "Pattern", "size" to "Size", "season" to "Season", "activities" to "Activities",
                "subcategory" to "Subtype", "insulation" to "Insulation", "wind" to "Wind protection",
                "water" to "Water protection on label", "care" to "Care instructions", "barcode" to "Product identifier",
                "certification" to "Certification shown on label", "uv_rating" to "UV rating on label",
                "upf" to "UPF on fabric label", "breathability" to "Breathability", "moisture" to "Moisture wicking",
                "quick_drying" to "Quick drying", "reflectivity" to "Reflective features", "traction" to "Footwear traction",
                "hem" to "Hem length", "sleeve" to "Sleeve length", "collar" to "Collar", "closure" to "Closure", "construction" to "Construction",
                "fit" to "Fit", "fabric_weight" to "Fabric weight (gsm if known)", "warmth" to "Warmth description",
                "pockets" to "Pockets (yes/no)", "pocket_closure" to "Pocket closure (zipper/button)",
                "wrinkle_resistant" to "Wrinkle resistant (yes/no)", "delicate" to "Delicate handling (yes/no)",
                "walking_friendly" to "Walking friendly (yes/no)", "packable" to "Packable (yes/no)", "bulk" to "Layer bulk (bulky/light)",
                "style_number" to "Manufacturer style number", "sku" to "SKU", "variant" to "Product variant")
            sections.forEach { (section, fields) ->
                TextButton(onClick = { expanded = if (section in expanded) expanded - section else expanded + section }) {
                    Text(if (section in expanded) "− $section" else "+ $section")
                }
                if (section in expanded) fields.filter { key -> garmentFieldApplies(key, category) || attributes[key].orEmpty().isNotBlank() }
                    .forEach { key ->
                        val value = attributes[key].orEmpty()
                        val source = acceptedSources[key] ?: if (value.trim() != item.fields[key].orEmpty()) "user" else item.fields["${key}_source"]
                        OutlinedTextField(value, {
                            attributes = (attributes - "${key}_source_url" - "${key}_source_date") + (key to it.take(500))
                            acceptedSources = acceptedSources + (key to "user")
                        }, modifier = Modifier.fillMaxWidth(), label = { Text(labels[key] ?: key) },
                            supportingText = if (value.isBlank()) null else ({ Text(garmentEvidenceLabel(source, attributes["${key}_source_url"] ?: attributes["source_url"], attributes["${key}_source_date"] ?: attributes["source_date"])) }))
                    }
            }
            attributes["source_url"]?.let { Text("Product source: $it", style = MaterialTheme.typography.bodySmall) }
            if (duplicate) Text("A similar item already exists. Save again to keep both.")
          }
          Button(enabled = categoryConfirmed && name.isNotBlank() && count != null && count in 1..99,
              modifier = Modifier.fillMaxWidth(), onClick = {
            val fields = attributes.toMutableMap()
            fields["description"] = description
            (garmentPropertyKeys + "description").forEach { key ->
                val value = fields[key]?.trim().orEmpty()
                when {
                    value.isEmpty() -> {
                        fields.remove(key)
                        fields.remove("${key}_source")
                        fields.remove("${key}_source_url")
                        fields.remove("${key}_source_date")
                    }
                    value != item.fields[key] || key in acceptedSources -> {
                        fields[key] = value
                        fields["${key}_source"] = acceptedSources[key] ?: "user"
                        if (fields["${key}_source"] != "product_page") {
                            fields.remove("${key}_source_url")
                            fields.remove("${key}_source_date")
                        }
                    }
                }
            }
            if (name.trim() != item.name || acceptedNameSource != null) fields["name_source"] = acceptedNameSource ?: "user"
            if (category != item.category || acceptedCategory != null) fields["category_source"] = acceptedCategory ?: "user"
            onSave(item.copy(name = name.trim(), category = category, quantity = requireNotNull(count),
                favorite = favorite, availability = availability, fields = fields))
              }) { Text("Save") }
        }
      }
    }

    if (imported) ProductImportDialog(catalog, onDraft = { review = it }, onClose = { imported = false }, initialName = name)
    if (scanning) SmartScanDialog(catalog, onDrafts = { candidates, _ -> suggestions = candidates }, onClose = { scanning = false })
    review?.let { proposal ->
        val proposedFields = proposal.fields.filterKeys { it in garmentPropertyKeys && it != "category_hint" }
        val proposedCategory = proposal.template?.category ?: classifyGarmentName(proposal.name)
            ?: proposal.fields["category_hint"]?.let { hint -> ClothingCategory.entries.firstOrNull { it.name == hint } }
        var selected by remember(proposal) { mutableStateOf(proposedFields.keys.filter { attributes[it].isNullOrBlank() }.toSet()) }
        var useCategory by remember(proposal) { mutableStateOf(false) }
        var useName by remember(proposal) { mutableStateOf(name.isBlank() || name == "New garment") }
        AlertDialog(onDismissRequest = { review = null }, title = { Text("Review suggested properties") }, text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Review each field. Existing values are initially excluded. Estimates are not verified specifications.")
                if (proposal.name != name) {
                    FilterChip(useName, { useName = !useName }, { Text("Name: ${proposal.name}") })
                }
                if (proposedCategory != null && item.catalogId == null) {
                    FilterChip(useCategory, { useCategory = !useCategory }, { Text("Category: ${proposedCategory.displayName()}") })
                }
                if (proposedFields.isEmpty()) Text("No explicit properties found. Try a pasted specification or product URL.")
                proposedFields.forEach { (key, value) ->
                    FilterChip(key in selected, { selected = if (key in selected) selected - key else selected + key },
                        { Text("${key.replace('_', ' ')}: $value") })
                    Text(garmentEvidenceLabel(proposal.fields["${key}_source"], proposal.fields["source_url"], proposal.fields["source_date"]), style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { selected = proposedFields.keys; useCategory = proposedCategory != null && item.catalogId == null; useName = true }) { Text("Select all") }
            }
        }, confirmButton = {
            TextButton(onClick = {
                // Preserve older field-specific source evidence before changing the shared legacy URL.
                if (proposal.fields["source_url"] != null) {
                    garmentPropertyKeys.filter { attributes["${it}_source"] == "product_page" }.forEach { key ->
                        attributes["source_url"]?.let { if (attributes["${key}_source_url"] == null) attributes = attributes + ("${key}_source_url" to it) }
                        attributes["source_date"]?.let { if (attributes["${key}_source_date"] == null) attributes = attributes + ("${key}_source_date" to it) }
                    }
                }
                selected.forEach { key ->
                    attributes = attributes + (key to proposedFields.getValue(key))
                    acceptedSources = acceptedSources + (key to (proposal.fields["${key}_source"] ?: "description"))
                    attributes = attributes - "${key}_source_url" - "${key}_source_date"
                    if (proposal.fields["${key}_source"] == "product_page") {
                        proposal.fields["source_url"]?.let { attributes = attributes + ("${key}_source_url" to it) }
                        proposal.fields["source_date"]?.let { attributes = attributes + ("${key}_source_date" to it) }
                    }
                }
                if (useName) {
                    name = proposal.name.take(120)
                    acceptedNameSource = proposal.fields["name_source"] ?: "description"
                }
                if ((selected.isNotEmpty() || useName) && proposal.fields["source_url"] != null) {
                    attributes = attributes + proposal.fields.filterKeys { it in setOf("source_url", "source_date") }
                }
                if (useCategory && proposedCategory != null && item.catalogId == null) {
                    category = proposedCategory
                    categoryConfirmed = true
                    acceptedCategory = proposal.fields["category_hint_source"] ?: "description"
                }
                review = null
            }) { Text("Apply selected") }
        }, dismissButton = { TextButton(onClick = { review = null }) { Text("Reject") } })
    }
}

private fun garmentSourceLabel(source: String?): String = when (source) {
    "user" -> "User entered"
    "description" -> "Text suggestion"
    "ai_text" -> "AI text suggestion"
    "pasted_specification" -> "Pasted specification"
    "photo_barcode" -> "Scanned from photo"
    "label_ocr" -> "Clothing label OCR"
    "receipt_ocr" -> "Receipt OCR"
    "product_page" -> "Published product page"
    "catalog" -> "WearCast catalog"
    "openrouter_visual", "ai_visual" -> "AI photo suggestion"
    else -> "Source unknown"
}

private fun ClothingCategory.displayName() = name.lowercase().replaceFirstChar(Char::uppercase)


private fun garmentEvidenceLabel(source: String?, url: String?, date: String?): String {
    val confidence = when (source) {
        "product_page" -> "Published claim; confirm exact variant"
        "user" -> "User confirmed"
        "label_ocr", "photo_barcode", "pasted_specification" -> "Source supplied; review accuracy"
        "ai_visual", "openrouter_visual", "ai_text", "description" -> "Interpretation; unverified"
        else -> "Confidence unknown"
    }
    return listOfNotNull(garmentSourceLabel(source), confidence,
        url?.takeIf { source == "product_page" }, date?.takeIf { source == "product_page" }).joinToString(" � ")
}
