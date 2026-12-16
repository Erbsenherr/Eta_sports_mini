package com.example.etasports.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.Measure
import com.example.etasports.domain.plan.BandSetup
import com.example.etasports.ui.format.amountIn
import com.example.etasports.ui.theme.EtaTheme
import com.example.etasports.ui.theme.colorOf

/** How far one tap on − or + moves a value in [measure]. */
fun stepOf(measure: Measure): Int = if (measure == Measure.SECONDS) 5 else 1

/** A coloured dot and the exercise's name. */
@Composable
fun ExerciseTitle(exercise: Exercise, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm),
    ) {
        Box(Modifier.size(10.dp).background(colorOf(exercise), EtaTheme.shapes.pill))
        EtaText(exercise.label, style = EtaTheme.typography.heading)
        if (trailing != null) {
            Spacer(Modifier.weight(1f))
            EtaText(trailing, style = EtaTheme.typography.caption, color = EtaTheme.colors.textMuted)
        }
    }
}

/** − value + for an amount of [exercise], never below zero. */
@Composable
fun AmountStepper(
    exercise: Exercise,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    measure: Measure = exercise.measure,
) {
    val step = stepOf(measure)
    EtaStepper(
        value = amountIn(measure, value),
        onDecrement = { onChange((value - step).coerceAtLeast(0)) },
        onIncrement = { onChange(value + step) },
        modifier = modifier,
        valueWidth = 72.dp,
    )
}

/** A small text link, for the quiet actions beside a heading. */
@Composable
fun EtaLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    EtaText(
        text = text,
        style = EtaTheme.typography.label,
        color = EtaTheme.colors.accent,
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        ),
    )
}

/**
 * Which band a pull-up set is done on: "Ohne Band" and every setup the user's
 * bands allow. Nothing is shown when [setups] holds only "none".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BandPicker(setups: List<BandSetup>, selected: BandSetup, onSelect: (BandSetup) -> Unit) {
    if (setups.size < 2) return
    Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs)) {
        EtaText("Band", style = EtaTheme.typography.label, color = EtaTheme.colors.textMuted)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs),
        ) {
            setups.forEach { setup ->
                EtaChip(
                    text = if (setup.isNone) "Ohne Band" else setup.label,
                    selected = setup == selected,
                    onClick = { onSelect(setup) },
                )
            }
        }
    }
}

/**
 * Entering a benchmark: the test set's result, typed or stepped. A test is one
 * set to just short of failure, after a warm-up, rested. For pull-ups with
 * bands, also which band it was done on.
 */
@Composable
fun BenchmarkDialog(
    exercise: Exercise,
    initial: Int,
    onDismiss: () -> Unit,
    onSave: (value: Int, band: BandSetup) -> Unit,
    setups: List<BandSetup> = listOf(BandSetup.NONE),
    initialBand: BandSetup = BandSetup.NONE,
) {
    var value by remember { mutableIntStateOf(initial) }
    var typed by remember { mutableStateOf(initial.toString()) }
    var band by remember { mutableStateOf(initialBand.takeIf { it in setups } ?: BandSetup.NONE) }
    EtaDialog(title = "Test: ${exercise.label}", onDismiss = onDismiss) {
        EtaText(
            text = benchmarkInstruction(exercise),
            style = EtaTheme.typography.body,
            color = EtaTheme.colors.textSecondary,
        )
        if (exercise == Exercise.PULLUPS) {
            BandPicker(setups, band, onSelect = { band = it })
        }
        EtaTextField(
            value = typed,
            onValueChange = { text ->
                typed = text.filter { it.isDigit() }.take(4)
                typed.toIntOrNull()?.let { value = it }
            },
            keyboardType = KeyboardType.Number,
            placeholder = if (exercise.measure == Measure.SECONDS) "Sekunden" else "Wiederholungen",
        )
        AmountStepper(exercise, value, onChange = {
            value = it
            typed = it.toString()
        })
        Row(horizontalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
            EtaButton(text = "Abbrechen", style = EtaButtonStyle.Secondary, onClick = onDismiss)
            Spacer(Modifier.weight(1f))
            EtaButton(text = "Speichern", onClick = { onSave(value, band) })
        }
    }
}

fun benchmarkInstruction(exercise: Exercise): String = when (exercise) {
    Exercise.PUSHUPS -> "Kurz aufwärmen, dann ein Satz sauberer Liegestütze, bis kurz bevor die Form bricht. Wie viele?"
    Exercise.PULLUPS -> "Kurz aufwärmen, dann aus dem gestreckten Hang so viele saubere Klimmzüge wie möglich, im Obergriff (Kinn über die Stange). Schaffst du noch keinen, nimm ein Band und gib an, welches. Wie viele?"
    Exercise.PLANK -> "Unterarmstütz mit geradem Körper halten, bis die Hüfte absinkt. Wie viele Sekunden?"
}
