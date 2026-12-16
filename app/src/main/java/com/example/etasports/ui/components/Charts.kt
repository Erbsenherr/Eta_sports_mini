package com.example.etasports.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.etasports.ui.format.shortDate
import com.example.etasports.ui.theme.EtaTheme

/** One point of a line: a day, and the value measured on it. */
data class ChartPoint(val epochDay: Long, val value: Float)

/**
 * The benchmarks of one exercise over time: a line through the tests, its
 * points marked, and the goal as a dashed line across. The x axis is time, not
 * test number, so a long gap between tests shows as one.
 */
@Composable
fun LineChart(
    points: List<ChartPoint>,
    color: Color,
    modifier: Modifier = Modifier,
    goal: Int? = null,
    height: Dp = 160.dp,
    unit: String = "",
) {
    val grid = EtaTheme.colors.border
    val goalColor = EtaTheme.colors.textMuted
    val surface = EtaTheme.colors.surface
    if (points.isEmpty()) {
        EtaText("Noch keine Werte.", style = EtaTheme.typography.caption, color = EtaTheme.colors.textMuted)
        return
    }
    val sorted = points.sortedBy { it.epochDay }
    val top = maxOf(sorted.maxOf { it.value }, (goal ?: 0).toFloat()).coerceAtLeast(1f)
    val ceiling = top * 1.1f
    // Below zero only for pull-ups on a band, counted without: "not one yet".
    val bottom = minOf(0f, sorted.minOf { it.value } * 1.1f)
    val firstDay = sorted.first().epochDay
    val span = (sorted.last().epochDay - firstDay).coerceAtLeast(1)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs)) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val w = size.width
            val h = size.height
            fun x(day: Long) = if (sorted.size == 1) w / 2 else (day - firstDay) / span.toFloat() * w
            fun y(value: Float) = h - (value - bottom) / (ceiling - bottom) * h

            for (i in 0..3) {
                val gy = h * i / 3f
                drawLine(grid, Offset(0f, gy), Offset(w, gy), strokeWidth = 1.dp.toPx())
            }
            if (bottom < 0f) {
                drawLine(goalColor, Offset(0f, y(0f)), Offset(w, y(0f)), strokeWidth = 1.dp.toPx())
            }
            if (goal != null) {
                drawLine(
                    color = goalColor,
                    start = Offset(0f, y(goal.toFloat())),
                    end = Offset(w, y(goal.toFloat())),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
                )
            }
            if (sorted.size > 1) {
                val path = Path().apply {
                    sorted.forEachIndexed { i, p ->
                        if (i == 0) moveTo(x(p.epochDay), y(p.value)) else lineTo(x(p.epochDay), y(p.value))
                    }
                }
                drawPath(
                    path,
                    color,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            sorted.forEach { p ->
                val c = Offset(x(p.epochDay), y(p.value))
                drawCircle(color, radius = 5.dp.toPx(), center = c)
                drawCircle(surface, radius = 2.5.dp.toPx(), center = c)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            EtaText(shortDate(firstDay), style = EtaTheme.typography.caption, color = EtaTheme.colors.textMuted)
            Spacer(Modifier.weight(1f))
            if (goal != null) {
                EtaText(
                    "- - Ziel $goal$unit",
                    style = EtaTheme.typography.caption,
                    color = EtaTheme.colors.textMuted,
                )
                Spacer(Modifier.weight(1f))
            }
            EtaText(
                shortDate(sorted.last().epochDay),
                style = EtaTheme.typography.caption,
                color = EtaTheme.colors.textMuted,
            )
        }
    }
}

/** One bar: a label under it and its value. */
data class ChartBar(val label: String, val value: Int)

/** Bars side by side — the volume of the last weeks. */
@Composable
fun BarChart(
    bars: List<ChartBar>,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 110.dp,
) {
    val grid = EtaTheme.colors.border
    val top = (bars.maxOfOrNull { it.value } ?: 0).coerceAtLeast(1)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs)) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val slot = size.width / bars.size.coerceAtLeast(1)
            val barWidth = slot * 0.6f
            drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
            bars.forEachIndexed { i, bar ->
                val bh = bar.value / top.toFloat() * size.height
                if (bh > 0f) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(i * slot + (slot - barWidth) / 2, size.height - bh),
                        size = Size(barWidth, bh),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            bars.forEach { bar ->
                EtaText(
                    text = bar.label,
                    style = EtaTheme.typography.caption,
                    color = EtaTheme.colors.textMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
