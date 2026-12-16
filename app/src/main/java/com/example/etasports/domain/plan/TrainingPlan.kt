package com.example.etasports.domain.plan

import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import kotlin.math.max
import kotlin.math.roundToInt

/** One set of a prescription: how many, and whether it goes to just short of failure. */
data class PlannedSet(val target: Int, val nearFailure: Boolean = false)

/**
 * What a day asks of one exercise: the variant, its sets, and the pause between them.
 */
data class Prescription(
    val exercise: Exercise,
    val dayType: DayType,
    val variant: String,
    val sets: List<PlannedSet>,
    val restSeconds: Int,
    /** One line on how to do it, shown under the sets. */
    val note: String,
)

/** How far a test lies apart from the last, as the plan says: every two weeks. */
const val TEST_INTERVAL_DAYS = 14

/** Below this many pull-ups the plan trains the movement with negatives instead. */
const val PULLUP_BEGINNER_MAX = 3

private fun share(max: Int, fraction: Double): Int = max(1, (max * fraction).roundToInt())

/**
 * The prescription for [exercise] on a day of [dayType], from the current [max].
 *
 * The push-up plan is the one in the brief:
 * - **Volumentag:** 5–6 sets at 60–70 % of the max (here 5 at 65 %, a sixth if
 *   they went easily), 1–2 minutes' pause.
 * - **Maximaltag:** one set to just short of failure, then 2–3 more at about
 *   half, with a shorter pause.
 * - **Krafttag:** a harder variant, 4 sets of 6–10.
 * - **Grease the Groove:** easy sets of about 50 %, never to exhaustion.
 *
 * Pull-ups and the plank follow the same pattern. Pull-ups rest longer, and
 * below [PULLUP_BEGINNER_MAX] they are trained with negatives until a few clean
 * ones are there. The plank counts seconds held instead of repetitions.
 */
fun prescribe(exercise: Exercise, dayType: DayType, max: Int): Prescription {
    val m = max.coerceAtLeast(0)
    return when (exercise) {
        Exercise.PUSHUPS -> pushups(dayType, m)
        Exercise.PULLUPS -> if (m < PULLUP_BEGINNER_MAX) pullupsBeginner(dayType, m) else pullups(dayType, m)
        Exercise.PLANK -> plank(dayType, m)
    }
}

private fun pushups(dayType: DayType, m: Int): Prescription = when (dayType) {
    DayType.VOLUME -> Prescription(
        Exercise.PUSHUPS, dayType, "Liegestütze",
        sets = List(5) { PlannedSet(share(m, 0.65)) },
        restSeconds = 90,
        note = "Saubere Wiederholungen. Ging es leicht, häng einen 6. Satz an.",
    )
    DayType.MAX -> Prescription(
        Exercise.PUSHUPS, dayType, "Liegestütze",
        sets = listOf(PlannedSet(max(1, m), nearFailure = true)) + List(3) { PlannedSet(share(m, 0.5)) },
        restSeconds = 60,
        note = "Erster Satz bis kurz vor dem Versagen — schaffst du mehr als das Ziel, zählt das als neuer Höchstwert.",
    )
    DayType.STRENGTH -> Prescription(
        Exercise.PUSHUPS, dayType,
        variant = when {
            m < 12 -> "Tempo-Liegestütze (3 s ablassen)"
            m < 30 -> "Liegestütze mit erhöhten Füßen"
            else -> "Diamant-Liegestütze"
        },
        sets = List(4) { PlannedSet(8) },
        restSeconds = 120,
        note = "6–10 Wiederholungen pro Satz. Schaffst du 10 locker, nimm die Variante schwerer.",
    )
    DayType.GTG -> Prescription(
        Exercise.PUSHUPS, dayType, "Liegestütze",
        sets = listOf(PlannedSet(share(m, 0.5))),
        restSeconds = 0,
        note = "Locker, nie bis zur Erschöpfung. Über den Tag verteilt.",
    )
}

private fun pullups(dayType: DayType, m: Int): Prescription = when (dayType) {
    DayType.VOLUME -> Prescription(
        Exercise.PULLUPS, dayType, "Klimmzüge",
        sets = List(5) { PlannedSet(share(m, 0.65)) },
        restSeconds = 120,
        note = "Volle Streckung unten, Kinn über die Stange. Ging es leicht, häng einen 6. Satz an.",
    )
    DayType.MAX -> Prescription(
        Exercise.PULLUPS, dayType, "Klimmzüge",
        sets = listOf(PlannedSet(m, nearFailure = true)) + List(3) { PlannedSet(share(m, 0.5)) },
        restSeconds = 90,
        note = "Erster Satz bis kurz vor dem Versagen, dann drei kürzere Sätze.",
    )
    DayType.STRENGTH -> Prescription(
        Exercise.PULLUPS, dayType,
        variant = when {
            m < 8 -> "Negativ-Klimmzüge (5 s ablassen)"
            m < 15 -> "Klimmzüge mit 2 s Pause oben"
            else -> "Klimmzüge mit Zusatzgewicht"
        },
        sets = List(4) { PlannedSet(if (m < 8) 5 else 6) },
        restSeconds = 150,
        note = "Schwer, aber sauber. 6–8 Wiederholungen; schaffst du sie locker, mach die Variante schwerer.",
    )
    DayType.GTG -> Prescription(
        Exercise.PULLUPS, dayType, "Klimmzüge",
        sets = listOf(PlannedSet(share(m, 0.5))),
        restSeconds = 0,
        note = "Locker, nie bis zur Erschöpfung. Über den Tag verteilt.",
    )
}

/** Fewer than three clean pull-ups: the movement is built with negatives first. */
private fun pullupsBeginner(dayType: DayType, m: Int): Prescription = when (dayType) {
    DayType.VOLUME -> Prescription(
        Exercise.PULLUPS, dayType, "Negativ-Klimmzüge (3–5 s ablassen)",
        sets = List(5) { PlannedSet(3) },
        restSeconds = 120,
        note = "Hochspringen oder -steigen, oben halten, langsam ablassen.",
    )
    DayType.MAX -> Prescription(
        Exercise.PULLUPS, dayType, "Klimmzüge, dann Negative",
        sets = listOf(PlannedSet(max(1, m), nearFailure = true)) + List(3) { PlannedSet(2) },
        restSeconds = 90,
        note = "Erst so viele saubere Klimmzüge wie möglich, dann drei Sätze Negative.",
    )
    DayType.STRENGTH -> Prescription(
        Exercise.PULLUPS, dayType, "Negativ-Klimmzüge (5–8 s ablassen)",
        sets = List(4) { PlannedSet(4) },
        restSeconds = 150,
        note = "So langsam ablassen, wie du kannst.",
    )
    DayType.GTG -> Prescription(
        Exercise.PULLUPS, dayType, "Negativ-Klimmzüge",
        sets = listOf(PlannedSet(2)),
        restSeconds = 0,
        note = "Zwei langsame Negative, wann immer du an der Stange vorbeikommst.",
    )
}

private fun plank(dayType: DayType, m: Int): Prescription = when (dayType) {
    DayType.VOLUME -> Prescription(
        Exercise.PLANK, dayType, "Plank",
        sets = List(5) { PlannedSet(share(m, 0.65)) },
        restSeconds = 60,
        note = "Körper gerade, Bauch und Po fest. Sekunden gehalten.",
    )
    DayType.MAX -> Prescription(
        Exercise.PLANK, dayType, "Plank",
        sets = listOf(PlannedSet(max(1, m), nearFailure = true)) + List(2) { PlannedSet(share(m, 0.5)) },
        restSeconds = 45,
        note = "Erste Runde halten, bis die Form gerade noch hält, dann zwei kürzere.",
    )
    DayType.STRENGTH -> Prescription(
        Exercise.PLANK, dayType,
        variant = when {
            m < 60 -> "RKC-Plank (maximale Spannung)"
            m < 120 -> "Plank mit angehobenem Bein (abwechselnd)"
            else -> "Long-Lever-Plank (Ellbogen weit vorn)"
        },
        sets = List(4) { PlannedSet((m * 0.4).roundToInt().coerceIn(10, 30)) },
        restSeconds = 60,
        note = "Kurz, aber mit voller Spannung.",
    )
    DayType.GTG -> Prescription(
        Exercise.PLANK, dayType, "Plank",
        sets = listOf(PlannedSet(share(m, 0.5))),
        restSeconds = 0,
        note = "Locker halten, nie bis zum Zittern.",
    )
}

/** The kind of training day after [last]; a Volumentag to begin with. */
fun nextDayType(last: DayType?): DayType {
    val rotation = DayType.ROTATION
    val index = rotation.indexOf(last)
    return if (index < 0) rotation.first() else rotation[(index + 1) % rotation.size]
}

/**
 * Today's training day kind: whatever was trained today already, or the one
 * after the last trained day. Following what was done rather than the calendar
 * means a skipped day moves the rotation along instead of jumping a step.
 */
fun dayTypeFor(trainedToday: DayType?, lastBeforeToday: DayType?): DayType =
    trainedToday?.takeIf { it != DayType.GTG } ?: nextDayType(lastBeforeToday)

/** Days until [exercise]'s next test is due: zero or less means it is due now. */
fun daysUntilTest(lastTestDay: Long?, today: Long, interval: Int = TEST_INTERVAL_DAYS): Long =
    if (lastTestDay == null) 0 else lastTestDay + interval - today

/**
 * How many pairs of the chosen training days follow one another without a rest
 * day between. Sunday and Monday count as neighbours.
 *
 * [isoDays] are ISO day numbers, Monday 1 to Sunday 7.
 */
fun adjacentPairs(isoDays: Set<Int>): Int = isoDays.count { day -> (day % 7) + 1 in isoDays }

/**
 * Whether the training days leave the rest the plan asks for: a rest day
 * between any two. Four days in a seven-day week cannot all be apart, so with
 * four one pair may touch.
 */
fun hasRestBetween(isoDays: Set<Int>): Boolean =
    adjacentPairs(isoDays) <= (isoDays.size - 3).coerceAtLeast(0)
