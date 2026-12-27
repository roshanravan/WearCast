package com.wearcast.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal enum class SettingsArea(val label: String, val summary: String, val icon: Int, val keywords: String = "") {
    LOCATIONS("Locations", "Saved cities, default city and current location", R.drawable.wc_pin),
    WEATHER("Weather Intelligence", "Forecast sources, visual Weather Details, air quality, advisory and alerts", R.drawable.wc_overcast, "weather snapshot pressure humidity pollen sun moon wind astronomy forecast aqi environmental advisory source"),
    COMFORT("Personal comfort", "Temperature sensitivity, daily lifestyle, exposure, styles, coverage and protective audience", R.drawable.wc_cold, "lifestyle driving indoors outdoors commuting office transit exposure audience environmental gear respirator"),
    APPEARANCE("Personalization Center", "Theme, wallpaper colors, units and dashboard detail", R.drawable.wc_sun,
        "appearance setup home navigation floating classic menu light dark mode system amoled celsius fahrenheit font typography weather snapshot"),
    AI("AI Intelligence Center", "Optional providers, models and privacy", R.drawable.wc_camera),
    WARDROBE("Wardrobe and profiles", "Local profiles, clothing recommendations and saved outfits", R.drawable.wc_shirt),
    TRAVEL("Travel packing", "Destinations, travelers, laundry and checklists", R.drawable.wc_pack),
    WIDGETS("Widgets and KWGT", "Native widget setup and optional data bridge", R.drawable.wc_gear),
    NOTIFICATIONS("Notifications", "Daily clothing advice and WearCast Live", R.drawable.wc_clock, "studio smart alerts reminder morning interval"),
    PRIVACY("Privacy and data", "Data use, licenses and privacy policy", R.drawable.wc_protection),
    BACKUP("Backup and restore", "Export JSON or restore settings and encrypted credentials, or manage wardrobe files and photos", R.drawable.wc_share),
    SUPPORT("Help & Support", "Tutorials, feedback and developer contact", R.drawable.wc_info),
    ABOUT(UpdateManager.aboutAreaLabel, "Version, credits and distribution channel", R.drawable.wc_info, UpdateManager.aboutAreaKeywords)
}

internal fun settingsSearch(query: String): List<SettingsArea> {
    val terms = query.trim().split(Regex("\\s+")).filter(String::isNotEmpty)
    return SettingsArea.entries.filter { area ->
        val content = "${area.label} ${area.summary} ${area.keywords}"
        terms.all { content.contains(it, ignoreCase = true) }
    }
}

@Composable
internal fun SettingsDirectory(query: String, onQuery: (String) -> Unit, detail: (SettingsArea) -> String?,
                               onOpen: (SettingsArea) -> Unit) {
    Text("Settings", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
    OutlinedTextField(
        query, onQuery, Modifier.fillMaxWidth(), label = { Text("Search settings") },
        leadingIcon = { WearIcon(R.drawable.wc_search) }, singleLine = true
    )
    val areas = settingsSearch(query)
    if (areas.isEmpty()) Text("No matching settings. Try a city, theme or feature name.")
    areas.forEach { area ->
        Surface(
            onClick = { onOpen(area) }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                Modifier.heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WearIcon(area.icon, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text(area.label, style = MaterialTheme.typography.titleSmall)
                    Text(area.summary, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    detail(area)?.let { value ->
                        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                androidx.compose.foundation.layout.Box(Modifier.rotate(-90f)) {
                    WearIcon(R.drawable.wc_chevron, size = 16, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
