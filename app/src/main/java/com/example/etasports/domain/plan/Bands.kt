package com.example.etasports.domain.plan

import kotlin.math.floor

/** A resistance band the user owns, and how much it takes off a pull-up, in kg. */
data class Band(val name: String, val assistKg: Int)

/**
 * What can hang from the bar: no band, one band, or two together — two bands
 * add up. [label] is what the screen says, "Rot + Gelb".
 */
data class BandSetup(val label: String, val assistKg: Int) {
    val isNone: Boolean get() = assistKg <= 0

    companion object {
        val NONE = BandSetup("", 0)
    }
}

/**
 * Typical loop bands. The colours are not a standard — every maker sells its own
 * scale — so these only fill the field, and the user corrects it from the label
 * on their band. The values are a middle of the range the makers print: a band
 * helps most at the bottom of a pull-up, where it is stretched furthest.
 */
val BAND_PRESETS = listOf(
    Band("Gelb", 7),
    Band("Rot", 12),
    Band("Schwarz", 18),
    Band("Lila", 25),
    Band("Grün", 32),
    Band("Blau", 40),
)

/** Every setup [bands] allow — none, each alone, each pair — from least to most help. */
fun bandSetups(bands: List<Band>): List<BandSetup> {
    val singles = bands.map { BandSetup(it.name, it.assistKg) }
    val pairs = bands.indices.flatMap { i ->
        (i + 1 until bands.size).map { j ->
            BandSetup("${bands[i].name} + ${bands[j].name}", bands[i].assistKg + bands[j].assistKg)
        }
    }
    return (listOf(BandSetup.NONE) + singles + pairs).sortedBy { it.assistKg }
}

/**
 * Pull-up strength, as the most one could pull for a single repetition, in kg:
 * Epley's estimate, `load × (1 + reps / 30)`, with the load being the body
 * weight less what the band took off.
 *
 * Epley is a formula for weights, and a band does not help evenly through the
 * movement; this is an estimate to choose a band by, not a measurement.
 */
fun pullStrength(reps: Int, assistKg: Int, bodyWeightKg: Int): Double {
    val load = loadOf(assistKg, bodyWeightKg)
    return load * (1 + reps / 30.0)
}

/** How many pull-ups [strength] gives with [assistKg] of help, as a real number; negative is "not one". */
fun repsAt(strength: Double, assistKg: Int, bodyWeightKg: Int): Double =
    30 * (strength / loadOf(assistKg, bodyWeightKg) - 1)

/** [repsAt] in whole repetitions, never below zero. */
fun wholeRepsAt(strength: Double, assistKg: Int, bodyWeightKg: Int): Int =
    floor(repsAt(strength, assistKg, bodyWeightKg) + 1e-6).toInt().coerceAtLeast(0)

/**
 * A pull-up benchmark as pull-ups without a band, so that tests on different
 * bands can be compared and drawn on one line. Exact for a test without band;
 * below zero it says how far one clean pull-up still is.
 */
fun unassistedEquivalent(reps: Int, assistKg: Int, bodyWeightKg: Int): Double =
    repsAt(pullStrength(reps, assistKg, bodyWeightKg), 0, bodyWeightKg)

/** The weight actually pulled. A band can never take more than most of the body. */
private fun loadOf(assistKg: Int, bodyWeightKg: Int): Double {
    val body = bodyWeightKg.coerceAtLeast(30).toDouble()
    return (body - assistKg.coerceAtLeast(0)).coerceAtLeast(body * 0.2)
}

/**
 * The least help with which [strength] still manages [reps] — the band to train
 * on. Less help is the progression: as the strength grows, this moves to a
 * lighter band on its own. If even the strongest setup falls short, that one.
 */
fun lightestSetupFor(reps: Int, strength: Double, setups: List<BandSetup>, bodyWeightKg: Int): BandSetup {
    val sorted = setups.sortedBy { it.assistKg }
    return sorted.firstOrNull { repsAt(strength, it.assistKg, bodyWeightKg) >= reps - 1e-6 }
        ?: sorted.last()
}
