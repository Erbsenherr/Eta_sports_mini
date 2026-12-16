package com.example.etasports.domain.plan

import com.example.etasports.domain.model.Benchmark
import com.example.etasports.domain.model.BenchmarkSource
import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.SetEntry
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
) {
    /** True once a set of the day's training (not GtG, not an Ergänzung alone) is logged. */
    val trainedToday: Boolean get() = setsToday.any { it.dayType in DayType.ROTATION }

    fun prescription(exercise: Exercise, type: DayType = dayType): Prescription =
        prescribe(exercise, type, maxes.getValue(exercise), context)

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
    val maxes = Exercise.entries.associateWith { latest[it]?.value ?: it.defaultStart }
    val daysToTest = Exercise.entries.associateWith { exercise ->
        val lastTest = benchmarks
            .filter { it.exercise == exercise && it.source != BenchmarkSource.MAX_DAY }
            .maxOfOrNull { it.epochDay }
        daysUntilTest(lastTest, epochDay)
    }
    val planned = sets.filter { it.dayType in DayType.ROTATION }
    val trainedToday = planned.lastOrNull { it.epochDay == epochDay }?.dayType
    val lastBefore = planned.lastOrNull { it.epochDay < epochDay }?.dayType
    val context = PlanContext(
        trainingDaysBefore = planned.filter { it.epochDay < epochDay }.map { it.epochDay }.distinct().size,
        disabled = settings.disabledVariations,
        bands = settings.bands,
        bodyWeightKg = settings.bodyWeightKg,
        pullupAssistKg = latest[Exercise.PULLUPS]?.assistKg ?: 0,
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
    )
}
