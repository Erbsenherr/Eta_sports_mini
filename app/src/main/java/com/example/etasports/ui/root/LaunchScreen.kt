package com.example.etasports.ui.root

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.etasports.R
import com.example.etasports.ui.components.EtaText
import com.example.etasports.ui.theme.EtaBrandRed

/** How long the launch screen stays up on a cold start. */
const val LAUNCH_SCREEN_MILLIS = 1400L

/**
 * Where the η of `eta_glyph.png` stands on its line, as a share of the image's
 * height: the foot of its left stem. The right stem hangs below it, as a
 * descender does.
 */
private const val GLYPH_BASELINE = 0.68f

/**
 * What the app opens on — Eta's launch screen, with the name set the way LaTeX
 * sets `\eta_{\text{sports}_{\text{mini}}}`: "sports" a subscript of the η, and
 * "mini" a subscript of "sports", each smaller and lower than the one before.
 *
 * White in every brightness, with the icon's red, because it is the icon shown
 * large rather than a screen of the app. It lies over the app, so the first
 * screen loads underneath; the empty `clickable` keeps taps from reaching it.
 */
@Composable
fun LaunchScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SportsLogo(glyphHeight = 140.dp)
        EtaText(
            text = "Electronic Training Assistent",
            style = TextStyle(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Normal,
                fontSize = 21.sp,
                lineHeight = 28.sp,
                letterSpacing = 0.6.sp,
                textAlign = TextAlign.Center,
            ),
            color = EtaBrandRed,
        )
    }
}

/**
 * The logo: η, subscript "sports", sub-subscript "mini".
 *
 * Laid out by baseline rather than by box, as a typesetter would: the first
 * subscript's baseline sits a little below the η's, the second's a little below
 * that, and each is about two thirds the size of the one it hangs from. Text
 * boxes differ between fonts; baselines do not, so this holds on any phone.
 */
@Composable
fun SportsLogo(glyphHeight: Dp, modifier: Modifier = Modifier, color: Color = EtaBrandRed) {
    val density = LocalDensity.current
    val sportsSize = with(density) { (glyphHeight * 0.27f).toSp() }
    val miniSize = with(density) { (glyphHeight * 0.18f).toSp() }
    val serif = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal)

    Layout(
        modifier = modifier,
        content = {
            Image(
                painter = painterResource(R.drawable.eta_glyph),
                contentDescription = "Eta Sports mini",
                modifier = Modifier.height(glyphHeight),
            )
            EtaText("sports", style = serif.copy(fontSize = sportsSize), color = color)
            EtaText("mini", style = serif.copy(fontSize = miniSize), color = color)
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val glyph = measurables[0].measure(loose)
        val sports = measurables[1].measure(loose)
        val mini = measurables[2].measure(loose)

        val glyphBaseline = (glyph.height * GLYPH_BASELINE).toInt()
        val sportsBaseline = glyphBaseline + (glyph.height * 0.10f).toInt()
        val miniBaseline = sportsBaseline + (glyph.height * 0.07f).toInt()
        val sportsTop = sportsBaseline - sports[FirstBaseline]
        val miniTop = miniBaseline - mini[FirstBaseline]

        val sportsX = glyph.width + (glyph.height * 0.02f).toInt()
        val miniX = sportsX + sports.width + (glyph.height * 0.01f).toInt()

        val width = miniX + mini.width
        val height = maxOf(glyph.height, sportsTop + sports.height, miniTop + mini.height)
        layout(width, height) {
            glyph.place(0, 0)
            sports.place(sportsX, sportsTop)
            mini.place(miniX, miniTop)
        }
    }
}
