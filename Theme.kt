package com.madblocker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.madblocker.data.model.ThemeMode

private val DarkColors = darkColorScheme(
    primary = MbTealAccent,
    onPrimary = MbBackgroundDark,
    secondary = MbTealMuted,
    onSecondary = MbLightText,
    background = MbBackgroundDark,
    onBackground = MbLightText,
    surface = MbSurfaceDark,
    onSurface = MbLightText,
    surfaceVariant = MbBackgroundDarkElevated,
    onSurfaceVariant = MbNeutralText,
    outline = MbSurfaceDarkBorder,
    error = MbError,
    onError = MbBackgroundDark
)

private val LightColors = lightColorScheme(
    primary = MbTealLightMode,
    onPrimary = MbSurfaceLight,
    secondary = MbTealMuted,
    onSecondary = MbSurfaceLight,
    background = MbBackgroundLight,
    onBackground = MbTextDark,
    surface = MbSurfaceLight,
    onSurface = MbTextDark,
    surfaceVariant = MbBackgroundLight,
    onSurfaceVariant = MbNeutralText,
    outline = MbSurfaceLightBorder,
    error = MbError,
    onError = MbSurfaceLight
)

@Composable
fun MadBlockerTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val colorScheme = if (themeMode == ThemeMode.DARK) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MadBlockerTypography,
        content = content
    )
}
