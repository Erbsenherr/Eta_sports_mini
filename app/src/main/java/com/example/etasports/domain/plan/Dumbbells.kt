package com.example.etasports.domain.plan

import kotlin.math.floor

/** Weights offered with one tap in the settings, in kg. */
val DUMBBELL_PRESETS = listOf(2, 4, 5, 6, 8, 10, 12, 15, 20, 25)

/**
 * The share of the body weight a squat moves: everything above the knees,
 * roughly. Two legs or one, it is the same body.
 */
private const val SQUAT_BODY_SHARE = 0.85

/** The reps a loaded set aims at on the Krafttag, and on the pistol stage. */
const val DUMBBELL_TARGET_REPS = 8
const val DUMBBELL_PISTOL_REPS = 5

/** A dumbbell, and the reps it gives on the current stage. */
data class DumbbellChoice(val kg: Int, val reps: Int)

/**
 * The heaviest of [dumbbells] that still allows [targetReps] on a stage done
 * [max] times without one — by Epley, as for the bands:
 * `(body + weight) × (1 + reps/30)` stays the same. Null when even the
 * lightest is too heavy, or there are none.
 *
 * As the max grows, the choice moves to a heavier dumbbell by itself.
 */
fun dumbbellFor(max: Int, dumbbells: List<Int>, bodyWeightKg: Int, targetReps: Int): DumbbellChoice? {
    val body = bodyWeightKg.coerceAtLeast(30) * SQUAT_BODY_SHARE
    val strength = body * (1 + max.coerceAtLeast(0) / 30.0)
    return dumbbells.filter { it > 0 }.sortedDescending().firstNotNullOfOrNull { kg ->
        val reps = floor(30 * (strength / (body + kg) - 1)).toInt()
        if (reps >= targetReps) DumbbellChoice(kg, reps.coerceAtMost(12)) else null
    }
}

/**
 * The counterweight of the counterweight pistol: 2–5 kg balance best, more
 * helps more. The lightest dumbbell from 2 kg, or the lightest there is.
 */
fun counterweightOf(dumbbells: List<Int>): Int? {
    val sorted = dumbbells.filter { it > 0 }.sorted()
    return sorted.firstOrNull { it >= 2 } ?: sorted.lastOrNull()
}
