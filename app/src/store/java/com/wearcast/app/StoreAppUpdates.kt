package com.wearcast.app

import android.content.Context
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.work.WorkManager

internal fun scheduleAppUpdates(context: Context) {
    // Remove persisted jobs if an installation previously used the GitHub edition.
    val work = WorkManager.getInstance(context)
    work.cancelUniqueWork("wearcast_app_updates_periodic")
    work.cancelUniqueWork("wearcast_app_updates_launch")
    work.cancelUniqueWork("wearcast_app_updates_download")
}

@Composable
internal fun AppUpdateDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("App updates") },
        text = { Text("Updates for this edition are managed through ${BuildConfig.DISTRIBUTION_CHANNEL}.") },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } }
    )
}
