// Hallmark · pre-emit critique: P5 H5 E4 S5 R5 V5
// Hallmark · route: custom (bespoke) · fingerprint: Smart Bin Cutaway / Appliance Control
// design-system: design.md · designed-as-app

package com.datn.thungracthongminh.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val InstrumentLightColors = lightColorScheme(
    primary = InstrumentLightPrimary,
    onPrimary = InstrumentLightOnPrimary,
    primaryContainer = InstrumentLightPrimaryContainer,
    onPrimaryContainer = InstrumentLightOnPrimaryContainer,
    secondary = InstrumentLightSecondary,
    onSecondary = InstrumentLightOnSecondary,
    secondaryContainer = InstrumentLightSecondaryContainer,
    onSecondaryContainer = InstrumentLightOnSecondaryContainer,
    tertiary = StatusGreen,
    onTertiary = InstrumentLightOnPrimary,
    background = InstrumentLightBackground,
    onBackground = InstrumentLightText,
    surface = InstrumentLightSurface,
    onSurface = InstrumentLightText,
    surfaceVariant = InstrumentLightSurfaceMuted,
    onSurfaceVariant = InstrumentLightTextMuted,
    outline = InstrumentLightOutline,
    outlineVariant = InstrumentLightBorder,
    error = StatusRed,
    onError = InstrumentLightOnPrimary,
    surfaceTint = InstrumentLightPrimary
)

private val InstrumentDarkColors = darkColorScheme(
    primary = InstrumentDarkPrimary,
    onPrimary = InstrumentDarkOnPrimary,
    primaryContainer = InstrumentDarkPrimaryContainer,
    onPrimaryContainer = InstrumentDarkOnPrimaryContainer,
    secondary = InstrumentDarkSecondary,
    onSecondary = InstrumentDarkOnSecondary,
    secondaryContainer = InstrumentDarkSecondaryContainer,
    onSecondaryContainer = InstrumentDarkOnSecondaryContainer,
    tertiary = StatusGreenDark,
    onTertiary = InstrumentDarkBackground,
    background = InstrumentDarkBackground,
    onBackground = InstrumentDarkText,
    surface = InstrumentDarkSurface,
    onSurface = InstrumentDarkText,
    surfaceVariant = InstrumentDarkSurfaceMuted,
    onSurfaceVariant = InstrumentDarkTextMuted,
    outline = InstrumentDarkOutline,
    outlineVariant = InstrumentDarkBorder,
    error = StatusRedDark,
    onError = InstrumentDarkBackground,
    surfaceTint = InstrumentDarkPrimary
)

private val InstrumentShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun ThungRacThongMinhTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) InstrumentDarkColors else InstrumentLightColors,
        typography = AppTypography,
        shapes = InstrumentShapes,
        content = content
    )
}
