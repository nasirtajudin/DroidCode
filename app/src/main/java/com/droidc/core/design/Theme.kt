package com.droidc.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light"),
    AMOLED("AMOLED");

    companion object {
        fun fromName(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

private fun dcScheme(c: DcColors, dark: Boolean) = (
    if (dark) darkColorScheme() else lightColorScheme()
    ).copy(
    primary = c.primary,
    onPrimary = c.onPrimary,
    primaryContainer = c.bluewash,
    onPrimaryContainer = c.accent,
    secondary = c.sub,
    onSecondary = c.bg,
    tertiary = c.violet,
    onTertiary = c.bg,
    background = c.bg,
    onBackground = c.ink,
    surface = c.bg,
    onSurface = c.ink,
    surfaceVariant = c.raised,
    onSurfaceVariant = c.sub,
    surfaceContainerLowest = c.code,
    surfaceContainerLow = c.surface,
    surfaceContainer = c.raised,
    surfaceContainerHigh = c.hover,
    surfaceContainerHighest = c.hover,
    outline = c.line,
    outlineVariant = c.line,
    error = c.red,
    onError = Color(0xFF3A1414),
)

@Composable
fun DroidCodeTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        else -> true
    }
    val dc = when (mode) {
        ThemeMode.LIGHT -> LightDcColors
        ThemeMode.AMOLED -> AmoledDcColors
        else -> if (dark) DarkDcColors else LightDcColors
    }
    CompositionLocalProvider(LocalDcColors provides dc) {
        MaterialTheme(
            colorScheme = dcScheme(dc, dark),
            typography = DcTypography,
            shapes = DcShapes,
            content = content,
        )
    }
}
