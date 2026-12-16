package com.example.etasports.ui.format

import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.Measure
import com.example.etasports.domain.plan.PISTOL_LEVEL
import com.example.etasports.domain.plan.squatLevel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** "16.12." */
fun shortDate(epochDay: Long): String {
    val d = LocalDate.fromEpochDays(epochDay)
    return "${d.day.toString().padStart(2, '0')}.${d.month.number.toString().padStart(2, '0')}."
}

/** "16.12.2026" */
fun longDate(epochDay: Long): String = shortDate(epochDay) + LocalDate.fromEpochDays(epochDay).year

/** "20 Wdh." or "1:30 min" — a value as its exercise counts it. */
fun amount(exercise: Exercise, value: Int): String = amountIn(exercise.measure, value)

/** A value in [measure]: an Ergänzung may count seconds where its exercise counts reps. */
fun amountIn(measure: Measure, value: Int): String = when (measure) {
    Measure.REPS -> "$value Wdh."
    Measure.SECONDS -> seconds(value)
    Measure.CM -> "$value cm"
}

/** A value that may not be whole — a pull-up test on a band, counted without one: "≈ 2,4 Wdh.". */
fun approxAmount(exercise: Exercise, value: Double): String {
    val whole = Math.round(value)
    return if (kotlin.math.abs(value - whole) < 0.05) {
        amount(exercise, whole.toInt())
    } else {
        "≈ " + String.format(java.util.Locale.GERMAN, "%.1f", value) + " " + exercise.measure.short
    }
}

/** A goal as it reads: "15 Wdh.", "5 Pistols je Bein", "12 cm je Seite". */
fun goalText(exercise: Exercise, goal: Int): String = when (exercise) {
    Exercise.SQUATS -> "$goal Pistols je Bein"
    Exercise.ANKLE -> "$goal cm je Seite"
    else -> amount(exercise, goal)
}

/**
 * A progress value as its goal counts it. Squats are a score: from zero up the
 * pistols per leg, below zero the stage of the ladder and how far along it.
 */
fun progressText(exercise: Exercise, value: Double): String = when {
    exercise == Exercise.SQUATS && value < 0 -> {
        val stage = kotlin.math.floor(value).toInt() + PISTOL_LEVEL
        val percent = ((value - kotlin.math.floor(value)) * 100).toInt()
        "Stufe ${stage + 1}: ${squatLevel(stage).name}" + if (percent > 0) " ($percent %)" else ""
    }
    exercise == Exercise.SQUATS -> approxAmount(exercise, value).replace("Wdh.", "Pistols")
    else -> approxAmount(exercise, value)
}

/** A change in a progress value: squats below the pistol in stages, else as [approxAmount]. */
fun progressDelta(exercise: Exercise, delta: Double, latest: Double): String {
    val sign = if (delta >= 0) "+" else "−"
    val size = kotlin.math.abs(delta)
    return if (exercise == Exercise.SQUATS && latest < 0) {
        sign + String.format(java.util.Locale.GERMAN, "%.1f", size) + " Stufen"
    } else {
        sign + approxAmount(exercise, size)
    }
}

/** "45 s" under a minute, "1:30 min" from one. */
fun seconds(value: Int): String =
    if (value < 60) "$value s" else "${value / 60}:${(value % 60).toString().padStart(2, '0')} min"

/** The rest between sets: "90 s Pause", "2 min Pause". */
fun rest(secondsValue: Int): String = when {
    secondsValue <= 0 -> ""
    secondsValue % 60 == 0 -> "${secondsValue / 60} min Pause"
    secondsValue > 60 -> "${secondsValue / 60}:${(secondsValue % 60).toString().padStart(2, '0')} min Pause"
    else -> "$secondsValue s Pause"
}

val WEEKDAY_SHORT = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
val WEEKDAY_LONG = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")
