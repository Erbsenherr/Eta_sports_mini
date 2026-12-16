package com.example.etasports.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.unit.dp
import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.SetEntry
import com.example.etasports.domain.plan.BenchmarkInput
import com.example.etasports.domain.plan.Prescription
import com.example.etasports.domain.plan.bandSetups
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
import com.example.etasports.ui.format.amountIn
import com.example.etasports.ui.format.rest
import com.example.etasports.ui.format.shortDate
import com.example.etasports.ui.root.AppState
import com.example.etasports.ui.theme.EtaTheme
import kotlinx.coroutines.delay
import kotlinx.datetime.isoDayNumber

/** What the Heute tab can ask of the view model. */
class TodayActions(
    val chooseType: (DayType?) -> Unit,
    val logSet: (prescription: Prescription, setIndex: Int, target: Int, actual: Int) -> Unit,
    val undoSet: (id: String) -> Unit,
    val addBenchmark: (Exercise, BenchmarkInput) -> Unit,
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
    val showTraining = overview.isTrainingDay || trainAnyway || overview.trainedToday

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
            if (!overview.trainedToday) {
                DayTypePicker(state.dayType, onPick = actions.chooseType)
            }
            Exercise.entries.forEach { exercise ->
                key(exercise) {
                    ExerciseCard(
                        main = overview.prescription(exercise, state.dayType),
                        accessory = overview.accessory(exercise, state.dayType),
                        setsToday = overview.setsToday.filter { it.exercise == exercise },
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
            initial = overview.testInput(exercise),
            setups = bandSetups(state.settings.bands),
            onDismiss = { testing = null },
            onSave = { input ->
                actions.addBenchmark(exercise, input)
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
                "Zeit für einen Test. Er zeigt, wo du stehst, und setzt die Satzgrößen neu — am besten ausgeruht, vor dem Training.",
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
 * One exercise of the day: the main sets, and under a hairline the Ergänzung
 * for other muscles, if the day has one.
 */
@Composable
private fun ExerciseCard(
    main: Prescription,
    accessory: Prescription?,
    setsToday: List<SetEntry>,
    actions: TodayActions,
) {
    EtaSurface(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
            ExerciseTitle(main.exercise, trailing = rest(main.restSeconds))
            SetBlock(main, setsToday.filter { it.dayType == main.dayType && it.setIndex >= 0 }, actions)
            if (accessory != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = EtaTheme.spacing.xs)
                        .height(1.dp)
                        .background(EtaTheme.colors.border),
                )
                EtaText(
                    "Ergänzung · ${accessory.focus}",
                    style = EtaTheme.typography.label,
                    color = EtaTheme.colors.accent,
                )
                SetBlock(
                    accessory,
                    setsToday.filter { it.dayType == DayType.ACCESSORY && it.variant == accessory.variant },
                    actions,
                )
            }
        }
    }
}

/**
 * The sets of one prescription: its variant, how to do it, the pause after the
 * last one ticked, and a row per set. A set beyond the prescription can be
 * added — the sixth set of a Volumentag that went easily.
 */
@Composable
private fun SetBlock(prescription: Prescription, logged: List<SetEntry>, actions: TodayActions) {
    var extra by rememberSaveable(prescription.dayType, prescription.variant) { mutableIntStateOf(0) }
    var restUntil by remember { mutableLongStateOf(0L) }
    val byIndex = logged.associateBy { it.setIndex }
    val rows = maxOf(prescription.sets.size + extra, (logged.maxOfOrNull { it.setIndex } ?: -1) + 1)

    Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
        EtaText(prescription.variant, style = EtaTheme.typography.bodyStrong)
        if (prescription.focus != null && prescription.dayType != DayType.ACCESSORY) {
            EtaText("Mehr für: ${prescription.focus}", style = EtaTheme.typography.caption, color = EtaTheme.colors.accent)
        }
        EtaText(prescription.note, style = EtaTheme.typography.caption, color = EtaTheme.colors.textSecondary)
        RestCountdown(restUntil)

        for (index in 0 until rows) {
            val planned = prescription.sets.getOrNull(index)
            // An added set repeats the last planned one.
            val target = planned?.target ?: prescription.sets.last().target
            key(index) {
                SetRow(
                    prescription = prescription,
                    index = index,
                    target = target,
                    nearFailure = planned?.nearFailure == true,
                    label = planned?.label,
                    done = byIndex[index],
                    onDone = { actual ->
                        actions.logSet(prescription, index, target, actual)
                        restUntil = System.currentTimeMillis() + prescription.restSeconds * 1000L
                    },
                    onUndo = { id -> actions.undoSet(id) },
                )
            }
        }
        EtaLink("+ Satz", onClick = { extra++ })
    }
}

@Composable
private fun SetRow(
    prescription: Prescription,
    index: Int,
    target: Int,
    nearFailure: Boolean,
    label: String?,
    done: SetEntry?,
    onDone: (Int) -> Unit,
    onUndo: (String) -> Unit,
) {
    val measure = prescription.measure
    var value by remember(target) { mutableIntStateOf(target) }
    Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EtaText(
                "Satz ${index + 1}" +
                    (if (nearFailure) " · bis kurz vor Versagen" else "") +
                    (label?.let { " · $it" } ?: ""),
                style = EtaTheme.typography.label,
                color = if (nearFailure) EtaTheme.colors.accent else EtaTheme.colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            if (done != null) {
                EtaText(
                    "✓ ${amountIn(measure, done.actual)}",
                    style = EtaTheme.typography.bodyStrong,
                    color = EtaTheme.colors.success,
                )
                Spacer(Modifier.padding(EtaTheme.spacing.xs))
                EtaLink("Rückgängig", onClick = { onUndo(done.id) })
            } else {
                EtaText(
                    "Ziel ${amountIn(measure, target)}" + perSideSuffix(prescription, label),
                    style = EtaTheme.typography.caption,
                    color = EtaTheme.colors.textMuted,
                )
            }
        }
        if (done == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AmountStepper(
                    prescription.exercise,
                    value,
                    onChange = { value = it },
                    modifier = Modifier.weight(1f),
                    measure = measure,
                )
                EtaButton("Erledigt", onClick = { onDone(value) })
            }
        }
    }
}

/** " je Bein" / " je Seite" after a target done on both, none for a set on one side only. */
private fun perSideSuffix(prescription: Prescription, label: String?): String = when {
    !prescription.perSide || label != null -> ""
    prescription.exercise == Exercise.SQUATS -> " je Bein"
    else -> " je Seite"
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
                                "Heute ${mine.size} × · zusammen ${amountIn(prescription.measure, mine.sumOf { it.actual })}"
                            },
                            style = EtaTheme.typography.caption,
                            color = EtaTheme.colors.textMuted,
                        )
                    }
                    EtaButton(
                        "+ ${amountIn(prescription.measure, target)}" + perSideSuffix(prescription, null),
                        style = EtaButtonStyle.Secondary,
                        onClick = { actions.logSet(prescription, -1, target, target) },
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
