package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.core.model.AppThemeMode
import com.example.core.model.RgbMode

val LocalRgbMode = staticCompositionLocalOf { RgbMode.CRIMSON_PULSE }

val XtsShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

private val OledColorScheme = darkColorScheme(
    primary = XtsCrimson,
    onPrimary = XtsWhite,
    primaryContainer = XtsCrimsonContainer,
    onPrimaryContainer = XtsCrimsonBright,
    secondary = XtsCyan,
    onSecondary = XtsPitchBlack,
    secondaryContainer = XtsSurfaceElevated,
    onSecondaryContainer = XtsWhite,
    tertiary = XtsMagenta,
    onTertiary = XtsWhite,
    background = XtsPitchBlack,
    onBackground = XtsWhite,
    surface = XtsSurface,
    onSurface = XtsWhite,
    surfaceVariant = XtsSurfaceElevated,
    onSurfaceVariant = XtsMutedText,
    outline = XtsOutline,
    outlineVariant = XtsSurfaceHighest,
    error = XtsRed,
    onError = XtsWhite
)

private val CarbonColorScheme = OledColorScheme.copy(
    background = XtsCarbonBg,
    surface = XtsCarbonSurface,
    surfaceVariant = XtsCrimsonContainer.copy(alpha = 0.65f)
)

private val SlateColorScheme = OledColorScheme.copy(
    background = XtsSlateBg,
    surface = XtsSlateSurface,
    surfaceVariant = XtsSurfaceHighest
)

@Composable
fun CapaAutoTheme(
    themeMode: AppThemeMode = AppThemeMode.OLED_BLACK,
    rgbMode: RgbMode = RgbMode.CRIMSON_PULSE,
    content: @Composable () -> Unit
) {
    val scheme = when (themeMode) {
        AppThemeMode.OLED_BLACK -> OledColorScheme
        AppThemeMode.CRIMSON_CARBON -> CarbonColorScheme
        AppThemeMode.STEALTH_SLATE -> SlateColorScheme
    }

    CompositionLocalProvider(LocalRgbMode provides rgbMode) {
        MaterialTheme(
            colorScheme = scheme,
            typography = XtsTypography,
            shapes = XtsShapes,
            content = content
        )
    }
}
