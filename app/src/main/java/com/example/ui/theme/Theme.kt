package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0B2E59),
    onPrimaryContainer = Color(0xFFD6EAFF),
    secondary = EmeraldForge,
    onSecondary = Color(0xFF03261C),
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = EmeraldForge,
    tertiary = IndigoSpark,
    onTertiary = Color(0xFF10153A),
    background = ObsidianBg,
    onBackground = SlateTextPrimary,
    surface = ObsidianSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerLowest = ObsidianFieldWell,
    surfaceContainerLow = ObsidianSurfaceElevated,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = CoralError,
    onError = Color(0xFF3A0612),
    errorContainer = CoralContainerDark,
    onErrorContainer = CoralError
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricBlueDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8ECFF),
    onPrimaryContainer = Color(0xFF042B59),
    secondary = EmeraldDeep,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = Color(0xFF023E2A),
    tertiary = IndigoSpark,
    onTertiary = Color.White,
    background = DaylightBg,
    onBackground = InkTextPrimary,
    surface = DaylightSurface,
    onSurface = InkTextPrimary,
    surfaceVariant = DaylightSurfaceElevated,
    onSurfaceVariant = InkTextSecondary,
    surfaceContainerLowest = DaylightSurface,
    surfaceContainerLow = DaylightSurface,
    surfaceContainer = DaylightSurfaceElevated,
    surfaceContainerHigh = Color(0xFFDFE7F2),
    outline = DaylightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = CoralDeep,
    onError = Color.White,
    errorContainer = CoralContainerLight,
    onErrorContainer = Color(0xFF4C0519)
)

val KaladaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KaladaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KaladaTypography,
        shapes = KaladaShapes,
        content = content
    )
}
