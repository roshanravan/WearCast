package com.wearcast.app

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun CloudWardrobeEntry(onDrafts: (List<WardrobeDraft>) -> Unit) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }) { Text("Optional cloud recognition") }
    if (open) CloudRecognitionDialog(onDrafts) { open = false }
}

@Composable
private fun CloudRecognitionDialog(onDrafts: (List<WardrobeDraft>) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vault = remember(context) { WardrobeCloudKey(context) }
    var keyEntry by remember { mutableStateOf("") }
    var models by remember { mutableStateOf(emptyList<String>()) }
    var selected by remember { mutableStateOf<String?>(null) }
    var image by remember { mutableStateOf<Uri?>(null) }
    var consent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        image = it
        consent = false
    }

    fun operation(action: suspend () -> Unit) {
        busy = true
        message = ""
        scope.launch {
            try { action() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: IllegalStateException) { message = failure.message ?: "Cloud recognition could not finish." }
            catch (_: Exception) { message = "Cloud recognition could not finish. Check the image, key or connection." }
            finally { busy = false }
        }
    }
    AlertDialog(onDismissRequest = onClose, title = { Text("Optional cloud recognition") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("OpenRouter is optional. Only a selected image is sent, after confirmation. Choose a garment-only photo with personal details removed. Use offline SmartScan for receipts.")
                Text("Gemini and Groq are unavailable until WearCast can verify that a key cannot incur charges.")
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://openrouter.ai/keys"))) }
                }) { Text("OpenRouter key management") }
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://openrouter.ai/privacy"))) }
                }) { Text("OpenRouter privacy policy") }
                OutlinedTextField(keyEntry, { keyEntry = it.take(512) }, label = { Text("OpenRouter API key") },
                    singleLine = true, enabled = !busy, visualTransformation = PasswordVisualTransformation())
                TextButton(enabled = !busy, onClick = {
                    val entered = keyEntry.trim()
                    operation {
                        val loaded = withContext(Dispatchers.IO) {
                            val credential = entered.ifEmpty {
                                checkNotNull(vault.read()) { "Enter your OpenRouter API key." }
                            }
                            val available = availableFreeVisionModels(credential)
                            ensureActive()
                            if (entered.isNotEmpty()) vault.save(entered)
                            available
                        }
                        keyEntry = ""
                        selected = null
                        consent = false
                        models = loaded
                        message = if (loaded.isEmpty()) "No free vision models with structured output are available."
                            else "Key checked. Choose an eligible model."
                    }
                }) { Text("Validate key and find free models") }
                TextButton(enabled = !busy, onClick = {
                    operation {
                        withContext(Dispatchers.IO) { vault.delete() }
                        keyEntry = ""; models = emptyList(); selected = null; image = null; consent = false
                        message = "Saved key deleted."
                    }
                }) { Text("Delete saved key") }
                models.forEach { model ->
                    FilterChip(selected == model, { selected = model; consent = false }, { Text(model) }, enabled = !busy)
                }
                if (selected != null) {
                    TextButton(enabled = !busy, onClick = { pick.launch("image/*") }) { Text(if (image == null) "Choose garment photo" else "Choose another photo") }
                    if (image != null) FilterChip(consent, { consent = !consent },
                        { Text("Allow this photo to be sent to OpenRouter") }, enabled = !busy)
                }
                if (message.isNotBlank()) Text(message)
            }
        }, confirmButton = {
            TextButton(enabled = !busy && consent && image != null && selected != null, onClick = {
                val chosen = requireNotNull(image)
                val model = requireNotNull(selected)
                consent = false
                operation {
                    val drafts = withContext(Dispatchers.IO) {
                        val key = checkNotNull(vault.read()) { "Validate and save your key first." }
                        recognizeCloudGarments(key, model, normalizedWardrobePhoto(context, chosen))
                    }
                    if (drafts.isEmpty()) message = "No garments were proposed. Try an offline scan or manual entry."
                    else { onDrafts(drafts); onClose() }
                }
            }) { Text(if (busy) "Working…" else "Send selected photo") }
        }, dismissButton = { TextButton(onClick = onClose) { Text("Close") } })
}
