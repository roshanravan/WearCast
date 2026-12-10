package com.wearcast.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class UpdateFileProvider : FileProvider()

@Composable
internal fun AppUpdateDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val updates = remember { AppUpdateRepository(context) }
    val prefs = remember { updatePreferences(context) }
    val installed = remember { updates.installedVersion }
    val eligible = remember { updates.canUseGithubInstaller() }
    var available by remember { mutableStateOf<OfficialUpdate?>(null) }
    var status by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf(updates.lastChecked) }
    var history by remember { mutableStateOf(updates.history()) }
    var showHistory by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Int?>(null) }
    var apk by remember { mutableStateOf<File?>(null) }
    var task by remember { mutableStateOf<Job?>(null) }
    var advanced by remember { mutableStateOf(false) }
    var frequency by remember { mutableStateOf(updateFrequency(context)) }
    var notifications by remember { mutableStateOf(prefs.getBoolean("notifyUpdates", true)) }
    var automatic by remember { mutableStateOf(prefs.getBoolean("autoDownload", false)) }
    var mobile by remember { mutableStateOf(prefs.getBoolean("mobileDownloads", false)) }
    var charging by remember { mutableStateOf(prefs.getBoolean("chargingOnly", false)) }
    val busy = task != null

    val installer = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // ACTION_VIEW does not promise a meaningful result code across Android installers.
        history = updates.history()
        status = "Installed version: ${updates.installedVersion}. Check Android’s installer for any error."
    }

    LaunchedEffect(updates) {
        val cached = updates.cachedRelease()?.takeIf {
            val local = StableVersion.parse(installed) ?: return@takeIf false
            val remote = StableVersion.parse(it.version) ?: return@takeIf false
            remote > local
        }
        available = cached
        if (cached != null && eligible) apk = withContext(Dispatchers.IO) { updates.findVerified(cached) }
    }

    fun runUpdateTask(action: suspend () -> Unit) {
        task = scope.launch {
            try {
                action()
            } catch (_: CancellationException) {
                status = "Update operation cancelled."
            } catch (error: Exception) {
                status = error.message?.take(160) ?: "Update operation failed."
            } finally {
                history = updates.history()
                progress = null
                task = null
            }
        }
    }

    AlertDialog(onDismissRequest = { if (!busy) onClose() }, title = { Text("App updates") },
        confirmButton = { TextButton(enabled = !busy, onClick = onClose) { Text("Close") } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Installed · $installed · Stable")
                if (checked > 0L) Text("Last checked · " + Instant.ofEpochMilli(checked).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime().withSecond(0).withNano(0))
                TextButton(enabled = !busy, onClick = {
                    runUpdateTask {
                        status = "Checking GitHub…"
                        val candidate = withContext(Dispatchers.IO) { updates.latest() }
                        checked = updates.lastChecked
                        val localVersion = StableVersion.parse(installed)
                        val remoteVersion = StableVersion.parse(candidate.version)
                        val newer = localVersion != null && remoteVersion != null && remoteVersion > localVersion
                        available = if (newer) candidate else null
                        apk = if (newer && eligible) withContext(Dispatchers.IO) { updates.findVerified(candidate) } else null
                        status = if (newer) "A stable update is available." else "No newer stable release found."
                    }
                }) { Text("Check for updates now") }
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(OFFICIAL_RELEASES))) }
                        .onFailure { status = "No browser is available to open GitHub." }
                }) { Text("Open release archive") }
                TextButton(onClick = { showHistory = !showHistory }) {
                    Text(if (showHistory) "Hide update history" else "View update history")
                }
                if (showHistory) {
                    if (history.isEmpty()) Text("No update activity recorded yet.")
                    history.forEach { entry ->
                        val date = Instant.ofEpochMilli(entry.at).atZone(java.time.ZoneId.systemDefault())
                            .toLocalDateTime().withSecond(0).withNano(0)
                        Text("v${entry.version} · ${entry.event.label} · $date")
                    }
                }
                if (!eligible) Text("Updates from GitHub require the official production-signed WearCast installation.")
                if (eligible) {
                    TextButton(onClick = { advanced = !advanced }) { Text("Update preferences · ${frequency.label}") }
                    if (advanced) {
                        UpdateFrequency.entries.forEach { choice ->
                            FilterChip(frequency == choice, {
                                frequency = choice
                                prefs.edit().putString("frequency", choice.name).apply()
                                AppUpdateWorker.schedule(context, launch = true)
                            }, { Text(choice.label) })
                        }
                        FilterChip(notifications, {
                            notifications = !notifications
                            prefs.edit().putBoolean("notifyUpdates", notifications).apply()
                        }, { Text("Update notifications") })
                        FilterChip(automatic, {
                            automatic = !automatic
                            prefs.edit().putBoolean("autoDownload", automatic).apply()
                            AppUpdateWorker.schedule(context)
                            if (automatic && available != null && frequency != UpdateFrequency.MANUAL) {
                                AppUpdateWorker.enqueueDownload(context)
                            }
                        }, { Text("Automatic downloads") })
                        FilterChip(mobile, {
                            mobile = !mobile
                            prefs.edit().putBoolean("mobileDownloads", mobile).apply()
                            if (automatic && available != null) AppUpdateWorker.enqueueDownload(context)
                        }, { Text("Allow metered downloads") })
                        FilterChip(charging, {
                            charging = !charging
                            prefs.edit().putBoolean("chargingOnly", charging).apply()
                            if (automatic && available != null) AppUpdateWorker.enqueueDownload(context)
                        }, { Text("Download while charging only") })
                        Text("Background checks are approximate and depend on Android scheduling.")
                    }
                }
                available?.let { update ->
                    Text("${update.tag} · ${update.date} · ${update.size / 1024} KiB")
                    Text(update.notes.lineSequence().take(12).joinToString("\n"))
                    TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl))) }) {
                        Text("View official release notes")
                    }
                    if (eligible && apk == null) TextButton(enabled = !busy, onClick = {
                        runUpdateTask {
                            val network = context.getSystemService(ConnectivityManager::class.java)
                            val battery = context.getSystemService(BatteryManager::class.java)
                            check(mobile || !network.isActiveNetworkMetered) { "Wait for an unmetered network or change the download preference." }
                            check(!charging || battery.isCharging) { "Connect the device to power or change the charging preference." }
                            status = "Downloading and verifying the official APK…"
                            apk = withContext(Dispatchers.IO) {
                                val worker = coroutineContext
                                var last = -1
                                updates.download(update) { bytes ->
                                    worker.ensureActive()
                                    val percent = (bytes * 100 / update.size).toInt()
                                    if (percent != last) {
                                        last = percent
                                        scope.launch { progress = percent }
                                    }
                                }
                            }
                            status = "Verified update ready. Android will ask for confirmation."
                        }
                    }) { Text("Download and verify") }
                    TextButton(enabled = !busy, onClick = {
                        prefs.edit().putLong("remindAfter", System.currentTimeMillis() + 86_400_000L).apply()
                        status = "Update notifications paused for one day."
                    }) { Text("Remind me later") }
                    TextButton(enabled = !busy, onClick = {
                        prefs.edit().putString("skipTag", update.tag).apply()
                        status = "Automatic checks will skip ${update.tag}."
                    }) { Text("Skip this version") }
                    apk?.let { file ->
                        TextButton(enabled = !busy, onClick = {
                            runUpdateTask {
                                withContext(Dispatchers.IO) { updates.verifyBeforeOpening(file, update) }
                                if (!context.packageManager.canRequestPackageInstalls()) {
                                    status = "Android blocked installation from this source. Review its settings, then return here."
                                    context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                        Uri.parse("package:${context.packageName}")))
                                } else {
                                    val uri = FileProvider.getUriForFile(context, context.packageName + ".verified.update", file)
                                    try {
                                        installer.launch(Intent(Intent.ACTION_VIEW)
                                            .setDataAndType(uri, "application/vnd.android.package-archive")
                                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                                        updates.installerOpened(update)
                                        status = "Review the system installer. You can cancel or check the installed version after returning."
                                    } catch (_: ActivityNotFoundException) {
                                        status = "Android's package installer is unavailable."
                                    }
                                }
                            }
                        }) { Text("Open system installer") }
                        TextButton(enabled = !busy, onClick = {
                            runUpdateTask {
                                withContext(Dispatchers.IO) { check(file.delete() || !file.exists()) }
                                apk = null
                                status = "Downloaded update deleted."
                            }
                        }) { Text("Delete downloaded APK") }
                    }
                }
                if (status.isNotBlank()) Text(status)
                progress?.let { Text("Download · $it%") }
                if (busy) TextButton(onClick = { task?.cancel() }) { Text("Cancel operation") }
            }
        })
}
