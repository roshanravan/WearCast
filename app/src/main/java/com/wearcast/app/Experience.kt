@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.wearcast.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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
        IconButton({ open = true }) { Text("⋮", style = MaterialTheme.typography.headlineMedium) }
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
