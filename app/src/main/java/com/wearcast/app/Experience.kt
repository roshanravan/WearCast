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
