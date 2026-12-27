package com.wearcast.app

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

internal const val SUPPORT_EMAIL = "roshanravan@omg.lol"
private const val PROJECT = "https://github.com/roshanravan/WearCast"

private enum class FeedbackKind(val label: String, val icon: Int, val fields: List<String> = listOf("Details")) {
    BUG("Report a bug", R.drawable.wc_gear, listOf("Problem description", "Steps to reproduce", "Expected behavior", "Actual behavior")),
    FEATURE("Suggest a feature", R.drawable.wc_add, listOf("Feature idea", "What would it help you do?")),
    CLOTHING("Incorrect clothing recommendation", R.drawable.wc_coat),
    WEATHER("Weather-source discrepancy", R.drawable.wc_drizzle),
    WIDGET("Widget problem", R.drawable.wc_home),
    WARDROBE("Wardrobe or SmartScan problem", R.drawable.wc_camera),
    GENERAL("General feedback", R.drawable.wc_info)
}

@Composable
internal fun HelpSupportDialog(theme: String, fahrenheit: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    var feedback by rememberSaveable { mutableStateOf<FeedbackKind?>(null) }
    var error by rememberSaveable { mutableStateOf(false) }
    fun open(intent: Intent) { error = !openExternalLink(context, intent) }
    fun website(url: String) = open(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE))
    val diagnostic = buildString {
        appendLine("WearCast ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})")
        appendLine("Edition: ${BuildConfig.DISTRIBUTION_CHANNEL}")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Window: ${configuration.screenWidthDp} × ${configuration.screenHeightDp} dp, font scale ${configuration.fontScale}")
        appendLine("Theme: ${theme.takeIf { it in setOf("system", "light", "dark", "amoled") } ?: "system"}")
        appendLine("Display density: ${configuration.densityDpi} dpi")
        append("Temperature unit: ${if (fahrenheit) "Fahrenheit" else "Celsius"}")
    }
    val current = feedback
    if (current != null) {
        FeedbackDialog(current, diagnostic) { feedback = null }
        return
    }
    AlertDialog(onDismissRequest = onClose, title = { Text("Help & Support") }, icon = { WearIcon(R.drawable.wc_info) },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } }, text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("WearCast ${BuildConfig.VERSION_NAME} · Build ${BuildConfig.VERSION_CODE} · ${BuildConfig.DISTRIBUTION_CHANNEL}")
                Text("Farshid Roshanravan · roshanravan")
                TextButton(onClick = { open(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$SUPPORT_EMAIL"))) }) {
                    Text("Contact developer")
                }
                FeedbackKind.entries.forEach { kind ->
                    TextButton(onClick = { feedback = kind }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            WearIcon(kind.icon, size = 18)
                            Text(kind.label)
                        }
                    }
                }
                TextButton(onClick = { website("$PROJECT/blob/main/docs/FAQ.md") }) { Text("Frequently asked questions") }
                TextButton(onClick = { website("$PROJECT/blob/main/docs/USER_GUIDE.md") }) { Text("User guide") }
                TextButton(onClick = { website(PROJECT) }) { Text("GitHub repository") }
                TextButton(onClick = { website("$PROJECT/issues") }) { Text("View GitHub Issues") }
                VoluntarySupportDialogLink(::website)
                TextButton(onClick = { website("$PROJECT/blob/main/PRIVACY.md") }) { Text("Privacy policy") }
                TextButton(onClick = { website("$PROJECT/blob/main/LICENSE") }) { Text("Open-source license") }
                TextButton(onClick = { website("$PROJECT/blob/main/NOTICE") }) { Text("Third-party notices") }
                TextButton(onClick = { website("$PROJECT/blob/main/CHANGELOG.md") }) { Text("Changelog") }
                TextButton(onClick = { website("$PROJECT/releases") }) { Text("Release notes") }
                if (error) Text("No app could open that link. You can reach the developer at $SUPPORT_EMAIL.")
            }
        })
}

@Composable
private fun FeedbackDialog(kind: FeedbackKind, initialDiagnostic: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var answers by rememberSaveable { mutableStateOf(ArrayList(List(kind.fields.size) { "" })) }
    var includeDiagnostic by rememberSaveable { mutableStateOf(false) }
    var diagnostic by rememberSaveable { mutableStateOf(initialDiagnostic) }
    var attachment by rememberSaveable { mutableStateOf<Uri?>(null) }
    var status by rememberSaveable { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        attachment = it?.takeIf { uri -> uri.scheme == "content" }
    }
    val message = kind.fields.zip(answers).filter { it.second.isNotBlank() }
        .joinToString("\n\n") { (label, value) -> "$label\n${value.trim()}" } +
        if (includeDiagnostic && diagnostic.isNotBlank()) "\n\nDiagnostics\n${diagnostic.trim()}" else ""
    val canShare = answers.any { it.isNotBlank() }
    AlertDialog(onDismissRequest = onClose, title = { Text(kind.label) },
        confirmButton = { TextButton(onClick = onClose) { Text("Back") } }, text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                kind.fields.forEachIndexed { index, label ->
                    OutlinedTextField(answers[index], { value ->
                        answers = ArrayList(answers).apply { this[index] = value.take(3000) }
                    }, Modifier.fillMaxWidth(), label = { Text(label) })
                }
                if (kind != FeedbackKind.FEATURE) {
                    FilterChip(includeDiagnostic, { includeDiagnostic = !includeDiagnostic },
                        label = { Text("Include optional diagnostics") })
                }
                if (includeDiagnostic) {
                    OutlinedTextField(diagnostic, { diagnostic = it.take(3000) }, Modifier.fillMaxWidth(),
                        label = { Text("Review or edit diagnostics") })
                    TextButton(onClick = { clipboard.setText(AnnotatedString(diagnostic)); status = "Diagnostics copied." }) {
                        Text("Copy diagnostics")
                    }
                    TextButton(onClick = { includeDiagnostic = false; diagnostic = ""; status = "" }) {
                        Text("Remove diagnostics")
                    }
                }
                if (kind == FeedbackKind.BUG) {
                    Text("Choose a screenshot only if you want to share it. Check it for personal information first.")
                    TextButton(onClick = {
                        if (attachment == null) picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        else attachment = null
                    }) {
                        Text(if (attachment == null) "Choose screenshot" else "Remove selected screenshot")
                    }
                }
                Text("Review your draft before sharing. GitHub issues are public. Add any screenshot manually on GitHub.")
                TextButton(enabled = canShare, onClick = {
                    clipboard.setText(AnnotatedString(message))
                    status = "Draft copied."
                }) { Text("Copy draft") }
                TextButton(enabled = canShare, onClick = {
                    val subject = "WearCast · ${kind.label}"
                    val image = attachment
                    val intent = if (image != null) {
                        Intent(Intent.ACTION_SEND).setType("message/rfc822")
                            .putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
                            .putExtra(Intent.EXTRA_SUBJECT, subject).putExtra(Intent.EXTRA_TEXT, message)
                            .putExtra(Intent.EXTRA_STREAM, image).apply {
                                clipData = ClipData.newRawUri("Selected screenshot", image)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                    } else {
                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$SUPPORT_EMAIL")
                            .buildUpon().encodedQuery("subject=${Uri.encode(subject)}&body=${Uri.encode(message)}").build())
                    }
                    val handoff = if (image == null) intent else Intent.createChooser(intent, "Choose your email app")
                    status = if (openExternalLink(context, handoff)) "Review the draft in your email app."
                    else "No email app is available. Copy the draft and send it to $SUPPORT_EMAIL."
                }) { Text("Open email draft") }
                TextButton(enabled = canShare, onClick = {
                    clipboard.setText(AnnotatedString(message))
                    status = if (openExternalLink(context, Intent(Intent.ACTION_VIEW, Uri.parse("$PROJECT/issues/new/choose"))
                            .addCategory(Intent.CATEGORY_BROWSABLE))) "Draft copied. Paste it into your chosen GitHub issue template."
                    else "Draft copied. Open the WearCast repository to create an issue."
                }) { Text("Copy draft and open GitHub") }
                if (status.isNotEmpty()) Text(status)
            }
        })
}

@Composable
internal fun ReportAiOutputDialog(contextLabel: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var notes by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("") }
    val draft = buildString {
        appendLine("WearCast ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE} · ${BuildConfig.DISTRIBUTION_CHANNEL})")
        appendLine("AI output report · $contextLabel")
        appendLine()
        append(notes.trim())
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Report AI output") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Describe inaccurate, unexpected, or inappropriate AI-generated garment suggestions. Nothing is sent automatically; review your report before sharing.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(2000) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("What was inaccurate or unexpected?") }
                )
                TextButton(enabled = notes.isNotBlank(), onClick = {
                    clipboard.setText(AnnotatedString(draft))
                    status = "Report draft copied."
                }) { Text("Copy report draft") }
                TextButton(enabled = notes.isNotBlank(), onClick = {
                    val subject = "WearCast · AI output report"
                    val uri = Uri.parse("mailto:$SUPPORT_EMAIL")
                        .buildUpon()
                        .encodedQuery("subject=${Uri.encode(subject)}&body=${Uri.encode(draft)}")
                        .build()
                    status = if (openExternalLink(context, Intent(Intent.ACTION_SENDTO, uri))) "Review the report in your email app."
                    else "No email app is available. Copy the draft and send it to $SUPPORT_EMAIL."
                }) { Text("Open email report") }
                if (status.isNotEmpty()) Text(status, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } }
    )
}

internal fun openExternalLink(context: android.content.Context, intent: Intent): Boolean = try {
    context.startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}
