package com.wearcast.app

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import android.app.Activity
import android.content.ContextWrapper
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

private val mainSettings = setOf(
    "mode", "activePlace", "defaultPlace", "theme", "dynamic", "fahrenheit", "displayMode",
    "notify", "notifyMinute", "weatherPreference", "weatherFallback", "weatherAlerts", "sensitivity", "todayActivity", "wardrobeProfile", "widgetBg", "widgetFg", "widgetSize",
    "navigation", "adaptive", "wind.mph", "home.mode", "home.order", "home.hidden", "home.folded", "home.icons", "home.weatherSnapshot", "home.weatherFields",
    "type.family", "type.body", "type.heading", "type.bold", "type.hex", "type.contrast",
    "weatherDetails.mode", "weatherDetails.order", "weatherDetails.animations", "weatherDetails.collapsed", "home.envAdvisory"
)

private val widgetSetting = Regex("widget:[0-9]+:(location|activity|layout|f|detail|bg|fg|font|adviceMode|weatherFields)")

internal fun isExportableGeneralSetting(key: String): Boolean =
    key in mainSettings || widgetSetting.matches(key) || key.startsWith("personalizeWardrobe.") ||
        key.startsWith("style1.") || key.startsWith("lifestyle1.") || key.startsWith("sensitivity.") ||
        key.startsWith("weatherPreference:") || key.startsWith("weatherAdvanced:") || key.startsWith("weatherAirAdvanced:") || key.startsWith("weatherHeading:")

internal fun isExportableAiSetting(key: String): Boolean =
    key == "enabled" || key == "mode" || key.startsWith("model.") || key.startsWith("provider.") ||
        key.startsWith("endpoint.") || key.startsWith("limit.")

internal fun settingsExport(context: Context, includeCredentials: Boolean = false): JSONObject {
    fun section(name: String, keep: (String) -> Boolean) = JSONObject(
        context.getSharedPreferences(name, Context.MODE_PRIVATE).all.filterKeys(keep)
    )

    val store = PlaceStore(context)
    val cities = JSONArray(store.places().map { place ->
        JSONObject().put("id", place.id).put("name", place.name).put("latitude", place.lat).put("longitude", place.lon)
    })
    return JSONObject().put("format", "wearcast-settings").put("schema", 1)
        .put("appVersion", BuildConfig.VERSION_NAME).put("savedCities", cities)
        .put("preferences", section("MainActivity", ::isExportableGeneralSetting))
        .put("ai", section("wardrobeAi", ::isExportableAiSetting))
        .put("notifications", section("wearcast_live") { key ->
            key in setOf("enabled", "alerts", "env.alerts", "alert.cooldown", "alert.quiet", "live.quiet", "alert.quietStart",
                "alert.quietEnd", "expanded", "ongoing", "city", "units", "activity", "minutes",
                "studio.mode", "studio.icons", "studio.order", "studio.hidden", "studio.title", "studio.compact", "studio.owned")
        })
        .put("kwgt", section("kustomBridge") { key ->
            key in setOf("enabled", "auto", "weather", "clothing", "weatherDetails", "forecastHours", "forecastImperial", "forecastIcons", "adviceMode", "activity", "city.1", "city.2", "city.3")
        })
        .put("updates", section("app_updates") { key ->
            key in setOf("frequency", "notifyUpdates", "autoDownload", "mobileDownloads", "chargingOnly", "skipTag")
        })
        .put("productResearch", section("productResearch") { it in setOf("provider", "fallbacks", "endpoint", "model.GEMINI", "model.OPENAI") })
        .put("activityDefaults", section("plannerDefaults") { true })
        .put("motorcycleSetups", section("motorcycle_setups") { true })
        .apply { if (includeCredentials && backupSupportsCloud) put("credentials", JSONObject(WardrobeCloudKey.exportAll(context))) }
}

private fun readBackup(context: Context, uri: android.net.Uri): JSONObject {
    val input = requireNotNull(context.contentResolver.openInputStream(uri))
    return input.use {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = it.read(buffer)
            if (count < 0) break
            require(output.size() + count <= MAX_SETTINGS_BACKUP_BYTES)
            output.write(buffer, 0, count)
        }
        JSONObject(output.toString("UTF-8"))
    }
}

@Composable
internal fun SettingsExport() {
    val context = LocalContext.current
    val activity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()
    val scope = rememberCoroutineScope()
    var status by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var passwordDialog by remember { mutableStateOf(false) }
    var encryptedInput by remember { mutableStateOf<JSONObject?>(null) }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var pendingPassword by remember { mutableStateOf<CharArray?>(null) }
    var restorePlan by remember { mutableStateOf<SettingsRestorePlan?>(null) }
    var selection by remember { mutableStateOf(emptySet<SettingsGroup>()) }
    var replaceCredentials by remember { mutableStateOf(false) }
    val protectScreen = passwordDialog || encryptedInput != null || pendingPassword != null || restorePlan?.credentials?.isNotEmpty() == true
    DisposableEffect(protectScreen) {
        val window = activity?.window
        val alreadySecure = (window?.attributes?.flags?.and(WindowManager.LayoutParams.FLAG_SECURE) ?: 0) != 0
        if (protectScreen) window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { if (protectScreen && !alreadySecure) window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
    DisposableEffect(Unit) { onDispose { pendingPassword?.fill('\u0000') } }

    fun showPlan(plan: SettingsRestorePlan) {
        restorePlan = plan
        selection = plan.availableGroups - setOf(SettingsGroup.CREDENTIALS, SettingsGroup.WIDGETS)
        replaceCredentials = false
    }
    fun writeBackup(uri: android.net.Uri?, secret: CharArray?, encrypted: Boolean) {
        if (encrypted && secret == null) {
            status = "Encrypted export was interrupted. Start it again to enter your password."
            return
        }
        if (uri == null) secret?.fill('\u0000') else {
            busy = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val payload = settingsExport(context, includeCredentials = secret != null)
                        val document = if (secret == null) payload else SettingsBackupCrypto.encrypt(payload, secret)
                        val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot open document")
                        output.bufferedWriter(Charsets.UTF_8).use { it.write(document.toString(2)) }
                    }
                    status = if (secret == null) "Settings exported without API credentials." else "Complete encrypted backup exported. Keep your password safe."
                } catch (_: Exception) { status = "Could not export settings. Check storage access and the saved credential store." }
                finally { secret?.fill('\u0000'); busy = false }
            }
        }
    }
    val saveStandard = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        writeBackup(uri, null, false)
    }
    val saveEncrypted = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val secret = pendingPassword
        pendingPassword = null
        writeBackup(uri, secret, true)
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                try {
                    val json = withContext(Dispatchers.IO) { readBackup(context, uri) }
                    if (json.optString("format") == ENCRYPTED_SETTINGS_FORMAT) {
                        require(json.optInt("schema") == 1)
                        encryptedInput = json
                    } else showPlan(withContext(Dispatchers.IO) { validateSettingsBackup(json, false) })
                } catch (_: Exception) { status = "Unable to read this backup. It may be damaged or from an unsupported version." }
                finally { busy = false }
            }
        }
    }

    Text("Export settings, saved cities, appearance, and provider configuration. Standard backups exclude API keys. Encrypted backups are password-protected and portable.")
    OutlinedButton(onClick = { saveStandard.launch("WearCast-settings.json") }, enabled = !busy) { Text("Standard export") }
    Button(onClick = { password = ""; confirmation = ""; passwordDialog = true }, enabled = !busy) { Text("Complete encrypted export") }
    OutlinedButton(onClick = { open.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }, enabled = !busy) { Text("Import and restore settings") }
    if (status.isNotEmpty()) Text(status)

    if (passwordDialog) AlertDialog(
        onDismissRequest = { password = ""; confirmation = ""; passwordDialog = false },
        title = { Text("Protect complete backup") }, text = {
            Column {
                Text(if (backupSupportsCloud) "Includes configured API keys. Use a unique password with at least 12 characters. There is no password recovery." else
                    "Protect settings with a unique password of at least 12 characters. This edition has no cloud credentials. There is no password recovery.")
                OutlinedTextField(password, { password = it.take(256) }, label = { Text("Backup password") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                OutlinedTextField(confirmation, { confirmation = it.take(256) }, label = { Text("Confirm password") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
            }
        }, confirmButton = {
            TextButton(enabled = password.length >= 12 && password == confirmation, onClick = {
                pendingPassword = password.toCharArray(); password = ""; confirmation = ""; passwordDialog = false
                saveEncrypted.launch("WearCast-settings-encrypted.json")
            }) { Text("Choose backup file") }
        }, dismissButton = { TextButton(onClick = { password = ""; confirmation = ""; passwordDialog = false }) { Text("Cancel") } })

    encryptedInput?.let { envelope -> AlertDialog(
        onDismissRequest = { if (!busy) { password = ""; encryptedInput = null } },
        title = { Text("Unlock encrypted backup") }, text = {
            Column {
                Text("Enter the backup password. The file is authenticated before any settings are applied.")
                OutlinedTextField(password, { password = it.take(256) }, label = { Text("Backup password") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                if (status.isNotEmpty()) Text(status)
            }
        }, confirmButton = { TextButton(enabled = !busy && password.length >= 12, onClick = {
            val secret = password.toCharArray(); password = ""; busy = true; status = ""
            scope.launch {
                try {
                    val plan = withContext(Dispatchers.IO) { validateSettingsBackup(SettingsBackupCrypto.decrypt(envelope, secret), true) }
                    encryptedInput = null; showPlan(plan)
                } catch (_: Exception) { status = "Incorrect password, damaged backup, or unsupported format. No settings were restored." }
                finally { secret.fill('\u0000'); busy = false }
            }
        }) { Text(if (busy) "Unlocking…" else "Unlock") } }, dismissButton = {
            TextButton(enabled = !busy, onClick = { password = ""; encryptedInput = null }) { Text("Cancel") }
        }) }

    restorePlan?.let { plan -> AlertDialog(
        onDismissRequest = { if (!busy) restorePlan = null }, title = { Text("Review settings to restore") },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Choose settings groups. Existing values in selected groups may be replaced. Wardrobe inventory and photos remain separate.")
            if (plan.credentials.isNotEmpty()) Text("${plan.credentials.size} stored API credential(s) are included. Keys are hidden.")
            if (!backupSupportsCloud) Text("This edition skips cloud AI settings and credentials.")
            plan.availableGroups.forEach { group -> Row {
                Checkbox(group in selection, { checked -> selection = if (checked) selection + group else selection - group }, enabled = !busy)
                Text(group.label)
            } }
            if (SettingsGroup.CREDENTIALS in selection) Row {
                Checkbox(replaceCredentials, { replaceCredentials = it }, enabled = !busy)
                Text("Allow replacing existing API credentials. Unlisted credentials are preserved.")
            }
        } }, confirmButton = {
            TextButton(enabled = !busy && selection.isNotEmpty(), onClick = {
                busy = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) { restoreSettings(context, plan, selection, replaceCredentials) }
                        restorePlan = null
                        DailyWorker.schedule(context)
                        WearCastLiveWorker.schedule(context)
                        WearWidget.updateAll(context)
                        Toast.makeText(context, "Selected settings restored.", Toast.LENGTH_LONG).show()
                        activity?.recreate()
                    } catch (_: Exception) { status = "Restore could not be completed. Review backup and storage access."; restorePlan = null }
                    finally { busy = false }
                }
            }) { Text(if (busy) "Restoring…" else "Restore selected") }
        }, dismissButton = { TextButton(enabled = !busy, onClick = { restorePlan = null }) { Text("Cancel") } }) }
}
