package com.example.etasports.domain.plan

import com.example.etasports.domain.model.Benchmark
import com.example.etasports.domain.model.BenchmarkSource
import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.SetEntry
import com.example.etasports.domain.model.weaker
import com.example.etasports.domain.model.weakerSide
import com.example.etasports.domain.progress.goalsToCelebrate
import com.example.etasports.domain.settings.Settings

/**
 * What a day holds, worked out from the records alone: the Heute tab and the
 * reminder notification both read it, so they cannot disagree.
 */
data class DayOverview(
    val epochDay: Long,
    val isTrainingDay: Boolean,
    val dayType: DayType,
    /** The current maximum of each exercise — the newest benchmark, or the default start. */
    val maxes: Map<Exercise, Int>,
    /** The newest benchmark of each exercise, for the band a pull-up test was done on. */
    val latest: Map<Exercise, Benchmark?>,
    /** Exercises whose two-week test is due today or overdue. */
    val testsDue: List<Exercise>,
    /** Days to the next test, per exercise (zero or less: due). */
    val daysToTest: Map<Exercise, Long>,
    /** Today's sets so far. */
    val setsToday: List<SetEntry>,
    /** The user's choices and the rotation's step, which the prescriptions need besides the max. */
    val context: PlanContext,
    /** Goals reached and not yet congratulated on. */
    val toCelebrate: List<Exercise> = emptyList(),
) {
    /** True once a set of the day's training (not GtG, not an Ergänzung alone) is logged. */
    val trainedToday: Boolean get() = setsToday.any { it.dayType in DayType.ROTATION }

    fun prescription(exercise: Exercise, type: DayType = dayType): Prescription =
        prescribe(exercise, type, maxes.getValue(exercise), context)

    /**
     * What a test of [exercise] starts from: the last result, on its band;
     * squats on the stage trained now, both sides at the max there.
     */
    fun testInput(exercise: Exercise): BenchmarkInput {
        val last = latest[exercise]
        return when {
            exercise == Exercise.SQUATS -> {
                val max = maxes.getValue(exercise)
                BenchmarkInput(max, right = if (squatLevel(context.squatLevel).perLeg) max else -1, level = context.squatLevel)
            }
            last == null -> BenchmarkInput(maxes.getValue(exercise), right = if (exercise.perSide) maxes.getValue(exercise) else -1)
            else -> BenchmarkInput(
                value = last.value,
                right = last.rightValue,
                band = if (last.assistKg > 0) BandSetup(last.assistLabel, last.assistKg) else BandSetup.NONE,
            )
        }
    }

    fun accessory(exercise: Exercise, type: DayType = dayType): Prescription? =
        accessoryFor(exercise, type, maxes.getValue(exercise), context)

    /** Pull-ups possible without band, whatever band the last test was on. */
    val pullupsWithoutBand: Int get() = unassistedMax(maxes.getValue(Exercise.PULLUPS), context)
}

fun dayOverview(
    epochDay: Long,
    isoDayOfWeek: Int,
    settings: Settings,
    benchmarks: List<Benchmark>,
    sets: List<SetEntry>,
): DayOverview {
    val latest = Exercise.entries.associateWith { exercise ->
        benchmarks.filter { it.exercise == exercise }
            .maxWithOrNull(compareBy({ it.epochDay }, { it.createdAt }))
    }
    // The squats train on the stage their last test earned, which may be the next one.
    val squats = latest[Exercise.SQUATS]?.let { squatStanding(it.level, it.weaker()) }
        ?: SquatStanding(0, Exercise.SQUATS.defaultStart)
    val maxes = Exercise.entries.associateWith { e ->
        when (e) {
            Exercise.SQUATS -> squats.max
            else -> latest[e]?.weaker() ?: e.defaultStart
        }
    }
    val daysToTest = Exercise.entries.associateWith { exercise ->
        val lastTest = benchmarks
            .filter { it.exercise == exercise && it.source != BenchmarkSource.MAX_DAY }
            .maxOfOrNull { it.epochDay }
        val interval = if (exercise in settings.maintain) MAINTAIN_TEST_INTERVAL_DAYS else TEST_INTERVAL_DAYS
        daysUntilTest(lastTest, epochDay, interval)
    }
    val ankle = latest[Exercise.ANKLE]
    val planned = sets.filter { it.dayType in DayType.ROTATION }
    val trainedToday = planned.lastOrNull { it.epochDay == epochDay }?.dayType
    val lastBefore = planned.lastOrNull { it.epochDay < epochDay }?.dayType
    val context = PlanContext(
        trainingDaysBefore = planned.filter { it.epochDay < epochDay }.map { it.epochDay }.distinct().size,
        disabled = settings.disabledVariations,
        bands = settings.bands,
        bodyWeightKg = settings.bodyWeightKg,
        pullupAssistKg = latest[Exercise.PULLUPS]?.assistKg ?: 0,
        squatLevel = squats.level,
        ankleCm = ankle?.weaker() ?: -1,
        ankleWeaker = ankle?.weakerSide(),
        maintain = settings.maintain,
        dumbbells = settings.dumbbells,
    )
    return DayOverview(
        epochDay = epochDay,
        isTrainingDay = isoDayOfWeek in settings.trainingDays,
        dayType = dayTypeFor(trainedToday, lastBefore),
        maxes = maxes,
        latest = latest,
        testsDue = Exercise.entries.filter { daysToTest.getValue(it) <= 0 },
        daysToTest = daysToTest,
        setsToday = sets.filter { it.epochDay == epochDay },
        context = context,
        toCelebrate = goalsToCelebrate(latest, settings::goalOf, settings.celebrated, settings.bodyWeightKg),
    )
}
