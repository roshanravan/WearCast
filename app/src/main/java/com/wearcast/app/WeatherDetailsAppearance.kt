@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.wearcast.app

import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp

enum class WeatherDetailsMode(val label: String, val summary: String) {
    COMPACT("Compact", "Icons and essential measurements; tap sections to expand"),
    VISUAL("Visual", "Gauges, charts, compass, solar arc, lunar disc and advisory cards (default)"),
    PROFESSIONAL("Professional", "Full visuals plus every supported numerical field and source metadata")
}

enum class WeatherDetailSection(val label: String, val pinnedLast: Boolean = false) {
    TEMPERATURE("Temperature & comfort"),
    WIND("Wind intelligence"),
    RAIN_SNOW("Rain & snow"),
    ATMOSPHERE("Atmospheric conditions"),
    AIR_QUALITY("Air quality & pollution"),
    POLLEN("Pollen intelligence"),
    ADVISORY("Environmental advisory & gear"),
    SUN_UV("Sun, daylight & UV"),
    MOON("Moon intelligence"),
    ACTIVITY_WINDOW("Better outdoor window"),
    WARNINGS("Official warnings"),
    SOURCE_PLUS("Source+", pinnedLast = true)
}

data class WeatherDetailsSettings(
    val mode: WeatherDetailsMode = WeatherDetailsMode.VISUAL,
    val customOrder: List<WeatherDetailSection> = defaultOrder,
    val animationsEnabled: Boolean = true,
    val collapsed: Set<WeatherDetailSection> = setOf(WeatherDetailSection.SOURCE_PLUS)
) {
    /**
     * Source+ is ALWAYS pinned to the final position in every mode and custom order.
     */
    fun orderedSections(): List<WeatherDetailSection> {
        val reorderable = customOrder.filterNot { it.pinnedLast }
        val missing = defaultOrder.filterNot { it.pinnedLast || it in reorderable }
        return (reorderable + missing).distinct() + WeatherDetailSection.SOURCE_PLUS
    }

    fun moveSection(section: WeatherDetailSection, delta: Int): WeatherDetailsSettings {
        if (section.pinnedLast) return this
        val movable = orderedSections().filterNot { it.pinnedLast }.toMutableList()
        val index = movable.indexOf(section)
        if (index < 0) return this
        val target = (index + delta).coerceIn(0, movable.lastIndex)
        if (index == target) return this
        movable.add(target, movable.removeAt(index))
        return copy(customOrder = movable + WeatherDetailSection.SOURCE_PLUS)
    }

    fun toggleCollapsed(section: WeatherDetailSection): WeatherDetailsSettings =
        copy(collapsed = if (section in collapsed) collapsed - section else collapsed + section)

    fun save(prefs: SharedPreferences) {
        prefs.edit()
            .putString("weatherDetails.mode", mode.name)
            .putString("weatherDetails.order", orderedSections().joinToString("|") { it.name })
            .putBoolean("weatherDetails.animations", animationsEnabled)
            .putStringSet("weatherDetails.collapsed", collapsed.map { it.name }.toSet())
            .apply()
    }

    companion object {
        val defaultOrder: List<WeatherDetailSection> = WeatherDetailSection.entries.toList()

        fun read(prefs: SharedPreferences): WeatherDetailsSettings {
            val mode = WeatherDetailsMode.entries.firstOrNull { it.name == prefs.getString("weatherDetails.mode", null) }
                ?: WeatherDetailsMode.VISUAL
            val parsedOrder = prefs.getString("weatherDetails.order", null)
                ?.split("|")
                ?.mapNotNull { token -> WeatherDetailSection.entries.firstOrNull { it.name == token } }
                ?.filterNot { it.pinnedLast }
                .orEmpty()
            val fullOrder = (parsedOrder + defaultOrder.filterNot { it.pinnedLast }).distinct() + WeatherDetailSection.SOURCE_PLUS
            val animations = prefs.getBoolean("weatherDetails.animations", true)
            val savedCollapsed = prefs.getStringSet("weatherDetails.collapsed", null)
            val collapsed = if (savedCollapsed == null) {
                setOf(WeatherDetailSection.SOURCE_PLUS)
            } else {
                savedCollapsed.mapNotNull { token -> WeatherDetailSection.entries.firstOrNull { it.name == token } }.toSet()
            }
            return WeatherDetailsSettings(mode, fullOrder, animations, collapsed)
        }
    }
}

internal fun Context.prefersReducedMotion(): Boolean = runCatching {
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}.getOrDefault(false)

@Composable
internal fun WeatherDetailsAppearanceEditor(
    settings: WeatherDetailsSettings,
    onChange: (WeatherDetailsSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Weather Details display mode", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WeatherDetailsMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.mode == mode,
                    onClick = { onChange(settings.copy(mode = mode)) },
                    label = { Text(mode.label) }
                )
            }
        }
        Text(settings.mode.summary, style = MaterialTheme.typography.bodySmall)
        FilterChip(
            selected = settings.animationsEnabled,
            onClick = { onChange(settings.copy(animationsEnabled = !settings.animationsEnabled)) },
            label = { Text("Subtle visual transitions (respects system reduced motion)") }
        )
        Text("Section order (Source+ is always pinned last)", style = MaterialTheme.typography.titleSmall)
        val sections = settings.orderedSections()
        val movableLastIndex = sections.indexOfLast { !it.pinnedLast }
        sections.forEachIndexed { index, section ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (section.pinnedLast) "${section.label} (always last)" else section.label,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (!section.pinnedLast) {
                    IconButton(onClick = { onChange(settings.moveSection(section, -1)) }, modifier = Modifier.minimumInteractiveComponentSize().sizeIn(minWidth = 48.dp, minHeight = 48.dp), enabled = index > 0) {
                        WearIcon(R.drawable.wc_up, "Move ${section.label} up")
                    }
                    IconButton(onClick = { onChange(settings.moveSection(section, 1)) }, modifier = Modifier.minimumInteractiveComponentSize().sizeIn(minWidth = 48.dp, minHeight = 48.dp), enabled = index < movableLastIndex) {
                        Box(Modifier.rotate(180f)) { WearIcon(R.drawable.wc_up, "Move ${section.label} down") }
                    }
                }
            }
        }
        TextButton(onClick = { onChange(WeatherDetailsSettings()) }) {
            Text("Reset Weather Details layout")
        }
    }
}
