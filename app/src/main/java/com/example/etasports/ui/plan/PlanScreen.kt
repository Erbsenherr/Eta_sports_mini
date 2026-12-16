package com.example.etasports.ui.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.plan.Prescription
import com.example.etasports.domain.plan.TEST_INTERVAL_DAYS
import com.example.etasports.domain.plan.VariationKind
import com.example.etasports.domain.plan.bandSetups
import com.example.etasports.domain.plan.enabledVariations
import com.example.etasports.domain.plan.pullStrength
import com.example.etasports.domain.plan.repsAt
import com.example.etasports.domain.plan.rotate
import com.example.etasports.domain.plan.nextDayType
import com.example.etasports.ui.components.EtaSurface
import com.example.etasports.ui.components.EtaText
import com.example.etasports.ui.components.ExerciseTitle
import com.example.etasports.ui.format.WEEKDAY_SHORT
import com.example.etasports.ui.format.amount
import com.example.etasports.domain.plan.ANKLE_DEPTH_CM
import com.example.etasports.domain.plan.PISTOL_LEVEL
import com.example.etasports.domain.plan.SQUAT_LADDER
import com.example.etasports.domain.plan.squatLevel
import com.example.etasports.ui.format.amountIn
import com.example.etasports.ui.format.goalText
import com.example.etasports.ui.format.rest
import com.example.etasports.ui.format.shortDate
import com.example.etasports.ui.root.AppState
import com.example.etasports.ui.theme.EtaTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

/**
 * The plan: the coming week, when each test is due, and what every kind of day
 * asks of each exercise at the current maximum.
 */
@Composable
fun PlanScreen(state: AppState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(EtaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.lg),
    ) {
        EtaText("Plan", style = EtaTheme.typography.display)
        WeekCard(state)
        Exercise.entries.forEach { exercise -> ExercisePlanCard(state, exercise) }
        if (state.settings.bands.isNotEmpty()) BandLadderCard(state)
        EtaSurface(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
                EtaText("Das Prinzip", style = EtaTheme.typography.heading)
                EtaText(
                    "3–4 Trainingstage pro Woche, mit einem Ruhetag dazwischen. Volumen-, Maximal- und Krafttag " +
                        "wechseln sich ab; ein ausgelassener Tag verschiebt die Reihe, statt sie zu überspringen. " +
                        "Grease the Groove ergänzt das über den Tag verteilt mit lockeren Sätzen. " +
                        "Alle $TEST_INTERVAL_DAYS Tage ein Testsatz — die Satzgrößen folgen dem neuen Maximum. " +
                        "Ein Maximaltag, dessen erster Satz über dem Maximum liegt, zählt ebenfalls als neuer Wert. " +
                        "Am Krafttag kommt die schwerste Variante dran, die dein Maximum erreicht hat; an Volumen- und " +
                        "Krafttagen folgt eine Ergänzung für andere Muskeln, jedes Mal eine andere. Klimmzüge wechseln " +
                        "am Volumentag den Griff. Welche Variationen vorkommen, legst du in den Einstellungen fest.",
                    style = EtaTheme.typography.body,
                    color = EtaTheme.colors.textSecondary,
                )
            }
        }
    }
}

/** The next seven days, with the rotation carried forward over the training days. */
@Composable
private fun WeekCard(state: AppState) {
    val overview = state.overview
    val trainedToday = overview.trainedToday
    EtaSurface(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
            EtaText("Die nächsten 7 Tage", style = EtaTheme.typography.heading)
            var next: DayType = state.dayType
            for (offset in 0 until 7) {
                val epochDay = overview.epochDay + offset
                val iso = LocalDate.fromEpochDays(epochDay).dayOfWeek.isoDayNumber
                val training = iso in state.settings.trainingDays || (offset == 0 && trainedToday)
                val label = if (training) {
                    next.label.also { next = nextDayType(next) }
                } else {
                    "Ruhetag"
                }
                Row {
                    EtaText(
                        "${WEEKDAY_SHORT[iso - 1]} ${shortDate(epochDay)}",
                        style = EtaTheme.typography.body,
                        color = if (offset == 0) EtaTheme.colors.accent else EtaTheme.colors.textSecondary,
                        modifier = Modifier.width(110.dp),
                    )
                    EtaText(
                        label,
                        style = if (training) EtaTheme.typography.bodyStrong else EtaTheme.typography.body,
                        color = if (training) EtaTheme.colors.textPrimary else EtaTheme.colors.textMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExercisePlanCard(state: AppState, exercise: Exercise) {
    val overview = state.overview
    val max = overview.maxes.getValue(exercise)
    val toTest = overview.daysToTest.getValue(exercise)
    EtaSurface(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
            ExerciseTitle(exercise, trailing = "Ziel: " + goalText(exercise, state.settings.goalOf(exercise)))
            val latest = overview.latest[exercise]
            val band = latest?.takeIf { it.assistKg > 0 }
            EtaText(
                when (exercise) {
                    Exercise.SQUATS -> {
                        val level = squatLevel(overview.context.squatLevel)
                        "Stufe ${level.index + 1}: ${level.name} — ${amount(exercise, max)}" + if (level.perLeg) " je Bein" else ""
                    }
                    else -> "Aktuelles Maximum: ${amount(exercise, max)}" +
                        (if (band != null) " mit Band ${band.assistLabel} (ohne ≈ ${overview.pullupsWithoutBand})" else "") +
                        (latest?.takeIf { it.rightValue >= 0 }?.let { " (links ${it.value}, rechts ${it.rightValue})" } ?: "")
                },
                style = EtaTheme.typography.bodyStrong,
            )
            if (exercise in state.settings.maintain) {
                EtaText("Ziel erreicht — Niveau halten", style = EtaTheme.typography.caption, color = EtaTheme.colors.success)
            }
            EtaText(
                when {
                    toTest <= 0 -> "Test fällig"
                    toTest == 1L -> "Nächster Test morgen"
                    else -> "Nächster Test in $toTest Tagen"
                },
                style = EtaTheme.typography.caption,
                color = if (toTest <= 0) EtaTheme.colors.accent else EtaTheme.colors.textMuted,
            )
            (DayType.ROTATION + DayType.GTG).forEach { type ->
                PrescriptionLine(overview.prescription(exercise, type))
            }
            if (exercise == Exercise.SQUATS) SquatLadder(state)
            val disabled = state.settings.disabledVariations
            if (exercise == Exercise.PULLUPS) {
                Rotation(
                    title = "Griffe im Wechsel (Volumentag)",
                    names = enabledVariations(exercise, VariationKind.GRIP, disabled).map { "${it.name} — ${it.focus}" },
                    next = rotate(enabledVariations(exercise, VariationKind.GRIP, disabled), overview.context.trainingDaysBefore)
                        ?.let { "${it.name} — ${it.focus}" },
                )
            }
            Rotation(
                title = "Ergänzungen im Wechsel",
                names = enabledVariations(exercise, VariationKind.ACCESSORY, disabled).map { "${it.name} — ${it.focus}" },
                next = overview.accessory(exercise, DayType.VOLUME)?.let { "${it.variant} — ${it.focus}" },
            )
        }
    }
}

/**
 * The way to the pistol: every stage, what earns the next one, the current
 * stage marked. Stages that go deep on one leg say so while the ankle limits.
 */
@Composable
private fun SquatLadder(state: AppState) {
    val ctx = state.overview.context
    val stiff = ctx.ankleCm in 0 until ANKLE_DEPTH_CM
    Column {
        EtaText("Der Weg zur Pistol", style = EtaTheme.typography.label, color = EtaTheme.colors.accent)
        SQUAT_LADDER.forEach { level ->
            val current = level.index == ctx.squatLevel
            val done = level.index < ctx.squatLevel
            val goal = when {
                level.index == PISTOL_LEVEL -> "Ziel"
                level.perLeg -> "weiter ab ${level.advanceAt} je Bein"
                else -> "weiter ab ${level.advanceAt}"
            }
            EtaText(
                (if (current) "▸ " else if (done) "✓ " else "   ") + "${level.index + 1}. ${level.name} · $goal",
                style = if (current) EtaTheme.typography.bodyStrong else EtaTheme.typography.body,
                color = when {
                    current -> EtaTheme.colors.textPrimary
                    done -> EtaTheme.colors.success
                    else -> EtaTheme.colors.textSecondary
                },
            )
        }
        if (stiff) {
            EtaText(
                "Dein Sprunggelenk schafft ${ctx.ankleCm} cm an der Wand; unter $ANKLE_DEPTH_CM cm begrenzt es die tiefe Hocke " +
                    "auf einem Bein. Bis dahin: Ferse erhöht. Die tägliche Mobilisation arbeitet daran.",
                style = EtaTheme.typography.caption,
                color = EtaTheme.colors.warning,
            )
        }
    }
}

/** A rotation's members, the next one marked. */
@Composable
private fun Rotation(title: String, names: List<String>, next: String?) {
    if (names.isEmpty()) return
    Column {
        EtaText(title, style = EtaTheme.typography.label, color = EtaTheme.colors.accent)
        names.forEach { name ->
            EtaText(
                (if (name == next) "▸ " else "   ") + name,
                style = if (name == next) EtaTheme.typography.bodyStrong else EtaTheme.typography.body,
                color = if (name == next) EtaTheme.colors.textPrimary else EtaTheme.colors.textSecondary,
            )
        }
    }
}

/**
 * The bands: how many pull-ups the current strength gives on each, from the
 * strongest help to none. The training band of the Volumentag is marked; as
 * the strength grows the reps on every band grow, and the mark moves to a
 * lighter one.
 */
@Composable
private fun BandLadderCard(state: AppState) {
    val ctx = state.overview.context
    val max = state.overview.maxes.getValue(Exercise.PULLUPS)
    val strength = pullStrength(max, ctx.pullupAssistKg, ctx.bodyWeightKg)
    val training = state.overview.prescription(Exercise.PULLUPS, DayType.VOLUME).band
    EtaSurface(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.sm)) {
            ExerciseTitle(Exercise.PULLUPS, trailing = "${ctx.bodyWeightKg} kg Körpergewicht")
            EtaText("Deine Bänder", style = EtaTheme.typography.heading)
            EtaText(
                "Geschätzt aus deinem letzten Test: so viele saubere Klimmzüge schaffst du mit jeder Kombination. " +
                    "Trainiert wird mit der leichtesten Hilfe, die noch genug Wiederholungen hergibt.",
                style = EtaTheme.typography.caption,
                color = EtaTheme.colors.textSecondary,
            )
            bandSetups(state.settings.bands).sortedByDescending { it.assistKg }.forEach { setup ->
                val reps = repsAt(strength, setup.assistKg, ctx.bodyWeightKg)
                val marked = setup == training && !setup.isNone
                Row {
                    EtaText(
                        (if (marked) "▸ " else "   ") + if (setup.isNone) "Ohne Band" else "${setup.label} (${setup.assistKg} kg)",
                        style = if (marked) EtaTheme.typography.bodyStrong else EtaTheme.typography.body,
                        modifier = Modifier.weight(1f),
                    )
                    EtaText(
                        if (reps < 1) "noch keiner" else "≈ ${reps.toInt()} Wdh.",
                        style = EtaTheme.typography.body,
                        color = EtaTheme.colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrescriptionLine(p: Prescription) {
    val sets = p.sets
    val text = if (sets.size > 1 && sets.first().nearFailure) {
        val rest = sets.drop(1)
        "1 × max (~${amountIn(p.measure, sets.first().target)}), dann ${rest.size} × ${amountIn(p.measure, rest.first().target)}"
    } else if (p.dayType == DayType.GTG) {
        "Je ${amountIn(p.measure, sets.first().target)}, über den Tag verteilt"
    } else {
        // A set on one side only ("nur links") is counted apart.
        val extra = sets.count { it.label != null }
        "${sets.size - extra} × ${amountIn(p.measure, sets.first().target)}" +
            (if (p.perSide) (if (p.exercise == Exercise.SQUATS) " je Bein" else " je Seite") else "") +
            sets.firstOrNull { it.label != null }?.let { " + 1 × ${it.label}" }.orEmpty()
    }
    Column {
        EtaText(p.dayType.label, style = EtaTheme.typography.label, color = EtaTheme.colors.accent)
        EtaText(
            "${p.variant}: $text" + rest(p.restSeconds).let { if (it.isEmpty()) "" else " · $it" },
            style = EtaTheme.typography.body,
            color = EtaTheme.colors.textSecondary,
        )
    }
}
