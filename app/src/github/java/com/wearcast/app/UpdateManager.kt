package com.wearcast.app

import android.content.Context
import android.content.Intent
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

internal object UpdateManager {
    const val supportsInAppUpdates: Boolean = true
    const val aboutAreaLabel: String = "About and updates"
    const val aboutAreaKeywords: String = "app installer APK"

    fun schedule(context: Context) {
        scheduleAppUpdates(context)
    }

    fun shouldOpenFromIntent(intent: Intent?): Boolean =
        intent?.getBooleanExtra("openAppUpdates", false) == true

    @Composable
    fun AboutButton(onClick: () -> Unit) {
        Button(onClick = onClick) { Text("App updates") }
    }

    @Composable
    fun DialogHost(open: Boolean, onClose: () -> Unit) {
        if (open) AppUpdateDialog(onClose)
    }
}
