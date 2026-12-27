package com.wearcast.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private const val KOFI_URL = "https://ko-fi.com/roshanravan"
private const val PROJECT_WEBSITE = "https://roshanravan.omg.lol/WearCast/"
private const val PROJECT_SOURCE = "https://github.com/roshanravan/WearCast"

@Composable
internal fun SupportWearCastCard() {
    val context = LocalContext.current
    var unavailable by rememberSaveable { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                WearIcon(R.drawable.wc_coffee)
                Text("Support WearCast", style = MaterialTheme.typography.titleMedium)
            }
            Text("WearCast is independently developed, free, open source and ad-free. If you enjoy using it, you can buy me a coffee to support its development.")
            TextButton(onClick = {
                unavailable = !openExternalLink(context, Intent(Intent.ACTION_VIEW, Uri.parse(KOFI_URL))
                    .addCategory(Intent.CATEGORY_BROWSABLE))
            }) { Text("Support on Ko-fi") }
            if (unavailable) Text("Open $KOFI_URL in a browser.")
        }
    }
}

@Composable
internal fun VoluntarySupportDialogLink(openWebsite: (String) -> Unit) {
    TextButton(onClick = { openWebsite(KOFI_URL) }) { Text("Support WearCast on Ko-fi") }
}

@Composable
internal fun AboutProjectLinks() {
    val context = LocalContext.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = {
            openExternalLink(context, Intent(Intent.ACTION_VIEW, Uri.parse(PROJECT_WEBSITE))
                .addCategory(Intent.CATEGORY_BROWSABLE))
        }) { Text("Project website") }
        TextButton(onClick = {
            openExternalLink(context, Intent(Intent.ACTION_VIEW, Uri.parse(PROJECT_SOURCE))
                .addCategory(Intent.CATEGORY_BROWSABLE))
        }) { Text("GitHub source") }
    }
}
