@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.wearcast.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import android.content.SharedPreferences
import androidx.compose.ui.unit.dp

internal val panelShape = RoundedCornerShape(24.dp)
internal val sectionGap = Arrangement.spacedBy(12.dp)

@Composable
internal fun Choices(label: String, options: List<String>, value: String, select: (String) -> Unit) {
    Text(label, style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { choice ->
            FilterChip(choice == value, { select(choice) }, { Text(choice) }, Modifier.heightIn(min = 48.dp))
        }
    }
}

internal val destinations = mapOf("Home" to R.drawable.wc_home, "Activities" to R.drawable.wc_hike,
    "Wardrobe" to R.drawable.wc_shirt, "Travel" to R.drawable.wc_pack)

@Composable
internal fun DestinationMenu(select: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }, Modifier.semantics { contentDescription = "Navigation menu" }) { Text("⋮", style = MaterialTheme.typography.headlineMedium) }
        DropdownMenu(open, { open = false }) {
            destinations.forEach { (name, icon) ->
                DropdownMenuItem({ Text(name) }, { open = false; select(name) }, leadingIcon = { WearIcon(icon) })
            }
        }
    }
}

@Composable
internal fun Destinations(style: String, page: String, select: (String) -> Unit) {
    val floating = style == "Floating"
    Surface(Modifier.fillMaxWidth().padding(bottom = if (floating) 8.dp else 0.dp),
        shape = if (floating) panelShape else androidx.compose.ui.graphics.RectangleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = if (floating) 4.dp else 0.dp) {
        BoxWithConstraints {
            val labels = maxWidth >= 340.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale
            Row {
                destinations.forEach { (name, icon) ->
                    NavigationBarItem(page == name, { select(name) }, { WearIcon(icon, if (labels) null else name) },
                        label = if (labels) {{ Text(name, style = MaterialTheme.typography.labelSmall) }} else null)
                }
            }
        }
    }
}

@Composable
internal fun NavigationChoices(nav: String, change: (String) -> Unit) {
    Choices("Navigation", listOf("Floating","Classic","Three-dot menu"),nav,change)
    var sample by remember { mutableStateOf("Home") }
    Text("Preview · $sample", style = MaterialTheme.typography.labelLarge)
    if (nav == "Three-dot menu") DestinationMenu { sample = it } else Destinations(nav,sample) { sample = it }
}

internal val sections = listOf("Metrics", "Plan Your Day", "Next 24 hours", "Upcoming Forecast")
internal val dashboards = listOf("Minimal", "Balanced", "Comprehensive", "Custom")

internal data class Dashboard(
    val mode: String = "Balanced",
    val order: List<String> = sections,
    val hidden: Set<String> = emptySet(),
    val folded: Set<String> = emptySet()
) {
    val visible get() = when (mode) {
        "Minimal" -> sections.take(1)
        "Custom" -> order - hidden
        else -> sections
    }

    fun save(prefs: SharedPreferences) {
        prefs.edit().putString("home.mode", mode).putString("home.order", order.joinToString("|"))
            .putStringSet("home.hidden", hidden).putStringSet("home.folded", folded).apply()
    }

    companion object {
        fun read(prefs: SharedPreferences) = Dashboard(
            prefs.getString("home.mode", null)?.takeIf { it in dashboards } ?: "Balanced",
            (prefs.getString("home.order", "").orEmpty().split("|").filter { it in sections } + sections).distinct(),
            prefs.getStringSet("home.hidden", null).orEmpty().toSet(),
            prefs.getStringSet("home.folded", null).orEmpty().toSet()
        )
    }
}

@Composable
internal fun FieldOrder(order: List<String>, hidden: Set<String>, update: (List<String>, Set<String>) -> Unit) {
    order.forEachIndexed { index, name ->
        key(name) {
            fun move(offset: Int) {
                val target = (index + offset).coerceIn(order.indices)
                if (index != target) update(order.toMutableList().apply { add(target, removeAt(index)) }, hidden)
            }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                FilterChip(name !in hidden, {
                    update(order, if (name in hidden) hidden - name else hidden + name)
                }, { Text(name) }, Modifier.weight(1f))
                Text("≡", Modifier.pointerInput(order, hidden) {
                    var dy = 0f
                    detectVerticalDragGestures(onDragStart = { dy = 0f },
                        onDragEnd = { move(kotlin.math.round(dy / size.height).toInt()) }) { change, distance ->
                        change.consume()
                        dy += distance
                    }
                }.padding(16.dp))
                IconButton({ move(-1) }, enabled = index > 0) { WearIcon(R.drawable.wc_up, "Move $name up") }
                IconButton({ move(1) }, enabled = index < order.lastIndex) { Box(Modifier.rotate(180f)) { WearIcon(R.drawable.wc_up, "Move $name down") } }
            }
        }
    }
}

@Composable
internal fun DashboardEditor(home: Dashboard, change: (Dashboard) -> Unit) {
    Choices("Home dashboard", dashboards, home.mode) { change(home.copy(mode = it)) }
    Text((listOf("What to Wear Now") + home.visible).joinToString(" → "))
    if (home.mode == "Custom") {
        Text("Tap a section to show or hide it. Drag ≡ or use the arrows to move it.")
        FieldOrder(home.order, home.hidden) { order, hidden -> change(home.copy(order = order, hidden = hidden)) }
    }
    TextButton({ change(Dashboard()) }) { Text("Reset dashboard") }
}

internal val LocalIllustrations = compositionLocalOf { true }
internal val LocalMph = compositionLocalOf { false }

internal fun needsSetup(installed: Long, updated: Long, hasCities: Boolean, keys: Set<String>) =
    installed == updated && !hasCities && keys.none {
        it in setOf("theme", "mode", "fahrenheit", "displayMode", "notify", "wardrobeProfile", "setup.step")
    }
