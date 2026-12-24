package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NovaDarkColorScheme = darkColorScheme(
    primary = NovaCyan,
    onPrimary = NovaObsidian,
    primaryContainer = NovaCobalt,
    onPrimaryContainer = NovaTextPrimary,
    secondary = NovaElectricBlue,
    onSecondary = NovaTextPrimary,
    secondaryContainer = NovaSurfaceElevated,
    onSecondaryContainer = NovaCyanSoft,
    tertiary = NovaSuccess,
    onTertiary = NovaObsidian,
    background = NovaObsidian,
    onBackground = NovaTextPrimary,
    surface = NovaDeepNavy,
    onSurface = NovaTextPrimary,
    surfaceVariant = NovaSurface,
    onSurfaceVariant = NovaTextSecondary,
    outline = NovaGlassBorder,
    outlineVariant = NovaGlassBorderSubtle,
    error = NovaDanger,
    onError = NovaTextPrimary
)

private val NovaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun NovaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NovaDarkColorScheme,
        typography = AppTypography,
        shapes = NovaShapes,
        content = content
    )
}
