package com.example.etasports.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.settings.Brightness

private val LocalEtaColors = staticCompositionLocalOf<EtaColors> {
    error("No EtaColors provided — wrap the content in EtaTheme.")
}
private val LocalEtaTypography = staticCompositionLocalOf { DefaultEtaTypography }
private val LocalEtaShapes = staticCompositionLocalOf { EtaShapes() }
private val LocalEtaSpacing = staticCompositionLocalOf { EtaSpacing() }

/** The palette [brightness] asks for, given whether the phone is dark. */
fun colorsOf(brightness: Brightness, systemDark: Boolean): EtaColors =
    if (brightness.isDark(systemDark)) EtaRedDarkColors else EtaRedColors

/**
 * The design system, Eta's: Compose Foundation only, no Material. The press
 * feel, the cards and the charts are all drawn by hand.
 */
@Composable
fun EtaTheme(
    brightness: Brightness,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalEtaColors provides colorsOf(brightness, isSystemInDarkTheme()),
        LocalEtaTypography provides DefaultEtaTypography,
        LocalEtaShapes provides EtaShapes(),
        LocalEtaSpacing provides EtaSpacing(),
        content = content,
    )
}

/** Access point for the tokens, mirroring how MaterialTheme is normally read. */
object EtaTheme {
    val colors: EtaColors
        @Composable @ReadOnlyComposable get() = LocalEtaColors.current

    val typography: EtaTypography
        @Composable @ReadOnlyComposable get() = LocalEtaTypography.current

    val shapes: EtaShapes
        @Composable @ReadOnlyComposable get() = LocalEtaShapes.current

    val spacing: EtaSpacing
        @Composable @ReadOnlyComposable get() = LocalEtaSpacing.current
}

/** The colour an exercise is drawn in, everywhere. */
@Composable
@ReadOnlyComposable
fun colorOf(exercise: Exercise): Color = when (exercise) {
    Exercise.PUSHUPS -> EtaTheme.colors.pushups
    Exercise.PULLUPS -> EtaTheme.colors.pullups
    Exercise.PLANK -> EtaTheme.colors.plank
    Exercise.SQUATS -> EtaTheme.colors.squats
    Exercise.ANKLE -> EtaTheme.colors.ankle
}

/** Corner radii: the "Eta" design's, rounder than Eta's legacy look. */
@Immutable
data class EtaShapes(
    val small: RoundedCornerShape = RoundedCornerShape(10.dp),
    val medium: RoundedCornerShape = RoundedCornerShape(18.dp),
    val large: RoundedCornerShape = RoundedCornerShape(26.dp),
    val pill: RoundedCornerShape = RoundedCornerShape(percent = 50),
)

/** Spacing scale; use these instead of loose dp values so rhythm stays consistent. */
@Immutable
data class EtaSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
)
