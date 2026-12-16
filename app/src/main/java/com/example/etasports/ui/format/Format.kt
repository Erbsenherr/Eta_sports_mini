package com.example.etasports.ui.format

import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.Measure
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
fun amount(exercise: Exercise, value: Int): String = when (exercise.measure) {
    Measure.REPS -> "$value Wdh."
    Measure.SECONDS -> seconds(value)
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
