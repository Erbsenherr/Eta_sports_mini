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
    /** Exercises whose two-week test is due today or overdue. */
    val testsDue: List<Exercise>,
    /** Days to the next test, per exercise (zero or less: due). */
    val daysToTest: Map<Exercise, Long>,
    /** Today's sets so far. */
    val setsToday: List<SetEntry>,
) {
    fun prescription(exercise: Exercise, type: DayType = dayType): Prescription =
        prescribe(exercise, type, maxes.getValue(exercise))
}

fun dayOverview(
    epochDay: Long,
    isoDayOfWeek: Int,
    settings: Settings,
    benchmarks: List<Benchmark>,
    sets: List<SetEntry>,
): DayOverview {
    val maxes = Exercise.entries.associateWith { exercise ->
        benchmarks.filter { it.exercise == exercise }
            .maxWithOrNull(compareBy({ it.epochDay }, { it.createdAt }))
            ?.value ?: exercise.defaultStart
    }
    val daysToTest = Exercise.entries.associateWith { exercise ->
        val lastTest = benchmarks
            .filter { it.exercise == exercise && it.source != BenchmarkSource.MAX_DAY }
            .maxOfOrNull { it.epochDay }
        daysUntilTest(lastTest, epochDay)
    }
    val planned = sets.filter { it.dayType != DayType.GTG }
    val trainedToday = planned.lastOrNull { it.epochDay == epochDay }?.dayType
    val lastBefore = planned.lastOrNull { it.epochDay < epochDay }?.dayType
    return DayOverview(
        epochDay = epochDay,
        isTrainingDay = isoDayOfWeek in settings.trainingDays,
        dayType = dayTypeFor(trainedToday, lastBefore),
        maxes = maxes,
        testsDue = Exercise.entries.filter { daysToTest.getValue(it) <= 0 },
        daysToTest = daysToTest,
        setsToday = sets.filter { it.epochDay == epochDay },
    )
}
