package com.example.etasports.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The palette — Eta's "Eta" design, carried over: the app icon turned into a
 * screen, white (or a warm near-black) with the glyph's red wherever the app
 * answers a touch. [danger] is a dark wine by day, not a second red, so a
 * warning does not look like one more button.
 *
 * The three exercise colours are what Eta's category colours were: a colour
 * per thing that appears on nearly every surface, here in the charts.
 */
@Immutable
data class EtaColors(
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val danger: Color,
    val dangerSoft: Color,
    val pushups: Color,
    val pullups: Color,
    val plank: Color,
    val squats: Color,
    val ankle: Color,
    val isDark: Boolean,
)

/** The red of the app icon's glyph, sampled from it. */
val EtaBrandRed = Color(0xFFE5322D)

val EtaRedColors = EtaColors(
    background = Color(0xFFF8F6F5),
    surface = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFFFFFFF),
    border = Color(0xFFECE6E4),
    textPrimary = Color(0xFF1B1717),
    textSecondary = Color(0xFF5F5654),
    textMuted = Color(0xFF978D8A),
    accent = EtaBrandRed,
    accentSoft = Color(0xFFFDEBE8),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF15803D),
    successSoft = Color(0xFFE6F5EA),
    warning = Color(0xFFB45309),
    danger = Color(0xFF8B1538),
    dangerSoft = Color(0xFFF6DDE4),
    pushups = EtaBrandRed,
    pullups = Color(0xFF3F51B5),
    plank = Color(0xFF0891B2),
    squats = Color(0xFF16A34A),
    ankle = Color(0xFFD97706),
    isDark = false,
)

val EtaRedDarkColors = EtaColors(
    background = Color(0xFF141112),
    surface = Color(0xFF1E1A1B),
    surfaceRaised = Color(0xFF282223),
    border = Color(0xFF372E2F),
    textPrimary = Color(0xFFF5F0EF),
    textSecondary = Color(0xFFB5AAA8),
    textMuted = Color(0xFF857A78),
    accent = Color(0xFFEB4640),
    accentSoft = Color(0xFF3A1D1C),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF4ADE80),
    successSoft = Color(0xFF17251C),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFFB7AA5),
    dangerSoft = Color(0xFF3A1A27),
    pushups = Color(0xFFEB4640),
    pullups = Color(0xFF8C9EFF),
    plank = Color(0xFF22D3EE),
    squats = Color(0xFF4ADE80),
    ankle = Color(0xFFFBBF24),
    isDark = true,
)
