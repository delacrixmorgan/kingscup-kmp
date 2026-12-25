package com.delacrixmorgan.kingscup.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.delacrixmorgan.kingscup.data.preferences.model.ThemePreference
import com.delacrixmorgan.kingscup.theme.color.LocalLoudColors
import com.delacrixmorgan.kingscup.theme.color.LoudColors

@Composable
fun AppTheme(
    theme: ThemePreference = ThemePreference.Default,
    isSystemDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val isDark = when (theme) {
        ThemePreference.System -> isSystemDark
        ThemePreference.Light -> false
        ThemePreference.Dark -> true
    }
    MaterialTheme(colorScheme = if (isDark) DarkScheme else LightScheme, typography = AppTypography) {
        CompositionLocalProvider(
            LocalLoudColors provides if (isDark) LoudColors.Dark else LoudColors.Light,
            content = content,
        )
    }
}

private val DarkScheme = darkColorScheme().with(LoudColors.Dark)
private val LightScheme = lightColorScheme().with(LoudColors.Light)

/** So the few Material components, such as those in the style guide, match the rest of the app. */
private fun ColorScheme.with(colors: LoudColors): ColorScheme = copy(
    primary = colors.mainButton,
    onPrimary = colors.onMainButton,
    secondaryContainer = colors.selected,
    onSecondaryContainer = colors.onSelected,
    background = colors.table.upper,
    onBackground = colors.onTable,
    surface = colors.sheet,
    onSurface = colors.onTable,
    surfaceVariant = colors.sheetRow,
    onSurfaceVariant = colors.onTable,
    surfaceContainerLow = colors.sheetRow,
    surfaceContainer = colors.sheetRow,
    surfaceContainerHigh = colors.sheetRow,
    outline = colors.outline,
    outlineVariant = colors.outline,
)
