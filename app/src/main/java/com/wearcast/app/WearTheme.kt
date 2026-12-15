package com.wearcast.app

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat

private val light = lightColorScheme(
    primary = Color(0xFF205B50), onPrimary = Color.White,
    primaryContainer = Color(0xFFCBEDE1), onPrimaryContainer = Color(0xFF12382F),
    secondary = Color(0xFF456358), secondaryContainer = Color(0xFFD4E8DC), onSecondaryContainer = Color(0xFF18372D),
    tertiary = Color(0xFF70562D), tertiaryContainer = Color(0xFFFBE7C7), onTertiaryContainer = Color(0xFF39290C),
    background = Color(0xFFF5F9F6), surface = Color(0xFFF5F9F6), onSurface = Color(0xFF182420),
    surfaceVariant = Color(0xFFE1ECE6), onSurfaceVariant = Color(0xFF344A42),
    surfaceContainerHighest = Color(0xFFE1ECE6), outline = Color(0xFF62786D)
)

private val night = darkColorScheme(
    primary = Color(0xFFA4D3C2), onPrimary = Color(0xFF153E33),
    primaryContainer = Color(0xFF233F36), onPrimaryContainer = Color(0xFFD3F4E7),
    secondary = Color(0xFFB5CEC2), secondaryContainer = Color(0xFF354B41), onSecondaryContainer = Color(0xFFDEEFE7),
    tertiary = Color(0xFFE4C38D), tertiaryContainer = Color(0xFF473616), onTertiaryContainer = Color(0xFFF6E2BC),
    background = Color(0xFF131D19), surface = Color(0xFF131D19), onSurface = Color(0xFFE5EEE9),
    surfaceVariant = Color(0xFF263832), onSurfaceVariant = Color(0xFFC3D4CB),
    surfaceContainerHighest = Color(0xFF293A33), outline = Color(0xFF92AA9E)
)

@Composable
internal fun ComponentActivity.WearTheme(
    mode: String, dynamic: Boolean, type: WearTypeSettings = WearTypeSettings(), content: @Composable () -> Unit
) {
    val amoled = mode == "amoled"
    val systemDark = isSystemInDarkTheme()
    val dark = amoled || mode == "dark" || mode == "system" && systemDark
    val colors = when {
        amoled -> night.copy(background = Color.Black, surface = Color.Black)
        dynamic && Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
        dark -> night
        else -> light
    }
    SideEffect {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
        window.isNavigationBarContrastEnforced = false
    }
    MaterialTheme(colorScheme = type.colorScheme(colors), typography = type.typography(Typography()), content = content)
}
