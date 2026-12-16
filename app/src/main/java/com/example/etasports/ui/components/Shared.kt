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
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import com.example.etasports.domain.plan.BenchmarkInput
import com.example.etasports.domain.plan.SQUAT_LADDER
import com.example.etasports.domain.plan.squatLevel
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

/** A value typed or stepped, with an optional label above it ("Links"). */
@Composable
fun ValueInput(
    exercise: Exercise,
    value: Int,
    onChange: (Int) -> Unit,
    label: String? = null,
) {
    var typed by remember { mutableStateOf(value.toString()) }
    Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs)) {
        if (label != null) EtaText(label, style = EtaTheme.typography.label, color = EtaTheme.colors.textMuted)
        Row(
            horizontalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EtaTextField(
                value = typed,
                onValueChange = { text ->
                    typed = text.filter { it.isDigit() }.take(4)
                    typed.toIntOrNull()?.let(onChange)
                },
                keyboardType = KeyboardType.Number,
                placeholder = exercise.measure.long,
                modifier = Modifier.width(88.dp),
            )
            AmountStepper(exercise, value, onChange = {
                onChange(it)
                typed = it.toString()
            })
        }
    }
}

/** The stages of the squat ladder to choose from: the one a test was done on. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SquatLevelPicker(selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs)) {
        EtaText("Stufe", style = EtaTheme.typography.label, color = EtaTheme.colors.textMuted)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs),
        ) {
            SQUAT_LADDER.forEach { level ->
                EtaChip(
                    text = "${level.index + 1}. ${level.name}",
                    selected = level.index == selected,
                    onClick = { onSelect(level.index) },
                )
            }
        }
    }
}

/** Whether a test of [exercise] on squat stage [level] is entered per side. */
fun testedBySide(exercise: Exercise, level: Int): Boolean =
    exercise.perSide && (exercise != Exercise.SQUATS || squatLevel(level).perLeg)

/**
 * The fields of a test, without the dialog around them: the result (per side,
 * where the exercise is tested by side), the band of a pull-up test, the stage
 * of a squat test. The onboarding uses them too.
 */
@Composable
fun BenchmarkFields(
    exercise: Exercise,
    input: BenchmarkInput,
    onChange: (BenchmarkInput) -> Unit,
    setups: List<BandSetup> = listOf(BandSetup.NONE),
) {
    if (exercise == Exercise.PULLUPS) {
        BandPicker(setups, input.band, onSelect = { onChange(input.copy(band = it)) })
    }
    if (exercise == Exercise.SQUATS) {
        SquatLevelPicker(input.level, onSelect = { level ->
            val bySide = testedBySide(exercise, level)
            val right = when {
                !bySide -> -1
                input.right < 0 -> input.value
                else -> input.right
            }
            onChange(input.copy(level = level, right = right))
        })
    }
    if (testedBySide(exercise, input.level)) {
        key(exercise, "left") {
            ValueInput(exercise, input.value, onChange = { onChange(input.copy(value = it)) }, label = "Links")
        }
        key(exercise, "right") {
            ValueInput(exercise, maxOf(input.right, 0), onChange = { onChange(input.copy(right = it)) }, label = "Rechts")
        }
    } else {
        key(exercise, "single") {
            ValueInput(exercise, input.value, onChange = { onChange(input.copy(value = it)) })
        }
    }
}

/**
 * Entering a benchmark: the test set's result, typed or stepped. A test is one
 * set to just short of failure, after a warm-up, rested.
 */
@Composable
fun BenchmarkDialog(
    exercise: Exercise,
    initial: BenchmarkInput,
    onDismiss: () -> Unit,
    onSave: (BenchmarkInput) -> Unit,
    setups: List<BandSetup> = listOf(BandSetup.NONE),
) {
    var input by remember {
        val start = initial.copy(band = initial.band.takeIf { it in setups } ?: BandSetup.NONE)
        mutableStateOf(
            if (testedBySide(exercise, start.level) && start.right < 0) start.copy(right = start.value) else start,
        )
    }
    EtaDialog(title = "Test: ${exercise.label}", onDismiss = onDismiss) {
        EtaText(
            text = benchmarkInstruction(exercise),
            style = EtaTheme.typography.body,
            color = EtaTheme.colors.textSecondary,
        )
        BenchmarkFields(exercise, input, onChange = { input = it }, setups = setups)
        Row(horizontalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
            EtaButton(text = "Abbrechen", style = EtaButtonStyle.Secondary, onClick = onDismiss)
            Spacer(Modifier.weight(1f))
            EtaButton(text = "Speichern", onClick = {
                onSave(if (testedBySide(exercise, input.level)) input else input.copy(right = -1))
            })
        }
    }
}

fun benchmarkInstruction(exercise: Exercise): String = when (exercise) {
    Exercise.PUSHUPS -> "Kurz aufwärmen, dann ein Satz sauberer Liegestütze, bis kurz bevor die Form bricht. Wie viele?"
    Exercise.PULLUPS -> "Kurz aufwärmen, dann aus dem gestreckten Hang so viele saubere Klimmzüge wie möglich, im Obergriff (Kinn über die Stange). Schaffst du noch keinen, nimm ein Band und gib an, welches. Wie viele?"
    Exercise.PLANK -> "Unterarmstütz mit geradem Körper halten, bis die Hüfte absinkt. Wie viele Sekunden?"
    Exercise.SQUATS -> "Kurz aufwärmen, dann auf deiner Stufe so viele saubere Wiederholungen wie möglich, jedes Bein für sich. Erreichst du die Schwelle der Stufe, geht es auf die nächste."
    Exercise.ANKLE -> "Knie-zur-Wand-Test: barfuß vor einer Wand, Ferse bleibt am Boden, das Knie berührt die Wand gerade über den Zehen. Rutsch mit dem Fuß zurück, bis es gerade noch geht, und miss den Abstand große Zehe – Wand. Jede Seite für sich."
}
