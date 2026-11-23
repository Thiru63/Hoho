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

private val LightColorScheme = lightColorScheme(
    primary = HoHoOrange,
    onPrimary = Color.White,
    primaryContainer = HoHoOrangeContainer,
    onPrimaryContainer = HoHoOnOrangeContainer,
    secondary = HoHoGreen,
    onSecondary = Color.White,
    secondaryContainer = HoHoGreenContainer,
    onSecondaryContainer = HoHoOnGreenContainer,
    tertiary = HoHoBlue,
    onTertiary = Color.White,
    tertiaryContainer = HoHoBlueContainer,
    onTertiaryContainer = HoHoOnBlueContainer,
    error = HoHoRed,
    onError = Color.White,
    errorContainer = HoHoRedContainer,
    onErrorContainer = Color(0xFF5A0A0A),
    background = WarmBackgroundLight,
    onBackground = WarmInkLight,
    surface = WarmSurfaceLight,
    onSurface = WarmInkLight,
    surfaceVariant = WarmSurfaceVariantLight,
    onSurfaceVariant = WarmInkSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = WarmSurfaceLight,
    surfaceContainer = WarmSurfaceContainerLight,
    surfaceContainerHigh = WarmSurfaceVariantLight,
    outline = WarmOutlineLight,
    outlineVariant = Color(0xFFEDE6DA)
)

private val DarkColorScheme = darkColorScheme(
    primary = HoHoOrangeLight,
    onPrimary = Color(0xFF3E1800),
    primaryContainer = Color(0xFF6B2D00),
    onPrimaryContainer = HoHoOrangeContainer,
    secondary = HoHoGreenLight,
    onSecondary = Color(0xFF063304),
    secondaryContainer = Color(0xFF154E12),
    onSecondaryContainer = HoHoGreenContainer,
    tertiary = Color(0xFF66B2FF),
    onTertiary = Color(0xFF002B5C),
    tertiaryContainer = Color(0xFF0B3F7A),
    onTertiaryContainer = HoHoBlueContainer,
    error = Color(0xFFFF8A80),
    onError = Color(0xFF5A0A0A),
    errorContainer = Color(0xFF6B1515),
    onErrorContainer = HoHoRedContainer,
    background = WarmBackgroundDark,
    onBackground = WarmInkDark,
    surface = WarmSurfaceDark,
    onSurface = WarmInkDark,
    surfaceVariant = WarmSurfaceVariantDark,
    onSurfaceVariant = WarmInkSecondaryDark,
    surfaceContainerLowest = Color(0xFF110E0B),
    surfaceContainerLow = WarmSurfaceDark,
    surfaceContainer = WarmSurfaceContainerDark,
    surfaceContainerHigh = WarmSurfaceVariantDark,
    outline = WarmOutlineDark,
    outlineVariant = Color(0xFF342C24)
)

val HoHoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HoHoTenantTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = HoHoShapes,
        content = content
    )
}
