package com.wearcast.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private const val PROJECT_WEBSITE = "https://roshanravan.omg.lol/WearCast/"
private const val PROJECT_SOURCE = "https://github.com/roshanravan/WearCast"

/**
 * Google Play edition intentionally omits all external donation or tipping links/buttons.
 */
@Composable
internal fun SupportWearCastCard() {
    // No external donation card on Google Play.
}

@Composable
internal fun VoluntarySupportDialogLink(openWebsite: (String) -> Unit) {
    // No external donation link on Google Play.
}

/**
 * Neutral project documentation & open-source repository links without donation framing.
 */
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
