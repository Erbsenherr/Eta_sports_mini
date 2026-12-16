package com.example.etasports.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.etasports.ui.theme.EtaTheme

/** One destination in the bar. */
data class EtaTabItem(val id: String, val label: String)

/**
 * The bottom tab bar, drawn by hand like Eta's: words rather than icons, the
 * active one marked by a short accent bar above it and by weight. Four tabs fit
 * a phone's width, so unlike Eta's they share it rather than scroll.
 */
@Composable
fun EtaTabBar(
    items: List<EtaTabItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(EtaTheme.colors.border),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EtaTheme.colors.surface)
                .navigationBarsPadding(),
        ) {
            items.forEach { item ->
                EtaTab(
                    item = item,
                    selected = item.id == selectedId,
                    onClick = { onSelect(item.id) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun EtaTab(
    item: EtaTabItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val emphasis by animateFloatAsState(if (selected) 1f else 0.55f, label = "tabEmphasis")
    val tint = if (selected) EtaTheme.colors.accent else EtaTheme.colors.textSecondary
    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = EtaTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(3.dp)
                .background(
                    color = if (selected) EtaTheme.colors.accent else EtaTheme.colors.surface,
                    shape = EtaTheme.shapes.pill,
                ),
        )
        Box(Modifier.height(EtaTheme.spacing.xs))
        EtaText(
            text = item.label,
            style = if (selected) EtaTheme.typography.label else EtaTheme.typography.caption,
            color = tint,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.alpha(emphasis),
        )
    }
}
