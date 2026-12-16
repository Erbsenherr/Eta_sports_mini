package com.example.etasports.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.SetEntry
import com.example.etasports.domain.plan.Prescription
import com.example.etasports.ui.components.AmountStepper
import com.example.etasports.ui.components.BenchmarkDialog
import com.example.etasports.ui.components.EtaButton
import com.example.etasports.ui.components.EtaButtonStyle
import com.example.etasports.ui.components.EtaChip
import com.example.etasports.ui.components.EtaLink
import com.example.etasports.ui.components.EtaSurface
import com.example.etasports.ui.components.EtaText
import com.example.etasports.ui.components.ExerciseTitle
import com.example.etasports.ui.format.WEEKDAY_LONG
import com.example.etasports.ui.format.amount
import com.example.etasports.ui.format.rest
import com.example.etasports.ui.format.shortDate
import com.example.etasports.ui.root.AppState
import com.example.etasports.ui.theme.EtaTheme
import kotlinx.coroutines.delay
import kotlinx.datetime.isoDayNumber

/** What the Heute tab can ask of the view model. */
class TodayActions(
    val chooseType: (DayType?) -> Unit,
    val logSet: (exercise: Exercise, dayType: DayType, setIndex: Int, target: Int, actual: Int, variant: String) -> Unit,
    val undoSet: (id: String) -> Unit,
    val addBenchmark: (Exercise, Int) -> Unit,
)

/**
 * Today: a due test first, then the day's training — or the rest day it is —
 * and Grease the Groove underneath. Every set is saved as it is ticked off,
 * so there is no "finish" to forget.
 */
@Composable
fun TodayScreen(state: AppState, actions: TodayActions, modifier: Modifier = Modifier) {
    val overview = state.overview
    var trainAnyway by rememberSaveable(overview.epochDay) { mutableStateOf(false) }
    var testing by remember { mutableStateOf<Exercise?>(null) }
    val trainedToday = overview.setsToday.any { it.dayType != DayType.GTG }
    val showTraining = overview.isTrainingDay || trainAnyway || trainedToday

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(EtaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs)) {
            EtaText(
                "${WEEKDAY_LONG[state.today.dayOfWeek.isoDayNumber - 1]}, ${shortDate(overview.epochDay)}",
                style = EtaTheme.typography.label,
                color = EtaTheme.colors.textMuted,
            )
            EtaText(
                if (showTraining) state.dayType.label else "Ruhetag",
                style = EtaTheme.typography.display,
            )
            EtaText(
                if (showTraining) state.dayType.hint else "Erholung gehört zum Plan — die Muskeln wachsen zwischen den Einheiten.",
                style = EtaTheme.typography.body,
                color = EtaTheme.colors.textSecondary,
            )
        }

        if (overview.testsDue.isNotEmpty()) {
            TestsDueCard(overview.testsDue, onTest = { testing = it })
        }

        if (showTraining) {
            if (!trainedToday) {
                DayTypePicker(state.dayType, onPick = actions.chooseType)
            }
            Exercise.entries.forEach { exercise ->
                key(exercise) {
                    ExerciseCard(
                        prescription = overview.prescription(exercise, state.dayType),
                        logged = overview.setsToday.filter {
                            it.exercise == exercise && it.dayType == state.dayType && it.setIndex >= 0
                        },
                        actions = actions,
                    )
                }
            }
        } else {
            EtaButton(
                "Trotzdem trainieren",
                onClick = { trainAnyway = true },
                style = EtaButtonStyle.Secondary,
            )
        }

        GtgCard(state, actions)
    }

    testing?.let { exercise ->
        BenchmarkDialog(
            exercise = exercise,
            initial = overview.maxes.getValue(exercise),
            onDismiss = { testing = null },
            onSave = { value ->
                actions.addBenchmark(exercise, value)
                testing = null
            },
        )
    }
}

@Composable
private fun TestsDueCard(due: List<Exercise>, onTest: (Exercise) -> Unit) {
    EtaSurface(Modifier.fillMaxWidth(), color = EtaTheme.colors.accentSoft, borderColor = null) {
        Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
            EtaText("Benchmark fällig", style = EtaTheme.typography.heading, color = EtaTheme.colors.accent)
            EtaText(
                "Zwei Wochen sind um. Ein Testsatz zeigt, wo du stehst, und setzt die Satzgrößen neu — am besten ausgeruht, vor dem Training.",
                style = EtaTheme.typography.body,
                color = EtaTheme.colors.textSecondary,
            )
            due.forEach { exercise ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ExerciseTitle(exercise, Modifier.weight(1f))
                    EtaButton("Eintragen", onClick = { onTest(exercise) })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayTypePicker(current: DayType, onPick: (DayType?) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs),
    ) {
        DayType.ROTATION.forEach { type ->
            EtaChip(
                text = type.label,
                selected = type == current,
                onClick = { onPick(type) },
            )
        }
    }
}

/**
 * One exercise of the day: its variant, its sets, and the pause after the last
 * one ticked. A set beyond the prescription can be added — the sixth set of a
 * Volumentag that went easily.
 */
@Composable
private fun ExerciseCard(prescription: Prescription, logged: List<SetEntry>, actions: TodayActions) {
    var extra by rememberSaveable(prescription.dayType) { mutableIntStateOf(0) }
    var restUntil by remember { mutableLongStateOf(0L) }
    val byIndex = logged.associateBy { it.setIndex }
    val rows = maxOf(prescription.sets.size + extra, (logged.maxOfOrNull { it.setIndex } ?: -1) + 1)
    val exercise = prescription.exercise

    EtaSurface(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
            ExerciseTitle(exercise, trailing = rest(prescription.restSeconds))
            EtaText(prescription.variant, style = EtaTheme.typography.bodyStrong)
            EtaText(prescription.note, style = EtaTheme.typography.caption, color = EtaTheme.colors.textSecondary)
            RestCountdown(restUntil)

            for (index in 0 until rows) {
                val planned = prescription.sets.getOrNull(index)
                // An added set repeats the last planned one.
                val target = planned?.target ?: prescription.sets.last().target
                key(index) {
                    SetRow(
                        exercise = exercise,
                        index = index,
                        target = target,
                        nearFailure = planned?.nearFailure == true,
                        done = byIndex[index],
                        onDone = { actual ->
                            actions.logSet(exercise, prescription.dayType, index, target, actual, prescription.variant)
                            restUntil = System.currentTimeMillis() + prescription.restSeconds * 1000L
                        },
                        onUndo = { id -> actions.undoSet(id) },
                    )
                }
            }
            EtaLink("+ Satz", onClick = { extra++ })
        }
    }
}

@Composable
private fun SetRow(
    exercise: Exercise,
    index: Int,
    target: Int,
    nearFailure: Boolean,
    done: SetEntry?,
    onDone: (Int) -> Unit,
    onUndo: (String) -> Unit,
) {
    var value by remember(target) { mutableIntStateOf(target) }
    Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EtaText(
                "Satz ${index + 1}" + if (nearFailure) " · bis kurz vor Versagen" else "",
                style = EtaTheme.typography.label,
                color = if (nearFailure) EtaTheme.colors.accent else EtaTheme.colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            if (done != null) {
                EtaText(
                    "✓ ${amount(exercise, done.actual)}",
                    style = EtaTheme.typography.bodyStrong,
                    color = EtaTheme.colors.success,
                )
                Spacer(Modifier.padding(EtaTheme.spacing.xs))
                EtaLink("Rückgängig", onClick = { onUndo(done.id) })
            } else {
                EtaText(
                    "Ziel ${amount(exercise, target)}",
                    style = EtaTheme.typography.caption,
                    color = EtaTheme.colors.textMuted,
                )
            }
        }
        if (done == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AmountStepper(exercise, value, onChange = { value = it }, modifier = Modifier.weight(1f))
                EtaButton("Erledigt", onClick = { onDone(value) })
            }
        }
    }
}

/** "Pause 1:23", counting down after a set; nothing once it ran out. */
@Composable
private fun RestCountdown(until: Long) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(until) {
        while (true) {
            now = System.currentTimeMillis()
            if (now >= until) break
            delay(250)
        }
    }
    val left = ((until - now + 999) / 1000).toInt()
    if (left > 0) {
        EtaText(
            "Pause ${left / 60}:${(left % 60).toString().padStart(2, '0')}",
            style = EtaTheme.typography.title,
            color = EtaTheme.colors.accent,
        )
    }
}

/** Grease the Groove: one tap logs an easy set at about half the max. */
@Composable
private fun GtgCard(state: AppState, actions: TodayActions) {
    val overview = state.overview
    val gtgToday = overview.setsToday.filter { it.dayType == DayType.GTG }
    EtaSurface(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
            EtaText(DayType.GTG.label, style = EtaTheme.typography.heading)
            EtaText(DayType.GTG.hint, style = EtaTheme.typography.caption, color = EtaTheme.colors.textSecondary)
            Exercise.entries.forEach { exercise ->
                val prescription = overview.prescription(exercise, DayType.GTG)
                val target = prescription.sets.first().target
                val mine = gtgToday.filter { it.exercise == exercise }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        EtaText(prescription.variant, style = EtaTheme.typography.bodyStrong)
                        EtaText(
                            if (mine.isEmpty()) {
                                "Heute noch keiner"
                            } else {
                                "Heute ${mine.size} × · zusammen ${amount(exercise, mine.sumOf { it.actual })}"
                            },
                            style = EtaTheme.typography.caption,
                            color = EtaTheme.colors.textMuted,
                        )
                    }
                    EtaButton(
                        "+ ${amount(exercise, target)}",
                        style = EtaButtonStyle.Secondary,
                        onClick = {
                            actions.logSet(exercise, DayType.GTG, -1, target, target, prescription.variant)
                        },
                    )
                }
            }
            if (!state.settings.gtgOn) {
                EtaText(
                    "Erinnerungen dafür lassen sich in den Einstellungen einschalten.",
                    style = EtaTheme.typography.caption,
                    color = EtaTheme.colors.textMuted,
                )
            }
        }
    }
}
