package com.example.etasports.data.repository

import com.example.etasports.data.local.TrainingDao
import com.example.etasports.domain.model.Benchmark
import com.example.etasports.domain.model.BenchmarkSource
import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.SetEntry
import com.example.etasports.domain.plan.BenchmarkInput
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow

/** Benchmarks and logged sets, with the clock taken from the container. */
class TrainingRepository(
    private val dao: TrainingDao,
    private val clock: Clock,
) {
    val benchmarks: Flow<List<Benchmark>> = dao.observeBenchmarks()
    val sets: Flow<List<SetEntry>> = dao.observeSets()

    suspend fun allBenchmarks(): List<Benchmark> = dao.benchmarks()
    suspend fun allSets(): List<SetEntry> = dao.sets()

    suspend fun addBenchmark(
        exercise: Exercise,
        epochDay: Long,
        input: BenchmarkInput,
        source: BenchmarkSource,
    ) {
        dao.upsertBenchmark(
            Benchmark(
                exercise = exercise,
                epochDay = epochDay,
                value = input.value.coerceAtLeast(0),
                source = source,
                createdAt = clock.now().toEpochMilliseconds(),
                assistKg = input.band.assistKg,
                assistLabel = input.band.label,
                level = input.level,
                rightValue = if (input.right < 0) -1 else input.right,
            ),
        )
    }

    suspend fun deleteBenchmark(id: String) = dao.deleteBenchmark(id)

    suspend fun logSet(
        exercise: Exercise,
        epochDay: Long,
        dayType: DayType,
        setIndex: Int,
        target: Int,
        actual: Int,
        variant: String,
    ) {
        dao.upsertSet(
            SetEntry(
                exercise = exercise,
                epochDay = epochDay,
                dayType = dayType,
                setIndex = setIndex,
                target = target,
                actual = actual.coerceAtLeast(0),
                variant = variant,
                createdAt = clock.now().toEpochMilliseconds(),
            ),
        )
    }

    suspend fun deleteSet(id: String) = dao.deleteSet(id)
}

/** The newest benchmark of [exercise] among [all], or null. */
fun List<Benchmark>.latestOf(exercise: Exercise): Benchmark? =
    filter { it.exercise == exercise }.maxWithOrNull(compareBy({ it.epochDay }, { it.createdAt }))

/** The newest benchmark that came from a test (or the start), which the two-week rhythm counts from. */
fun List<Benchmark>.lastTestOf(exercise: Exercise): Benchmark? =
    filter { it.exercise == exercise && it.source != BenchmarkSource.MAX_DAY }
        .maxWithOrNull(compareBy({ it.epochDay }, { it.createdAt }))
