package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RiyaDarkColorScheme = darkColorScheme(
    primary = RiyaCyan,
    onPrimary = RiyaObsidian,
    primaryContainer = RiyaCyanContainerDark,
    onPrimaryContainer = RiyaCyanGlow,
    secondary = RiyaOrchid,
    onSecondary = RiyaObsidian,
    secondaryContainer = RiyaOrchidContainerDark,
    onSecondaryContainer = RiyaTextPrimaryDark,
    tertiary = RiyaPearl,
    onTertiary = RiyaObsidian,
    background = RiyaObsidian,
    onBackground = RiyaTextPrimaryDark,
    surface = RiyaMidnight,
    onSurface = RiyaTextPrimaryDark,
    surfaceVariant = RiyaSlate,
    onSurfaceVariant = RiyaTextSecondaryDark,
    surfaceContainerLowest = RiyaObsidian,
    surfaceContainerLow = RiyaMidnight,
    surfaceContainer = RiyaSlate,
    surfaceContainerHigh = RiyaSlateElevated,
    outline = RiyaOutlineDark,
    outlineVariant = Color(0xFF1F2B47),
    error = RiyaRose,
    onError = RiyaObsidian,
    errorContainer = RiyaRoseContainer,
    onErrorContainer = RiyaTextPrimaryDark,
)

private val RiyaLightColorScheme = lightColorScheme(
    primary = RiyaCyanDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF6D28D9),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF3B0764),
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    background = RiyaLightBackground,
    onBackground = RiyaLightTextPrimary,
    surface = RiyaLightSurface,
    onSurface = RiyaLightTextPrimary,
    surfaceVariant = RiyaLightSurfaceVariant,
    onSurfaceVariant = RiyaLightTextSecondary,
    outline = RiyaLightOutline,
    error = Color(0xFFBE123C),
    onError = Color.White,
)

private val RiyaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun RiyaTheme(
    darkTheme: Boolean = true, // Riya defaults to its signature Obsidian dark cockpit aesthetic
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme || isSystemInDarkTheme()) {
        RiyaDarkColorScheme
    } else {
        RiyaLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RiyaTypography,
        shapes = RiyaShapes,
        content = content,
    )
}
