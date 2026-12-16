package com.example.etasports.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.etasports.domain.model.Benchmark
import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.plan.BenchmarkInput
import com.example.etasports.domain.plan.squatLevel
import com.example.etasports.domain.model.Measure
import com.example.etasports.domain.model.weakerSide
import com.example.etasports.domain.progress.progressValue
import com.example.etasports.ui.format.goalText
import com.example.etasports.ui.format.progressDelta
import com.example.etasports.ui.format.progressText
import com.example.etasports.domain.plan.bandSetups
import com.example.etasports.domain.progress.Point
import com.example.etasports.domain.progress.Verdict
import com.example.etasports.domain.progress.assess
import com.example.etasports.ui.components.BarChart
import com.example.etasports.ui.components.BenchmarkDialog
import com.example.etasports.ui.components.ChartBar
import com.example.etasports.ui.components.ChartPoint
import com.example.etasports.ui.components.ConfirmDialog
import com.example.etasports.ui.components.EtaButton
import com.example.etasports.ui.components.EtaButtonStyle
import com.example.etasports.ui.components.EtaLink
import com.example.etasports.ui.components.EtaSurface
import com.example.etasports.ui.components.EtaText
import com.example.etasports.ui.components.ExerciseTitle
import com.example.etasports.ui.components.LineChart
import com.example.etasports.ui.format.amount
import com.example.etasports.ui.format.longDate
import com.example.etasports.ui.format.shortDate
import com.example.etasports.ui.root.AppState
import com.example.etasports.ui.theme.EtaTheme
import com.example.etasports.ui.theme.colorOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

/** How many weeks the volume chart shows. */
private const val VOLUME_WEEKS = 8

/**
 * Progress: for each exercise what the tests say, the tests over time against
 * the goal, and the volume trained per week.
 */
@Composable
fun HistoryScreen(
    state: AppState,
    onAddBenchmark: (Exercise, BenchmarkInput) -> Unit,
    onDeleteBenchmark: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var testing by remember { mutableStateOf<Exercise?>(null) }
    var deleting by remember { mutableStateOf<Benchmark?>(null) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(EtaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.lg),
    ) {
        EtaText("Verlauf", style = EtaTheme.typography.display)
        Exercise.entries.forEach { exercise ->
            key(exercise) {
                ExerciseHistory(
                    state = state,
                    exercise = exercise,
                    onTest = { testing = exercise },
                    onDelete = { deleting = it },
                )
            }
        }
    }

    testing?.let { exercise ->
        BenchmarkDialog(
            exercise = exercise,
            initial = state.overview.testInput(exercise),
            setups = bandSetups(state.settings.bands),
            onDismiss = { testing = null },
            onSave = { input ->
                onAddBenchmark(exercise, input)
                testing = null
            },
        )
    }
    deleting?.let { benchmark ->
        ConfirmDialog(
            title = "Wert löschen?",
            message = "${benchmark.exercise.label}, ${describe(benchmark)} vom ${longDate(benchmark.epochDay)}.",
            confirm = "Löschen",
            onDismiss = { deleting = null },
            onConfirm = {
                onDeleteBenchmark(benchmark.id)
                deleting = null
            },
        )
    }
}

@Composable
private fun ExerciseHistory(
    state: AppState,
    exercise: Exercise,
    onTest: () -> Unit,
    onDelete: (Benchmark) -> Unit,
) {
    val goal = state.settings.goalOf(exercise)
    val benchmarks = state.benchmarks.filter { it.exercise == exercise }
    val bw = state.settings.bodyWeightKg
    // Pull-ups on a band count as their equivalent without one, so tests on
    // different bands lie on one line. Without bands this is the plain value.
    val usesBands = exercise == Exercise.PULLUPS && benchmarks.any { it.assistKg > 0 }
    fun valueOf(b: Benchmark): Double = progressValue(b, bw)
    val assessment = assess(benchmarks.map { Point(it.epochDay, valueOf(it)) }, goal)
    var showAll by remember { mutableStateOf(false) }

    EtaSurface(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(EtaTheme.spacing.md)) {
            ExerciseTitle(exercise, trailing = "Ziel: " + goalText(exercise, goal))

            if (assessment != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtaText(
                        progressText(exercise, assessment.latest) + if (usesBands) " ohne Band" else "",
                        style = EtaTheme.typography.title,
                        modifier = Modifier.weight(1f),
                    )
                    EtaText(
                        assessment.verdict.label,
                        style = EtaTheme.typography.label,
                        color = when (assessment.verdict) {
                            Verdict.IMPROVING, Verdict.GOAL_REACHED -> EtaTheme.colors.success
                            Verdict.PLATEAU -> EtaTheme.colors.warning
                            Verdict.DECLINING -> EtaTheme.colors.danger
                            Verdict.FIRST -> EtaTheme.colors.textMuted
                        },
                    )
                }
                val facts = buildList {
                    assessment.delta?.let { add(progressDelta(exercise, it, assessment.latest) + " zum letzten Test") }
                    // A percentage of a score that starts below zero means nothing.
                    assessment.sinceStartPercent?.takeIf { exercise != Exercise.SQUATS }?.let { add((if (it >= 0) "+" else "") + "$it % seit dem Start") }
                    assessment.perWeek?.let { add("Trend " + (if (it >= 0) "+" else "") + "%.1f".format(it) + " pro Woche") }
                }
                if (facts.isNotEmpty()) {
                    EtaText(facts.joinToString(" · "), style = EtaTheme.typography.caption, color = EtaTheme.colors.textSecondary)
                }
                assessment.goalEpochDay?.let {
                    EtaText(
                        "Bei diesem Tempo erreichst du dein Ziel um den ${longDate(it)}.",
                        style = EtaTheme.typography.body,
                        color = EtaTheme.colors.accent,
                    )
                }
                EtaText(assessment.advice, style = EtaTheme.typography.body, color = EtaTheme.colors.textSecondary)
            }

            EtaText("Maximum über die Zeit", style = EtaTheme.typography.label, color = EtaTheme.colors.textMuted)
            LineChart(
                points = benchmarks.map { ChartPoint(it.epochDay, valueOf(it).toFloat()) },
                color = colorOf(exercise),
                goal = goal,
                unit = when (exercise.measure) {
                    Measure.SECONDS -> " s"
                    Measure.CM -> " cm"
                    Measure.REPS -> ""
                },
            )

            if (usesBands) {
                EtaText(
                    "Tests mit Band sind auf Klimmzüge ohne Band umgerechnet (geschätzt, bei $bw kg Körpergewicht). " +
                        "Unter null heißt: der erste saubere Klimmzug fehlt noch.",
                    style = EtaTheme.typography.caption,
                    color = EtaTheme.colors.textMuted,
                )
            }

            if (exercise == Exercise.SQUATS) {
                EtaText(
                    "Unter null: die Stufen vor der Pistol, je Stufe eins (−1 ist die Stufe direkt davor). " +
                        "Ab null: Pistol Squats auf dem schwächeren Bein.",
                    style = EtaTheme.typography.caption,
                    color = EtaTheme.colors.textMuted,
                )
            }
            if (exercise.perSide) {
                state.overview.latest[exercise]
                    ?.weakerSide()
                    ?.let { side ->
                        EtaText(
                            "Die ${side.label}e Seite ist schwächer — sie zählt für den Fortschritt und bekommt im Training mehr.",
                            style = EtaTheme.typography.caption,
                            color = EtaTheme.colors.textMuted,
                        )
                    }
            }

            // The ankle's training mixes reps and seconds, so a weekly total says nothing.
            if (exercise != Exercise.ANKLE) {
                EtaText("Trainiert pro Woche", style = EtaTheme.typography.label, color = EtaTheme.colors.textMuted)
                BarChart(bars = weeklyVolume(state, exercise), color = colorOf(exercise))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                EtaButton("Test eintragen", onClick = onTest, style = EtaButtonStyle.Secondary)
                if (benchmarks.size > 1) {
                    Spacer(Modifier.weight(1f))
                    EtaLink(if (showAll) "Weniger" else "Alle Werte", onClick = { showAll = !showAll })
                }
            }
            val listed = benchmarks.sortedByDescending { it.epochDay }.let { if (showAll) it else it.take(1) }
            listed.forEach { benchmark ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtaText(
                        "${shortDate(benchmark.epochDay)}  ${describe(benchmark)} · ${benchmark.source.label}",
                        style = EtaTheme.typography.body,
                        color = EtaTheme.colors.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    if (showAll) EtaLink("Löschen", onClick = { onDelete(benchmark) })
                }
            }
        }
    }
}

/**
 * The total of [exercise] done per week — planned sets and GtG together — for
 * the last [VOLUME_WEEKS] weeks, Monday to Sunday, labelled by their Monday.
 */
private fun weeklyVolume(state: AppState, exercise: Exercise): List<ChartBar> {
    val today = state.overview.epochDay
    val monday = today - (LocalDate.fromEpochDays(today).dayOfWeek.isoDayNumber - 1)
    return (VOLUME_WEEKS - 1 downTo 0).map { back ->
        val start = monday - back * 7L
        val total = state.sets
            // Main sets and GtG: an Ergänzung may count in other units, and is another movement.
            .filter { it.exercise == exercise && it.dayType != DayType.ACCESSORY && it.epochDay in start until start + 7 }
            .sumOf { it.actual }
        ChartBar(label = shortDate(start).dropLast(1).let { if (back % 2 == 0) it else "" }, value = total)
    }
}

/** "7 Wdh. mit Band Rot", "Split Squats: links 8, rechts 10 Wdh." */
private fun describe(b: Benchmark): String {
    val values = if (b.rightValue >= 0) {
        "links ${b.value}, rechts " + amount(b.exercise, b.rightValue)
    } else {
        amount(b.exercise, b.value)
    }
    val stage = if (b.exercise == Exercise.SQUATS) squatLevel(b.level).name + ": " else ""
    return stage + values + if (b.assistKg > 0) " mit Band ${b.assistLabel}" else ""
}
