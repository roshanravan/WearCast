package com.wearcast.app

import android.content.SharedPreferences
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import java.util.Locale
import kotlin.math.roundToInt

internal data class WearTypeSettings(
    val family: String = "System", val bodyScale: Float = 1f, val headingScale: Float = 1f,
    val bold: Boolean = false, val hex: String = "", val highContrast: Boolean = false
) {
    fun save(prefs: SharedPreferences) {
        prefs.edit().putString("type.family", family).putFloat("type.body", bodyScale)
            .putFloat("type.heading", headingScale).putBoolean("type.bold", bold)
            .putString("type.hex", hex).putBoolean("type.contrast", highContrast).apply()
    }

    companion object {
        fun read(prefs: SharedPreferences) = WearTypeSettings(
            prefs.getString("type.family", "System") ?: "System",
            prefs.getFloat("type.body", 1f).takeIf { it in .85f..1.5f } ?: 1f,
            prefs.getFloat("type.heading", 1f).takeIf { it in .85f..1.5f } ?: 1f,
            prefs.getBoolean("type.bold", false), prefs.getString("type.hex", "").orEmpty(),
            prefs.getBoolean("type.contrast", false)
        )
    }
}

internal fun WearTypeSettings.typography(base: Typography): Typography {
    val font = when (family) {
        "Sans serif" -> FontFamily.SansSerif
        "Serif" -> FontFamily.Serif
        "Monospace" -> FontFamily.Monospace
        else -> null
    }
    fun style(text: TextStyle, scale: Float) = text.copy(
        fontFamily = font ?: text.fontFamily, fontSize = text.fontSize * scale, lineHeight = text.lineHeight * scale,
        fontWeight = if (bold) FontWeight.Bold else text.fontWeight
    )
    return base.copy(
        displayLarge = style(base.displayLarge, headingScale), displayMedium = style(base.displayMedium, headingScale),
        displaySmall = style(base.displaySmall, headingScale), headlineLarge = style(base.headlineLarge, headingScale),
        headlineMedium = style(base.headlineMedium, headingScale), headlineSmall = style(base.headlineSmall, headingScale),
        titleLarge = style(base.titleLarge, headingScale), titleMedium = style(base.titleMedium, headingScale),
        titleSmall = style(base.titleSmall, headingScale), bodyLarge = style(base.bodyLarge, bodyScale),
        bodyMedium = style(base.bodyMedium, bodyScale), bodySmall = style(base.bodySmall, bodyScale),
        labelLarge = style(base.labelLarge, bodyScale), labelMedium = style(base.labelMedium, bodyScale),
        labelSmall = style(base.labelSmall, bodyScale)
    )
}

private fun colorFromHex(hex: String): Color? = hex.trim().removePrefix("#").takeIf {
    it.length == 6 && it.all { character -> character.digitToIntOrNull(16) != null }
}?.toIntOrNull(16)?.let { Color(it or 0xff000000.toInt()) }

internal fun WearTypeSettings.colorScheme(base: ColorScheme): ColorScheme {
    if (highContrast) {
        val contrast = listOf(Color.Black, Color.White).maxBy { ColorUtils.calculateContrast(it.toArgb(), base.surface.toArgb()) }
        return base.copy(onBackground = contrast, onSurface = contrast)
    }
    val custom = colorFromHex(hex)?.takeIf {
        ColorUtils.calculateContrast(it.toArgb(), base.surface.toArgb()) >= 4.5 &&
            ColorUtils.calculateContrast(it.toArgb(), base.background.toArgb()) >= 4.5
    } ?: return base
    return base.copy(onBackground = custom, onSurface = custom)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WearTypographyDialog(current: WearTypeSettings, onApply: (WearTypeSettings) -> Unit, onDismiss: () -> Unit) {
    var draft by remember { mutableStateOf(current) }
    val base = MaterialTheme.colorScheme
    val previewColors = draft.colorScheme(base)
    val invalid = draft.hex.isNotBlank() && !draft.highContrast &&
        colorFromHex(draft.hex)?.let { it != previewColors.onSurface } != false
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Typography") }, text = {
        Column(Modifier.heightIn(max = 450.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("System accessibility font scaling also applies.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("System", "Sans serif", "Serif", "Monospace").forEach { family ->
                    FilterChip(draft.family == family, { draft = draft.copy(family = family) }, { Text(family) })
                }
            }
            Text("Body and labels · ${(draft.bodyScale * 100).roundToInt()}%")
            Slider(draft.bodyScale, { draft = draft.copy(bodyScale = it) }, valueRange = .85f..1.5f)
            Text("Headings and temperature · ${(draft.headingScale * 100).roundToInt()}%")
            Slider(draft.headingScale, { draft = draft.copy(headingScale = it) }, valueRange = .85f..1.5f)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(draft.bold, { draft = draft.copy(bold = !draft.bold) }, { Text("Bold") })
                FilterChip(draft.highContrast, { draft = draft.copy(highContrast = !draft.highContrast) }, { Text("High contrast") })
                FilterChip(draft.hex.isBlank(), { draft = draft.copy(hex = "") }, { Text("Automatic text color") })
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Theme accent" to base.primary, "Warm accent" to base.tertiary).forEach { (label, color) ->
                    val hex = String.format(Locale.ROOT, "#%06X", color.toArgb() and 0xffffff)
                    FilterChip(draft.hex == hex, { draft = draft.copy(hex = hex) }, { Text(label) })
                }
            }
            OutlinedTextField(draft.hex, { draft = draft.copy(hex = it.take(7)) },
                label = { Text("Text color HEX") }, singleLine = true, isError = invalid,
                supportingText = { if (invalid) Text("Enter a six-digit color with sufficient contrast.") })
            MaterialTheme(colorScheme = previewColors, typography = draft.typography(Typography())) {
                Surface {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Typography preview", style = MaterialTheme.typography.titleLarge)
                        Text("18 °C", style = MaterialTheme.typography.displaySmall)
                        Text("Light layers for a mild afternoon")
                        Text("Forecast from cache", style = MaterialTheme.typography.bodySmall)
                        Text("Appearance settings", style = MaterialTheme.typography.labelLarge)
                        OutlinedButton(enabled = false, onClick = {}) { Text("Example button") }
                    }
                }
            }
            TextButton(onClick = { draft = WearTypeSettings() }) { Text("Reset typography") }
        }
    }, confirmButton = { Button(enabled = !invalid, onClick = { onApply(draft) }) { Text("Apply") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
