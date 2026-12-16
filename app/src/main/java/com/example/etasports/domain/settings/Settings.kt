package com.example.etasports.domain.settings

import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.plan.Band
import com.example.etasports.domain.plan.Variations
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

/** Whether the app wears its day palette, its night palette, or asks the phone. */
enum class Brightness(val label: String) {
    SYSTEM("Dem Handy anpassen"),
    LIGHT("Hell"),
    DARK("Dunkel");

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    /** The one after this, round and round: one button steps through all three. */
    fun next(): Brightness = entries[(ordinal + 1) % entries.size]
}

/** Everything the user chose. Times are minutes of the day. */
data class Settings(
    /** False until the first tests are in and the setup is finished. */
    val onboarded: Boolean = false,
    /** ISO day numbers, Monday 1 to Sunday 7. */
    val trainingDays: Set<Int> = setOf(1, 3, 5),
    val remindersOn: Boolean = true,
    val reminderMinute: Int = 18 * 60,
    val gtgOn: Boolean = false,
    val gtgIntervalMinutes: Int = 120,
    val gtgStartMinute: Int = 9 * 60,
    val gtgEndMinute: Int = 20 * 60,
    /** Off: Grease the Groove only on rest days, so it never tires a training day. */
    val gtgOnTrainingDays: Boolean = true,
    val goals: Map<Exercise, Int> = Exercise.entries.associateWith { it.defaultGoal },
    val brightness: Brightness = Brightness.SYSTEM,
    /** Variation ids switched off — by the user, or by default for want of equipment. */
    val disabledVariations: Set<String> = Variations.offByDefault,
    /** The resistance bands owned, for pull-ups. */
    val bands: List<Band> = emptyList(),
    /** Needed to turn a band's help into a share of the pull. */
    val bodyWeightKg: Int = 75,
    /** The dumbbells the user has, in kg; empty for none. */
    val dumbbells: List<Int> = emptyList(),
    /** Exercises whose goal is reached and whose level is only kept. */
    val maintain: Set<Exercise> = emptySet(),
    /** Per exercise, the goal last congratulated on, so the congratulation comes once. */
    val celebrated: Map<Exercise, Int> = emptyMap(),
) {
    fun goalOf(exercise: Exercise): Int = goals[exercise] ?: exercise.defaultGoal
}

enum class ReminderKind { TRAINING, GTG }

/** One moment a notification is due. */
data class ReminderEvent(val at: LocalDateTime, val kind: ReminderKind)

/**
 * The first reminder strictly after [now], or null if none is switched on.
 *
 * Only ever one alarm stands, aimed at this; when it rings it asks again. That
 * is the shape Eta's reminders have, and the only one in which a missed re-aim
 * cannot silence every reminder after it unnoticed: each one re-aims anew.
 */
fun nextReminder(now: LocalDateTime, settings: Settings): ReminderEvent? {
    for (offset in 0..7) {
        val date = now.date.plus(offset, DateTimeUnit.DAY)
        val training = date.dayOfWeek.isoDayNumber in settings.trainingDays
        val candidates = buildList {
            if (settings.remindersOn && training) {
                add(ReminderEvent(LocalDateTime(date, timeOf(settings.reminderMinute)), ReminderKind.TRAINING))
            }
            if (settings.gtgOn && (settings.gtgOnTrainingDays || !training)) {
                gtgMinutes(settings).forEach { minute ->
                    add(ReminderEvent(LocalDateTime(date, timeOf(minute)), ReminderKind.GTG))
                }
            }
        }
        candidates
            .filter { it.at > now }
            .minByOrNull { it.at }
            ?.let { return it }
    }
    return null
}

/** The minutes of the day a Grease-the-Groove reminder goes out at. */
fun gtgMinutes(settings: Settings): List<Int> {
    val step = settings.gtgIntervalMinutes.coerceAtLeast(15)
    val end = settings.gtgEndMinute.coerceAtMost(24 * 60 - 1)
    if (settings.gtgStartMinute > end) return emptyList()
    return (settings.gtgStartMinute..end step step).toList()
}

private fun timeOf(minuteOfDay: Int): LocalTime {
    val m = minuteOfDay.coerceIn(0, 24 * 60 - 1)
    return LocalTime(m / 60, m % 60)
}

/** "18:05" */
fun formatMinute(minuteOfDay: Int): String =
    "${(minuteOfDay / 60).toString().padStart(2, '0')}:${(minuteOfDay % 60).toString().padStart(2, '0')}"
