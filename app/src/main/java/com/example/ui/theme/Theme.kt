package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val JobPulseLightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = IndigoSoft,
    onPrimaryContainer = IndigoPrimaryDark,
    secondary = TextSecondary,
    onSecondary = SurfaceWhite,
    secondaryContainer = SurfaceSubtle,
    onSecondaryContainer = TextPrimary,
    tertiary = StatusSuccess,
    onTertiary = SurfaceWhite,
    background = BackgroundCanvas,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = SurfaceWhite,
    surfaceContainerLow = SurfaceWhite,
    surfaceContainer = SurfaceWhite,
    surfaceContainerHigh = SurfaceSubtle,
    surfaceContainerHighest = SurfaceSubtle,
    outline = BorderHairline,
    outlineVariant = BorderSoft,
    error = StatusError,
    onError = SurfaceWhite,
    errorContainer = StatusErrorSoft,
    onErrorContainer = StatusError,
)

val JobPulseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
fun JobPulseTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = JobPulseLightColorScheme,
        typography = AppTypography,
        shapes = JobPulseShapes,
        content = content,
    )
}
