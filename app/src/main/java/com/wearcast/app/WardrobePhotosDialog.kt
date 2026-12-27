package com.wearcast.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun WardrobePhotosDialog(item: WardrobeItem, store: WardrobeStore, onClose: () -> Unit,
    onDetails: (Map<String, String>) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var labels by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    var kind by rememberSaveable { mutableStateOf(WardrobeStore.photoKinds.first()) }
    var menu by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var cameraFile by rememberSaveable { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var scanned by remember { mutableStateOf<String?>(null) }
    var labelDetails by remember { mutableStateOf<Map<String, String>?>(null) }
    var removeId by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    fun update(action: () -> Unit) {
        if (loading) return
        loading = true
        scope.launch {
            try {
                labels = withContext(Dispatchers.IO) {
                    action()
                    store.photoLabels(item.profileId, item.id)
                }
                message = ""
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                message = "Could not process this photo. Try a smaller JPEG or select another photo."
            } finally {
                loading = false
            }
        }
    }
    LaunchedEffect(item.id) { update {} }

    val choose = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val label = kind
            update { store.addPhoto(item.profileId, item.id, label, normalizedWardrobePhoto(context, uri)) }
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        val file = cameraFile?.let(::File)
        cameraFile = null
        if (captured && file != null) {
            val label = kind
            val uri = FileProvider.getUriForFile(context, context.packageName + ".wardrobe.capture", file)
            update {
                try {
                    store.addPhoto(item.profileId, item.id, label, normalizedWardrobePhoto(context, uri))
                } finally {
                    file.delete()
                }
            }
        } else file?.delete()
    }

    AlertDialog(onDismissRequest = onClose, title = { Text("Photos for ${item.name}") },
        confirmButton = { TextButton(onClick = onClose) { Text("Done") } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Photos stay in this app’s private storage. Inventory export includes garment details and saved outfits.")
                androidx.compose.foundation.layout.Box {
                    TextButton(onClick = { menu = true }) { Text("Photo type · $kind") }
                    DropdownMenu(menu, { menu = false }) {
                        WardrobeStore.photoKinds.forEach { label ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { kind = label; menu = false })
                        }
                    }
                }
                Row {
                    TextButton(onClick = { choose.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !loading && labels.size < 8) { Text("Choose photo") }
                    TextButton(onClick = {
                        try {
                            val file = newWardrobeCapture(context)
                            cameraFile = file.absolutePath
                            camera.launch(FileProvider.getUriForFile(context, context.packageName + ".wardrobe.capture", file))
                        } catch (_: Exception) {
                            cameraFile?.let { File(it).delete() }
                            cameraFile = null
                            message = "Camera unavailable. You can choose an existing photo."
                        }
                    }, enabled = !loading && labels.size < 8) { Text("Take photo") }
                }
                if (message.isNotBlank()) Text(message)
                labels.forEach { (id, label) ->
                    Row {
                        TextButton(enabled = !loading, onClick = {
                            scope.launch {
                                val bytes = withContext(Dispatchers.IO) { store.photo(item.profileId, id) }
                                preview = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                            }
                        }) { Text("View $label") }
                        TextButton(enabled = !loading, onClick = { removeId = id }) { Text("Remove") }
                    }
                }
                preview?.let { image ->
                    Image(image.asImageBitmap(), "Garment photo", Modifier.fillMaxWidth().heightIn(max = 270.dp))
                    TextButton(enabled = !loading, onClick = {
                        scope.launch {
                            loading = true
                            try {
                                scanned = withContext(Dispatchers.Default) { scanWardrobeIdentifier(image) }
                                message = if (scanned == null) "No readable barcode or QR code was found." else ""
                            } finally {
                                loading = false
                            }
                        }
                    }) { Text("Read barcode or QR") }
                    TextButton(enabled = !loading, onClick = {
                        loading = true
                        scope.launch {
                            try {
                                val fields = withContext(Dispatchers.IO) {
                                    scanTextDrafts(readWardrobeImageText(context, image), ScanKind.LABEL,
                                        MasterCatalog.get(context)).firstOrNull()?.fields.orEmpty()
                                }
                                val newFields = fields.filterKeys { key ->
                                    key != "name_source" && if (key.endsWith("_source")) {
                                        val field = key.removeSuffix("_source")
                                        field in fields && item.fields[field].isNullOrBlank()
                                    } else item.fields[key].isNullOrBlank()
                                }
                                if (newFields.keys.none { !it.endsWith("_source") }) {
                                    message = "No new labelled fields found. Existing details stay as entered."
                                } else labelDetails = newFields
                            } catch (cancelled: CancellationException) { throw cancelled }
                            catch (_: Exception) { message = "Could not read this photo. Try a clearer label image." }
                            catch (_: LinkageError) { message = "Offline text recognition is unavailable on this device." }
                            finally { loading = false }
                        }
                    }) { Text("Read label offline") }
                }
            }
        })
    scanned?.let { identifier ->
        AlertDialog(onDismissRequest = { scanned = null }, title = { Text("Scanned identifier") },
            text = { Text("$identifier\n\nConfirm the identifier before storing it. Product details are entered separately.") },
            confirmButton = { TextButton(onClick = { scanned = null; onDetails(mapOf("barcode" to identifier)) }) { Text("Review garment") } },
            dismissButton = { TextButton(onClick = { scanned = null }) { Text("Discard") } })
    }
    labelDetails?.let { fields ->
        AlertDialog(onDismissRequest = { labelDetails = null }, title = { Text("Review detected label fields") },
            text = { Text(fields.entries.filterNot { it.key.endsWith("_source") }.joinToString("\n") { "${it.key}: ${it.value}" }) },
            confirmButton = { TextButton(onClick = { labelDetails = null; onDetails(fields) }) { Text("Review garment") } },
            dismissButton = { TextButton(onClick = { labelDetails = null }) { Text("Discard") } })
    }
    removeId?.let { id ->
        AlertDialog(onDismissRequest = { removeId = null }, title = { Text("Remove this photo?") },
            confirmButton = {
                TextButton(onClick = {
                    removeId = null
                    preview = null
                    update { store.removePhoto(item.profileId, id) }
                }) { Text("Remove") }
            }, dismissButton = { TextButton(onClick = { removeId = null }) { Text("Cancel") } })
    }
}
