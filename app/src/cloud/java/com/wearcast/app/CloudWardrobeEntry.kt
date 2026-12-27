package com.wearcast.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun AiIntelligenceSettings() {
    var diagnosticResult by remember { mutableStateOf<List<WardrobeDraft>?>(null) }
    var reportingAi by remember { mutableStateOf(false) }
    Column {
        WardrobeAiEntry(null)
        WardrobeAiEntry(onDrafts = { diagnosticResult = it }, diagnostic = true)
    }
    diagnosticResult?.let { drafts ->
        AlertDialog(onDismissRequest = { diagnosticResult = null }, title = { Text("Recognition diagnostic result") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("Structured response parsed. This test result is transient and has not been saved to any wardrobe.")
                    drafts.forEach { draft ->
                        Text(draft.name, style = MaterialTheme.typography.titleMedium)
                        Text("Category: ${draft.identifiedCategory()?.name ?: "Unclassified"}")
                        draft.fields.filterKeys { it in garmentPropertyKeys }.forEach { (key, value) ->
                            Text("${key.replace('_', ' ')}: $value")
                        }
                    }
                    TextButton(onClick = { reportingAi = true }) { Text("Report AI output") }
                }
            }, confirmButton = { TextButton(onClick = { diagnosticResult = null }) { Text("Close test result") } })
    }
    if (reportingAi) ReportAiOutputDialog("Recognition diagnostics") { reportingAi = false }
}

@Composable
internal fun CloudWardrobeEntry(initialDescription: String = "", onDrafts: (List<WardrobeDraft>) -> Unit) = WardrobeAiEntry(onDrafts, initialDescription)

@Composable
private fun WardrobeAiEntry(onDrafts: ((List<WardrobeDraft>) -> Unit)?, initialDescription: String = "", diagnostic: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }) {
        Text(if (diagnostic) "Recognition diagnostics" else if (onDrafts == null) "AI Intelligence" else "Optional AI recognition")
    }
    if (open) WardrobeAiDialog(onDrafts, initialDescription, diagnostic) { open = false }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun WardrobeAiDialog(onDrafts: ((List<WardrobeDraft>) -> Unit)?, initialDescription: String, diagnostic: Boolean, close: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { context.getSharedPreferences("wardrobeAi", 0) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("enabled", false)) }
    var firstUseConsented by remember { mutableStateOf(prefs.getBoolean("ai_first_use_consent_v1", false)) }
    var showFirstUseConsent by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(WardrobeAiMode.entries.firstOrNull { it.name == prefs.getString("mode", "") }
        ?: WardrobeAiMode.FREE_ONLY) }
    var provider by remember(mode) { mutableStateOf(WardrobeAiProvider.entries.firstOrNull {
        it.available(mode) && it.name == prefs.getString("provider.${mode.name}", "")
    } ?: WardrobeAiProvider.entries.first { it.available(mode) }) }
    var endpointText by remember(provider) { mutableStateOf(prefs.getString("endpoint.${provider.name}", "").orEmpty()) }
    val endpoint = remember(provider, endpointText) { provider.endpoint(endpointText) }
    val vault = remember(provider, endpoint) { endpoint?.let { WardrobeCloudKey(context, provider.credentialScope(it)) } }
    var keyEntry by remember(provider, endpoint) { mutableStateOf("") }
    var savedKey by remember(vault) { mutableStateOf(vault?.read() != null) }
    var models by remember(mode, provider, endpoint) { mutableStateOf(emptyList<String>()) }
    val credentialScope = endpoint?.let(provider::credentialScope)
    var model by remember(credentialScope) {
        mutableStateOf(credentialScope?.let { prefs.getString("model.$it", null) }.orEmpty())
    }
    var images by remember(mode, provider, endpoint) { mutableStateOf(emptyList<Uri>()) }
    var garmentDescription by remember { mutableStateOf(initialDescription.take(1000)) }
    var allowedRoute by remember(mode, provider, endpoint, images, model, keyEntry, enabled, garmentDescription) {
        mutableStateOf<WardrobePhotoRoute?>(null)
    }
    val currentRoute = endpoint?.let { url ->
        if (images.isNotEmpty() || garmentDescription.isNotBlank()) WardrobePhotoRoute(mode, provider, url, model, org.json.JSONArray(images.map { it.toString() }).toString(), garmentDescription) else null
    }
    val consent = currentRoute != null && allowedRoute == currentRoute
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var attempts by remember(provider) { mutableIntStateOf(prefs.getInt("attempts.${provider.name}", 0)) }
    var showHistory by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(readWardrobeAiUsage(prefs.getString(AI_USAGE_HISTORY_KEY, null))) }
    var limitText by remember(provider) { mutableStateOf(prefs.getInt("limit.${provider.name}", 20).toString()) }
    val limit = limitText.toIntOrNull()?.takeIf { it in 1..999 }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(3)) { images = it.take(3); allowedRoute = null }
    val requiresKey = provider != WardrobeAiProvider.LOCAL
    val mayCharge = mode == WardrobeAiMode.PAID_ALLOWED

    fun operation(action: suspend () -> Unit) {
        busy = true
        message = ""
        scope.launch {
            try { action() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: IllegalStateException) { message = failure.message ?: "AI operation failed." }
            catch (_: java.io.IOException) { message = "Could not connect to the selected AI provider. Check your connection." }
            catch (_: org.json.JSONException) { message = "The AI provider returned an invalid garment response. Try another compatible model." }
            catch (_: Exception) { message = "AI operation failed. Check the connection, key and model, or use offline SmartScan." }
            finally {
                attempts = prefs.getInt("attempts.${provider.name}", 0)
                history = readWardrobeAiUsage(prefs.getString(AI_USAGE_HISTORY_KEY, null))
                busy = false
            }
        }
    }

    AlertDialog(onDismissRequest = { if (!busy) close() }, title = { Text(if (diagnostic) "Recognition diagnostics" else "AI Intelligence") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (diagnostic) Text("Test text only, one garment photo, or multiple views. Use only nonprivate test inputs. Provider and model choices in this dialog are temporary; real API attempts count against your local request limit.")
            Text("WearCast is free. Optional third-party AI services may charge for API usage according to their own pricing policies. Any applicable charges are the responsibility of the user.")
            FilterChip(enabled, {
                if (!enabled && !firstUseConsented) {
                    showFirstUseConsent = true
                } else {
                    enabled = !enabled
                    if (!diagnostic) prefs.edit().putBoolean("enabled", enabled).apply()
                }
            }, { Text(if (enabled) "Optional AI enabled" else "Optional AI off") }, enabled = !busy)
            if (enabled) {
                Text("Routing mode", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (choice in WardrobeAiMode.entries) FilterChip(mode == choice, {
                        mode = choice; message = ""; if (!diagnostic) prefs.edit().putString("mode", choice.name).apply()
                    }, { Text(choice.label) }, enabled = !busy)
                }
                Text("Garment text and photo recognition · experimental", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (choice in WardrobeAiProvider.entries.filter { it.available(mode) }) FilterChip(provider == choice, {
                        provider = choice; message = ""; if (!diagnostic) prefs.edit().putString("provider.${mode.name}", choice.name).apply()
                    }, { Text(choice.label) }, enabled = !busy)
                }
                if (provider.base == null) OutlinedTextField(endpointText, { endpointText = it.take(300) },
                    label = { Text("HTTPS API base URL") }, enabled = !busy, singleLine = true,
                    isError = endpointText.isNotBlank() && endpoint == null)
                when {
                    provider == WardrobeAiProvider.LOCAL -> Text("Use an HTTPS server on this device or your private network with a trusted certificate. WearCast blocks public addresses in this mode. Verify your server runs locally and does not forward prompts.")
                    provider == WardrobeAiProvider.OPENROUTER && !mayCharge -> Text("Only eligible free routes are requested. Quotas and model availability may change.")
                    provider == WardrobeAiProvider.OPENAI -> Text("Requires your own OpenAI API account and a restricted project key. Recognition may incur API charges. For a server-held key, use a gateway through Custom HTTPS instead.")
                    else -> Text("Use your own account and API key. The chosen endpoint may bill each recognition request. Image support, output format, access and retention depend on its model and terms.")
                }
                val termsUrl = AiChannelPolicy.providerTermsUrl(provider)
                if (AiChannelPolicy.allowClickableProviderTerms && termsUrl.isNotEmpty()) {
                    TextButton(onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(termsUrl))) }
                    }) { Text("Provider terms and limits") }
                } else {
                    val setupNote = AiChannelPolicy.providerSetupNote(provider)
                    if (setupNote.isNotEmpty()) Text(setupNote, style = MaterialTheme.typography.bodySmall)
                }
                val apiKeyUrl = AiChannelPolicy.providerApiKeyUrl(provider)
                val apiKeyHint = AiChannelPolicy.providerApiKeyHint(provider)
                if (apiKeyUrl.isNotEmpty()) {
                    if (AiChannelPolicy.allowClickableApiKeyLinks) {
                        OutlinedButton(
                            onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(apiKeyUrl))) }
                                    .onFailure { message = "Could not open browser. Visit $apiKeyUrl manually." }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().heightIn(min = 48.dp)
                        ) { Text("Get API Key (${provider.label})") }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${provider.label} API key console URL (copy and open in browser):",
                                    style = MaterialTheme.typography.labelMedium)
                                Text(apiKeyUrl, style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("${provider.label} API key URL", apiKeyUrl))
                                        message = "${provider.label} API key URL copied to clipboard."
                                        Toast.makeText(context, "Copied ${provider.label} API key URL", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize().heightIn(min = 48.dp)
                                ) { Text("Copy URL") }
                            }
                        }
                    }
                } else if (apiKeyHint.isNotEmpty()) {
                    Text(apiKeyHint, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(keyEntry, { keyEntry = it.take(512) },
                    label = { Text(if (savedKey) "Replace saved API key" else if (requiresKey) "API key" else "API key (optional)") },
                    enabled = !busy && !diagnostic, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                TextButton(enabled = !busy && !diagnostic && vault != null && keyEntry.isNotBlank(), onClick = {
                    val key = keyEntry.trim()
                    val current = requireNotNull(vault)
                    val url = requireNotNull(endpoint)
                    operation {
                        withContext(Dispatchers.IO) {
                            current.save(key)
                            val oldEndpoint = prefs.getString("endpoint.${provider.name}", null)
                                ?.let(provider::endpoint)
                            if (oldEndpoint != null && oldEndpoint != url) {
                                WardrobeCloudKey(context, provider.credentialScope(oldEndpoint)).delete()
                            }
                            if (provider.base == null) prefs.edit().putString("endpoint.${provider.name}", url.toString()).apply()
                        }
                        keyEntry = ""
                        savedKey = true
                        models = emptyList()
                        allowedRoute = null
                        message = "API key saved on this device."
                    }
                }) { Text("Save key on this device") }
                TextButton(enabled = !busy && !diagnostic && savedKey, onClick = {
                    val current = requireNotNull(vault)
                    operation {
                        withContext(Dispatchers.IO) { current.delete() }
                        savedKey = false; keyEntry = ""; models = emptyList(); images = emptyList()
                        message = "Saved API key deleted."
                    }
                }) { Text("Delete saved key") }
                TextButton(enabled = !busy && endpoint != null && (savedKey || !requiresKey), onClick = {
                    val url = requireNotNull(endpoint)
                    operation {
                        models = withContext(Dispatchers.IO) {
                            discoverWardrobeModels(provider, url, vault?.read().orEmpty(), mode)
                        }
                        message = if (models.isEmpty()) "No models returned. Enter a model manually if supported."
                            else "Models found. Discovery alone does not verify vision support."
                    }
                }) { Text("Test connection and list models") }
                OutlinedTextField(model, { model = it.take(160) },
                    label = { Text("Garment model ID") }, enabled = !busy, singleLine = true,
                    isError = model.isNotBlank() && !provider.acceptsModel(mode, model))
                Text(garmentModelGuidance(provider), style = MaterialTheme.typography.bodySmall)
                if (mode == WardrobeAiMode.FREE_ONLY) Text("Select an eligible model ID ending in :free.",
                    style = MaterialTheme.typography.bodySmall)
                if (models.size > 30) Text("Showing 30 discovered models. Enter an exact model ID to select another.")
                models.take(30).forEach { value -> FilterChip(model == value, { model = value }, { Text(value) }, enabled = !busy) }
                TextButton(enabled = !busy && !diagnostic && endpoint != null && provider.acceptsModel(mode, model), onClick = {
                    val url = requireNotNull(endpoint)
                    prefs.edit().putString("model.${provider.credentialScope(url)}", model).apply()
                    message = "Model saved. Verify image support before use."
                }) { Text("Save model for garment recognition") }
                OutlinedTextField(limitText, { input ->
                    limitText = input.filter(Char::isDigit).take(3)
                    limitText.toIntOrNull()?.takeIf { it in 1..999 }?.let {
                        prefs.edit().putInt("limit.${provider.name}", it).apply()
                    }
                }, label = { Text("Local request limit") }, enabled = !busy && !diagnostic, singleLine = true)
                Text("$attempts recognition attempts on this device. Your provider sets actual prices and account-wide limits.")
                TextButton(enabled = !busy && !diagnostic && attempts > 0, onClick = {
                    attempts = 0; prefs.edit().remove("attempts.${provider.name}").apply()
                }) { Text("Reset local usage count") }
                OutlinedButton(onClick = { showHistory = !showHistory }) {
                    Text(if (showHistory) "Hide AI request history" else "AI request history")
                }
                if (showHistory) {
                    Text("Up to 20 recent recognition attempts. This device keeps the time, provider, routing mode, result and HTTP error code when available.")
                    if (history.isEmpty()) Text("No recent recognition attempts.")
                    val format = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT)
                    history.forEach { entry ->
                        Text("${format.format(java.util.Date(entry.time))} · ${entry.provider.label} · ${entry.mode.label} · ${entry.outcome.label}" +
                            (entry.httpStatus?.let { " (HTTP $it)" } ?: ""),
                            style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(enabled = !busy && !diagnostic && history.isNotEmpty(), onClick = {
                        prefs.edit().remove(AI_USAGE_HISTORY_KEY).apply()
                        history = emptyList()
                    }) { Text("Clear AI request history") }
                }
                if (onDrafts != null) {
                    Button(enabled = !busy, onClick = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text(if (images.isEmpty()) "Choose up to three garment photos" else "Change ${images.size} selected photos")
                    }
                    if (images.isNotEmpty()) TextButton(onClick = { images = emptyList() }, enabled = !busy) { Text("Clear photos") }
                    OutlinedTextField(garmentDescription, { garmentDescription = it.take(1000) },
                        label = { Text("Product name or description (optional)") }, enabled = !busy, maxLines = 3)
                    if (currentRoute != null) FilterChip(consent, {
                        allowedRoute = if (consent) null else currentRoute
                    }, {
                        Text("Allow selected photos and entered product description to go to ${endpoint.host}" + if (mayCharge) " and accept possible charges" else "")
                    }, enabled = !busy)
                    Text("Input test: " + when (images.size) { 0 -> "Text only"; 1 -> "Single photo"; else -> "Multiple photos" })
                    Text("Use up to three views of the same garment, or enter a description without photos. Offline SmartScan remains available for receipts and labels.")
                }
            }
            if (message.isNotBlank()) Text(message)
        }
    }, confirmButton = {
        if (onDrafts != null) TextButton(enabled = enabled && !busy && consent &&
            provider.acceptsModel(mode, model) && keyEntry.isBlank() && (!requiresKey || savedKey) && limit != null && attempts < limit, onClick = {
            val photos = images.toList()
            val url = requireNotNull(endpoint)
            val description = garmentDescription
            val acceptsPossibleCharges = mayCharge && consent
            allowedRoute = null
            operation {
                val proposals = withContext(Dispatchers.IO) {
                    val key = vault?.read().orEmpty()
                    check(!requiresKey || key.isNotEmpty()) { "Save your own API key first." }
                    val jpeg = photos.map { normalizedWardrobePhoto(context, it) }
                    val next = prefs.getInt("attempts.${provider.name}", 0) + 1
                    check(next <= requireNotNull(limit)) { "The local recognition request limit was reached." }
                    check(prefs.edit().putInt("attempts.${provider.name}", next).commit())
                    val time = System.currentTimeMillis()
                    var outcome = WardrobeAiOutcome.FAILED
                    var httpStatus: Int? = null
                    try {
                        requestWardrobeRecognition(provider, url, key, model, jpeg, mode, acceptsPossibleCharges, description).also {
                            outcome = if (it.isEmpty()) WardrobeAiOutcome.EMPTY else WardrobeAiOutcome.SUGGESTIONS
                        }
                    } catch (cancelled: CancellationException) {
                        outcome = WardrobeAiOutcome.INTERRUPTED
                        throw cancelled
                    } catch (failure: WardrobeAiRequestException) {
                        outcome = failure.outcome
                        httpStatus = failure.httpStatus
                        throw failure
                    } catch (failure: java.io.IOException) {
                        outcome = WardrobeAiOutcome.NETWORK
                        throw failure
                    } catch (failure: org.json.JSONException) {
                        outcome = WardrobeAiOutcome.RESPONSE
                        throw failure
                    } finally {
                        val entry = WardrobeAiUsage(time, provider, mode, outcome, httpStatus)
                        val updated = appendWardrobeAiUsage(prefs.getString(AI_USAGE_HISTORY_KEY, null), entry)
                        prefs.edit().putString(AI_USAGE_HISTORY_KEY, updated).apply()
                    }
                }
                if (proposals.isEmpty()) message = "No garments proposed. Try offline SmartScan or choose another provider and review its photo consent."
                else { onDrafts(proposals); close() }
            }
        }) { Text(if (busy) "Working…" else if (diagnostic) "Run selected recognition test" else "Review AI suggestions") }
    }, dismissButton = { TextButton(enabled = !busy, onClick = close) { Text("Close") } })
    if (showFirstUseConsent) {
        AlertDialog(
            onDismissRequest = { showFirstUseConsent = false },
            title = { Text("Enable optional BYOK AI?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("WearCast’s core weather, clothing, wardrobe, and offline SmartScan features never require AI.")
                    Text("When you opt in and submit a request, only the garment photos or text description you explicitly select are sent to the third-party or local endpoint you configure with your own API key. Saved wardrobe inventory, profiles, and locations are never sent.")
                    Text("AI-generated garment suggestions may be inaccurate. Review every field before saving, and use Report AI output if a suggestion is unexpected.")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    firstUseConsented = true
                    enabled = true
                    showFirstUseConsent = false
                    prefs.edit().putBoolean("ai_first_use_consent_v1", true).apply()
                    if (!diagnostic) prefs.edit().putBoolean("enabled", true).apply()
                }) { Text("I understand, enable") }
            },
            dismissButton = {
                TextButton(onClick = { showFirstUseConsent = false }) { Text("Keep AI off") }
            }
        )
    }
}
