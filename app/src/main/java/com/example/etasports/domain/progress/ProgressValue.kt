package com.example.etasports.domain.progress

import com.example.etasports.domain.model.Benchmark
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.weaker
import com.example.etasports.domain.plan.squatScore
import com.example.etasports.domain.plan.unassistedEquivalent

/**
 * A benchmark as the number its goal counts in, so that tests done different
 * ways lie on one line:
 *
 * - **pull-ups** on a band as their equivalent without one,
 * - **squats** as the pistol score — stages below zero, pistols above,
 * - **the ankle** as its weaker side,
 * - everything else as it was measured.
 */
fun progressValue(b: Benchmark, bodyWeightKg: Int): Double = when (b.exercise) {
    Exercise.PULLUPS ->
        if (b.assistKg > 0) unassistedEquivalent(b.value, b.assistKg, bodyWeightKg) else b.value.toDouble()
    Exercise.SQUATS -> squatScore(b.level, b.weaker())
    Exercise.ANKLE -> b.weaker().toDouble()
    else -> b.value.toDouble()
}

/** Whether [latest] meets [goal]. */
fun goalReached(latest: Benchmark?, goal: Int, bodyWeightKg: Int): Boolean =
    latest != null && progressValue(latest, bodyWeightKg) >= goal - 1e-9

/**
 * The exercises whose goal is reached and not yet congratulated on — the app
 * says so once per goal. [celebrated] holds, per exercise, the goal last
 * congratulated on; a new goal is a new occasion.
 */
fun goalsToCelebrate(
    latest: Map<Exercise, Benchmark?>,
    goals: (Exercise) -> Int,
    celebrated: Map<Exercise, Int>,
    bodyWeightKg: Int,
): List<Exercise> = Exercise.entries.filter { e ->
    val goal = goals(e)
    celebrated[e] != goal && goalReached(latest[e], goal, bodyWeightKg)
}

/** A next goal to offer: a quarter more, at least one step. */
fun suggestedGoal(exercise: Exercise, goal: Int): Int = when (exercise) {
    Exercise.SQUATS -> goal + maxOf(1, goal / 4)
    Exercise.ANKLE -> goal + 2
    Exercise.PLANK -> ((goal * 1.25).toInt() / 15 + 1) * 15
    else -> goal + maxOf(1, goal / 4)
}
