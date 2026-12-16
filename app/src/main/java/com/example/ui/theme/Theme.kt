package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StackForgeDarkScheme = darkColorScheme(
    primary = CyanElectric,
    onPrimary = Color(0xFF002026),
    primaryContainer = CyanMuted,
    onPrimaryContainer = CyanTextOnContainer,
    secondary = EmeraldPydantic,
    onSecondary = Color(0xFF002116),
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldTextOnContainer,
    tertiary = IndigoGenAi,
    onTertiary = Color(0xFF131144),
    tertiaryContainer = IndigoContainer,
    onTertiaryContainer = IndigoTextOnContainer,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceVariant,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = CoralError,
    onError = Color(0xFF420614),
    errorContainer = CoralContainer,
    onErrorContainer = Color(0xFFFFD9DF),
)

private val StackForgeLightScheme = lightColorScheme(
    primary = Color(0xFF00677B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCF5FF),
    onPrimaryContainer = Color(0xFF001F27),
    secondary = Color(0xFF047857),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF022C22),
    tertiary = Color(0xFF4F46E5),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0E7FF),
    onTertiaryContainer = Color(0xFF1E1B4B),
    background = Color(0xFFF4F7FB),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8EEF7),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
)

val StackForgeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun StackForgeTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) StackForgeDarkScheme else StackForgeLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = StackForgeTypography,
        shapes = StackForgeShapes,
        content = content
    )
}
