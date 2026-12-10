package com.wearcast.app

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun SmartScanDialog(catalog: ClothingCatalog, onDrafts: (List<WardrobeDraft>) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var kind by rememberSaveable { mutableStateOf(ScanKind.LABEL) }
    var cameraPath by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    fun providerUri(file: File) = FileProvider.getUriForFile(context, context.packageName + ".wardrobe.capture", file)
    fun scan(uris: List<Uri>, cleanup: File? = null) {
        if (uris.isEmpty() || busy) { cleanup?.delete(); return }
        val mode = kind
        busy = true
        status = "Reading up to eight images on this device…"
        scope.launch {
            try {
                val (drafts, failed) = withContext(Dispatchers.IO) {
                    var unreadable = 0
                    val results = mutableListOf<WardrobeDraft>()
                    for (uri in uris.take(8)) {
                        ensureActive()
                        try {
                            val bytes = normalizedWardrobePhoto(context, uri)
                            val bitmap = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
                            try {
                                val code = if (mode == ScanKind.LABEL) scanWardrobeIdentifier(bitmap) else null
                                val recognized = scanTextDrafts(readWardrobeImageText(context, bitmap), mode, catalog, code)
                                if (recognized.isEmpty()) unreadable++ else results.addAll(recognized)
                            } finally { bitmap.recycle() }
                        } catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) { unreadable++ }
                        catch (_: LinkageError) { unreadable++ }
                    }
                    results.take(40) to unreadable
                }
                if (drafts.isEmpty()) status = "No clothing details were recognized. Try cropping the image or enter them manually."
                else {
                    onDrafts(drafts)
                    status = if (failed == 0) "${drafts.size} suggestions ready." else "${drafts.size} suggestions ready. $failed images yielded no suggestions."
                    onClose()
                }
            } finally {
                busy = false
                cleanup?.delete()
            }
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { scan(it) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        val file = cameraPath?.let(::File)
        cameraPath = null
        if (file != null && captured) scan(listOf(providerUri(file)), file) else file?.delete()
    }
    AlertDialog(onDismissRequest = { if (!busy) onClose() }, title = { Text("SmartScan") },
        text = {
            Column {
                Text("Read labels or find possible clothing purchases on receipts. Images are processed on this device. Review suggestions before saving.")
                Row {
                    ScanKind.entries.forEach { option ->
                        FilterChip(kind == option, { kind = option }, { Text(option.label) }, enabled = !busy)
                    }
                }
                TextButton(enabled = !busy, onClick = { gallery.launch("image/*") }) { Text("Choose images") }
                TextButton(enabled = !busy, onClick = {
                    try {
                        val file = newWardrobeCapture(context)
                        cameraPath = file.absolutePath
                        camera.launch(providerUri(file))
                    } catch (_: Exception) {
                        cameraPath?.let { File(it).delete() }
                        cameraPath = null
                        status = "Camera unavailable. Choose an existing photo."
                    }
                }) { Text("Take photo") }
                if (status.isNotBlank()) Text(status)
            }
        }, confirmButton = { TextButton(onClick = onClose) { Text(if (busy) "Cancel" else "Close") } })
}
