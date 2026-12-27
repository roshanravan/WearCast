package com.wearcast.app

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable

internal object UpdateManager {
    const val supportsInAppUpdates: Boolean = false
    const val aboutAreaLabel: String = "About"
    const val aboutAreaKeywords: String = "version license channel"

    fun schedule(context: Context) {
        scheduleAppUpdates(context)
    }

    fun shouldOpenFromIntent(intent: Intent?): Boolean = false

    @Composable
    fun AboutButton(onClick: () -> Unit) {}

    @Composable
    fun DialogHost(open: Boolean, onClose: () -> Unit) {}
}
