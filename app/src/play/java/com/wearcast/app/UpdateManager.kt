package com.wearcast.app

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable

/**
 * Clean no-op update manager for the Google Play edition.
 * All app updates are managed exclusively through Google Play; zero self-update or installer logic compiles into Play.
 */
internal object UpdateManager {
    const val supportsInAppUpdates: Boolean = false
    const val aboutAreaLabel: String = "About"
    const val aboutAreaKeywords: String = "version license channel"

    fun schedule(context: Context) {
        // Intentional no-op on Google Play.
    }

    fun shouldOpenFromIntent(intent: Intent?): Boolean = false

    @Composable
    fun AboutButton(onClick: () -> Unit) {
        // Intentional no-op on Google Play.
    }

    @Composable
    fun DialogHost(open: Boolean, onClose: () -> Unit) {
        // Intentional no-op on Google Play.
    }
}
