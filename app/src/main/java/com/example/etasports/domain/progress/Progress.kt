package com.example.etasports.domain.progress

import kotlin.math.abs
import kotlin.math.ceil

/**
 * One measured maximum on a day, as the assessment needs it. A real number: a
 * pull-up test on a band counts as its equivalent without one.
 */
data class Point(val epochDay: Long, val value: Double) {
    constructor(epochDay: Long, value: Int) : this(epochDay, value.toDouble())
}

/** What the tests say, in one word. */
enum class Verdict(val label: String) {
    /** One test only: nothing to compare yet. */
    FIRST("Erster Wert"),
    IMPROVING("Fortschritt"),
    PLATEAU("Plateau"),
    DECLINING("Rückschritt"),
    GOAL_REACHED("Ziel erreicht"),
}

/** The assessment of one exercise, from its benchmarks. */
data class Assessment(
    val verdict: Verdict,
    val latest: Double,
    /** Change against the test before, or null with only one. */
    val delta: Double?,
    /** Change against the first test, in percent, or null with only one (or a first value of zero or less). */
    val sinceStartPercent: Int?,
    /** The trend across the recent tests, in units per week. */
    val perWeek: Double?,
    /** When the goal will be reached at that trend, as an epoch day — null if it is not rising. */
    val goalEpochDay: Long?,
    /** One sentence for the user. */
    val advice: String,
)

/** How many of the newest tests the trend is fitted to. */
private const val TREND_WINDOW = 6

/**
 * Judges [points] (any order) against [goal].
 *
 * The trend is a least-squares line through the last [TREND_WINDOW] tests. A
 * change under 3 % of the latest value, and under one unit, between the last
 * two tests counts as a plateau: that much is noise, not progress.
 */
fun assess(points: List<Point>, goal: Int): Assessment? {
    if (points.isEmpty()) return null
    val sorted = points.sortedBy { it.epochDay }
    val latest = sorted.last()
    val first = sorted.first()
    val previous = sorted.getOrNull(sorted.size - 2)

    val delta = previous?.let { latest.value - it.value }
    val sinceStart = if (sorted.size > 1 && first.value > 0.0) {
        ((latest.value - first.value) * 100.0 / first.value).toInt()
    } else {
        null
    }
    val perWeek = slopePerDay(sorted.takeLast(TREND_WINDOW))?.times(7)
    val goalDay = if (latest.value < goal && perWeek != null && perWeek > 0.0) {
        // Less a hair, so a floating-point 77.0000001 days stays 77.
        latest.epochDay + ceil((goal - latest.value) / (perWeek / 7) - 1e-6).toLong()
    } else {
        null
    }

    val verdict = when {
        latest.value >= goal -> Verdict.GOAL_REACHED
        delta == null -> Verdict.FIRST
        delta < 0 && abs(delta) >= noise(latest.value) -> Verdict.DECLINING
        abs(delta) < noise(latest.value) -> Verdict.PLATEAU
        else -> Verdict.IMPROVING
    }
    val advice = when (verdict) {
        Verdict.FIRST -> "Der nächste Test in zwei Wochen zeigt den ersten Fortschritt."
        Verdict.IMPROVING -> "Weiter so — die Satzgrößen wachsen mit dem neuen Wert."
        Verdict.PLATEAU -> "Kein Fortschritt seit dem letzten Test. Achte auf Schlaf und Pausen; " +
            "eine leichtere Woche (nur Volumentage mit 50 %) löst ein Plateau oft. " +
            "Auch eine andere Variante oder ein anderer Griff kann den Knoten lösen."
        Verdict.DECLINING -> "Weniger als beim letzten Test. Gönn dir ein paar Tage mehr Erholung " +
            "und lass Grease the Groove weg, bis es wieder steigt."
        Verdict.GOAL_REACHED -> "Ziel erreicht! Setz dir in den Einstellungen ein neues."
    }
    return Assessment(verdict, latest.value, delta, sinceStart, perWeek, goalDay, advice)
}

/** How small a change still counts as none: 3 % of the value, at least one. */
private fun noise(value: Double): Double = maxOf(1.0, ceil(value * 0.03))

/** The least-squares slope through [points], in units per day; null below two distinct days. */
internal fun slopePerDay(points: List<Point>): Double? {
    if (points.size < 2) return null
    val xs = points.map { it.epochDay.toDouble() }
    val ys = points.map { it.value }
    val mx = xs.average()
    val my = ys.average()
    val sxx = xs.sumOf { (it - mx) * (it - mx) }
    if (sxx == 0.0) return null
    val sxy = xs.indices.sumOf { (xs[it] - mx) * (ys[it] - my) }
    return sxy / sxx
}
