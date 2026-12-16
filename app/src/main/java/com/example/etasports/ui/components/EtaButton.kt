package com.example.etasports.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import com.example.etasports.ui.theme.EtaTheme

/** How much a button shrinks while held. Small enough to feel physical, not bouncy. */
private const val PRESSED_SCALE = 0.97f

enum class EtaButtonStyle { Primary, Secondary }

/**
 * A button, as in Eta: press feedback is a scale-and-fade rather than a ripple,
 * which lives in the Material artifacts this project does without.
 */
@Composable
fun EtaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: EtaButtonStyle = EtaButtonStyle.Primary,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, label = "buttonScale")

    val shape = EtaTheme.shapes.medium
    val background = when (style) {
        EtaButtonStyle.Primary -> EtaTheme.colors.accent
        EtaButtonStyle.Secondary -> EtaTheme.colors.surface
    }
    val contentColor = when (style) {
        EtaButtonStyle.Primary -> EtaTheme.colors.onAccent
        EtaButtonStyle.Secondary -> EtaTheme.colors.textPrimary
    }

    Box(
        modifier = modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.45f)
            .background(color = background, shape = shape)
            .then(
                if (style == EtaButtonStyle.Secondary) {
                    Modifier.border(1.dp, EtaTheme.colors.border, shape)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(PaddingValues(horizontal = 20.dp, vertical = 12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        EtaText(text = text, style = EtaTheme.typography.label, color = contentColor)
    }
}

/**
 * A small pill that is on or off: the weekdays, a choice among a few. Accent
 * filled when on, a hairline when off.
 */
@Composable
fun EtaChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = EtaTheme.shapes.pill
    Box(
        modifier = modifier
            .background(if (selected) EtaTheme.colors.accent else EtaTheme.colors.surface, shape)
            .border(1.dp, if (selected) EtaTheme.colors.accent else EtaTheme.colors.border, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        EtaText(
            text = text,
            style = EtaTheme.typography.label,
            color = if (selected) EtaTheme.colors.onAccent else EtaTheme.colors.textPrimary,
        )
    }
}
