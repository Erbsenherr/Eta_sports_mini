package com.example.etasports.domain.model

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import java.util.UUID

/** What a number of an exercise counts: repetitions, or seconds held. */
enum class Measure(val short: String, val long: String) {
    REPS("Wdh.", "Wiederholungen"),
    SECONDS("s", "Sekunden"),
}

/** The three exercises the app trains, each towards a goal of its own. */
enum class Exercise(
    val label: String,
    val measure: Measure,
    /** The goal a new user starts with; the settings change it. */
    val defaultGoal: Int,
    /** What a newcomer is asked to start from if they skip the first test. */
    val defaultStart: Int,
) {
    PUSHUPS("Liegestütze", Measure.REPS, defaultGoal = 50, defaultStart = 10),
    PULLUPS("Klimmzüge", Measure.REPS, defaultGoal = 15, defaultStart = 3),
    PLANK("Plank", Measure.SECONDS, defaultGoal = 180, defaultStart = 45),
}

/**
 * The kind of a training day — the plan's three, rotating — plus the loose sets
 * of "Grease the Groove" spread over any day.
 */
enum class DayType(val label: String, val hint: String) {
    VOLUME("Volumentag", "Viele Sätze mit 60–70 % deines Maximums."),
    MAX("Maximaltag", "Ein Satz bis kurz vor dem Versagen, dann 2–3 kürzere."),
    STRENGTH("Krafttag", "Schwerere Variante, 4 Sätze mit 6–10 Wiederholungen."),
    GTG("Grease the Groove", "Lockere Sätze mit etwa 50 %, nie bis zur Erschöpfung."),
    /** The Ergänzung of a training day: a variation for other muscles. */
    ACCESSORY("Ergänzung", "Eine Variation für andere Muskeln, nach den Hauptsätzen."),
    ;

    companion object {
        /** The order the training days follow, round and round. */
        val ROTATION = listOf(VOLUME, MAX, STRENGTH)
    }
}

/** Where a benchmark came from. */
enum class BenchmarkSource(val label: String) {
    /** The first value, given when the app was set up. */
    START("Start"),
    /** A test set the app asked for, or the user entered by hand. */
    TEST("Test"),
    /** The first set of a Maximaltag that went past the max on record. */
    MAX_DAY("Maximaltag"),
}

/**
 * One measured maximum: the most repetitions in one set, or the longest hold.
 * The plan reads its set sizes off the newest one; the charts plot all of them.
 *
 * Dates are kept as epoch days and moments as epoch milliseconds, which needs no
 * converters and sorts as it should.
 */
@Entity(tableName = "benchmarks")
data class Benchmark(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val exercise: Exercise,
    val epochDay: Long,
    val value: Int,
    val source: BenchmarkSource,
    val createdAt: Long,
    /** Pull-ups on a band: how much it took off, in kg. 0 for a test without one. */
    @ColumnInfo(defaultValue = "0") val assistKg: Int = 0,
    /** The band's name as the user called it, "Rot" or "Rot + Gelb"; empty without one. */
    @ColumnInfo(defaultValue = "") val assistLabel: String = "",
)

/**
 * One set that was done — a planned one ticked off, or a Grease-the-Groove set
 * logged in passing. There is no session table: a day's training is its sets.
 */
@Entity(tableName = "sets")
data class SetEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val exercise: Exercise,
    val epochDay: Long,
    val dayType: DayType,
    /** The set's place in the day's prescription; -1 for a GtG set. */
    val setIndex: Int,
    val target: Int,
    val actual: Int,
    /** The variant done, e.g. "Füße erhöht" on a Krafttag. */
    val variant: String,
    val createdAt: Long,
)
