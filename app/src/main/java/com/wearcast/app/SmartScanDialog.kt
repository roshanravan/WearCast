package com.wearcast.app

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun SmartScanDialog(catalog: ClothingCatalog, onDrafts: (List<WardrobeDraft>, String) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var kind by rememberSaveable { mutableStateOf(ScanKind.LABEL) }
    var language by rememberSaveable { mutableStateOf(WardrobeOcrLanguage.ENGLISH) }
    var cameraPath by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var finished by remember { mutableStateOf(0) }
    var selectedCount by remember { mutableStateOf(0) }
    fun providerUri(file: File) = FileProvider.getUriForFile(context, context.packageName + ".wardrobe.capture", file)
    fun scan(uris: List<Uri>, cleanup: File? = null) {
        if (uris.isEmpty() || busy) { cleanup?.delete(); return }
        if (uris.size > 8) {
            status = "Choose up to eight images per scan. Your selection was not processed."
            cleanup?.delete()
            return
        }
        val mode = kind
        val scanLanguage = language
        busy = true
        finished = 0
        selectedCount = uris.size
        status = "Reading $selectedCount selected images on this device…"
        scope.launch {
            try {
                val (drafts, failed) = withContext(Dispatchers.IO) {
                    var unreadable = 0
                    val results = mutableListOf<WardrobeDraft>()
                    for ((index, uri) in uris.withIndex()) {
                        ensureActive()
                        try {
                            val bytes = normalizedWardrobePhoto(context, uri)
                            val bitmap = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
                            try {
                                val code = if (mode == ScanKind.LABEL) scanWardrobeIdentifier(bitmap) else null
                                val recognized = scanTextDrafts(
                                    readWardrobeImageText(context, bitmap, scanLanguage), mode, catalog, code
                                )
                                if (recognized.isEmpty()) unreadable++ else results.addAll(recognized)
                            } finally { bitmap.recycle() }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            unreadable++
                        } catch (_: LinkageError) {
                            unreadable++
                        }
                        withContext(Dispatchers.Main) { finished = index + 1 }
                    }
                    results to unreadable
                }
                if (drafts.isEmpty()) status = "No clothing details were recognized. Try cropping the image or enter them manually."
                else {
                    val note = if (failed == 0) "" else "$failed images yielded no suggestions."
                    onDrafts(drafts, note)
                    onClose()
                }
            } finally {
                busy = false
                cleanup?.delete()
            }
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(8)) { scan(it) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        val file = cameraPath?.let(::File)
        cameraPath = null
        if (file != null && captured) scan(listOf(providerUri(file)), file) else file?.delete()
    }
    AlertDialog(onDismissRequest = { if (!busy) onClose() }, title = { Text("SmartScan") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Process images on this device and review the suggestions before saving.")
                Text("Scan type", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScanKind.entries.forEach { option ->
                        FilterChip(kind == option, { kind = option }, { Text(option.label) }, enabled = !busy)
                    }
                }
                Text(if (kind == ScanKind.LABEL) "Frame the label straight on and keep the text in focus."
                    else "Crop to the clothing lines and leave payment details out of the image.",
                    style = MaterialTheme.typography.bodySmall)
                Text("Text language", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WardrobeOcrLanguage.entries.forEach { option ->
                        FilterChip(language == option, { language = option }, { Text(option.label) }, enabled = !busy)
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = !busy, onClick = {
                        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text("Choose up to 8 images") }
                    OutlinedButton(enabled = !busy, onClick = {
                        try {
                            val file = newWardrobeCapture(context)
                            cameraPath = file.absolutePath
                            camera.launch(providerUri(file))
                        } catch (_: Exception) {
                            cameraPath?.let { File(it).delete() }
                            cameraPath = null
                            status = "Camera unavailable. Choose an existing photo."
                        }
                    }) {
                        WearIcon(R.drawable.wc_camera, size = 18, tint = LocalContentColor.current)
                        Text("Take photo", Modifier.padding(start = 8.dp))
                    }
                }
                if (status.isNotBlank()) Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                if (busy && selectedCount > 0) {
                    Text("$finished of $selectedCount images processed", style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(progress = { finished.toFloat() / selectedCount })
                }
            }
        }, confirmButton = { TextButton(onClick = onClose) { Text(if (busy) "Cancel" else "Close") } })
}
