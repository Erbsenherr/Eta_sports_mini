package com.example.etasports.domain.plan

import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.Measure
import com.example.etasports.domain.model.Side
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * One set of a prescription: how many, whether it goes to just short of
 * failure, and a word on it where one is needed ("nur links").
 */
data class PlannedSet(val target: Int, val nearFailure: Boolean = false, val label: String? = null)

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
    /** What the sets count in: an Ergänzung may count seconds where the exercise counts reps. */
    val measure: Measure = exercise.measure,
    /** The muscles this variant adds, for an Ergänzung or a grip; null for the plain movement. */
    val focus: String? = null,
    /** The band to train on — [BandSetup.NONE] for none. */
    val band: BandSetup = BandSetup.NONE,
    /** The targets are per leg or per side: each set is done on both. */
    val perSide: Boolean = false,
)

/**
 * Everything beyond the max a prescription depends on — the user's choices and
 * where the rotation stands. Defaults are a user with no bands and nothing changed.
 */
data class PlanContext(
    /** Training days done before today: the step the Ergänzungen and grips rotate by. */
    val trainingDaysBefore: Int = 0,
    /** Variation ids the user switched off. */
    val disabled: Set<String> = Variations.offByDefault,
    val bands: List<Band> = emptyList(),
    val bodyWeightKg: Int = 75,
    /** The help the pull-up max was tested with, in kg; 0 for a test without band. */
    val pullupAssistKg: Int = 0,
    /** The stage of the squat ladder trained on (see `squatStanding`). */
    val squatLevel: Int = 0,
    /** The knee-to-wall test's weaker side in cm; -1 while untested. */
    val ankleCm: Int = -1,
    /** The weaker ankle, or null with both alike or untested. */
    val ankleWeaker: Side? = null,
    /** Exercises whose goal is reached and whose level is only kept. */
    val maintain: Set<Exercise> = emptySet(),
    /** The dumbbells there are, in kg; empty for none. */
    val dumbbells: List<Int> = emptyList(),
)

/** How far a test lies apart from the last, as the plan says: every two weeks. */
const val TEST_INTERVAL_DAYS = 14

/** Keeping a level reached needs a test only every four weeks. */
const val MAINTAIN_TEST_INTERVAL_DAYS = 28

/** On a kept level the Volumen- and Krafttag do no more than this many sets. */
const val MAINTAIN_SETS = 3

/** Below this many pull-ups the plan trains the movement with negatives or bands instead. */
const val PULLUP_BEGINNER_MAX = 3

/** Below this many pull-ups the Volumentag goes onto a band, if there is one, to get the volume. */
const val PULLUP_BAND_VOLUME_UNTIL = 5

private fun share(max: Int, fraction: Double): Int = max(1, (max * fraction).roundToInt())

/**
 * The prescription for [exercise] on a day of [dayType], from the current [max].
 *
 * The push-up plan is the one in the brief:
 * - **Volumentag:** 5–6 sets at 60–70 % of the max (here 5 at 65 %, a sixth if
 *   they went easily), 1–2 minutes' pause.
 * - **Maximaltag:** one set to just short of failure, then 2–3 more at about
 *   half, with a shorter pause.
 * - **Krafttag:** a harder variant ([strengthVariation]), 4 sets of 6–10.
 * - **Grease the Groove:** easy sets of about 50 %, never to exhaustion.
 *
 * Pull-ups and the plank follow the same pattern. Pull-ups rest longer, rotate
 * their grip on the Volumentag, and below [PULLUP_BEGINNER_MAX] are trained on
 * a band if the user has one, with negatives if not.
 */
fun prescribe(exercise: Exercise, dayType: DayType, max: Int, ctx: PlanContext = PlanContext()): Prescription {
    val m = max.coerceAtLeast(0)
    val p = when (exercise) {
        Exercise.PUSHUPS -> pushups(dayType, m, ctx)
        Exercise.PULLUPS -> pullups(dayType, m, ctx)
        Exercise.PLANK -> plank(dayType, m, ctx)
        Exercise.SQUATS -> squats(dayType, m, ctx)
        Exercise.ANKLE -> ankle(dayType, m, ctx)
    }
    return if (exercise in ctx.maintain) maintained(p) else p
}

/**
 * A level reached and only kept: fewer sets on the Volumen- and Krafttag. The
 * Maximaltag stays whole — it is what shows the level is still there.
 */
private fun maintained(p: Prescription): Prescription =
    if (p.dayType == DayType.VOLUME || p.dayType == DayType.STRENGTH) {
        p.copy(sets = p.sets.take(MAINTAIN_SETS), note = "Niveau halten: weniger Sätze reichen. " + p.note)
    } else {
        p
    }

private fun pushups(dayType: DayType, m: Int, ctx: PlanContext): Prescription = when (dayType) {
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
    DayType.STRENGTH -> strengthVariation(Exercise.PUSHUPS, m, ctx.disabled).let { v ->
        Prescription(
            Exercise.PUSHUPS, dayType, v.name,
            sets = List(4) { PlannedSet(8) },
            restSeconds = 120,
            note = "6–10 Wiederholungen pro Satz. Schaffst du 10 locker, nimm die Variante schwerer.",
            focus = v.focus,
        )
    }
    else -> Prescription(
        Exercise.PUSHUPS, DayType.GTG, "Liegestütze",
        sets = listOf(PlannedSet(share(m, 0.5))),
        restSeconds = 0,
        note = "Locker, nie bis zur Erschöpfung. Über den Tag verteilt.",
    )
}

/**
 * The pull-ups. The max may have been tested on a band, so it is turned into a
 * strength first ([pullStrength]) and from that into what is possible without
 * band ([m0]) and on each band the user has ([wholeRepsAt]).
 */
private fun pullups(dayType: DayType, max: Int, ctx: PlanContext): Prescription {
    val bw = ctx.bodyWeightKg
    val strength = pullStrength(max, ctx.pullupAssistKg, bw)
    val m0 = unassistedMax(max, ctx)
    val setups = bandSetups(ctx.bands)
    val hasBands = ctx.bands.isNotEmpty()

    /** Training on the least help that still allows [reps]. */
    fun onBand(reps: Int): Pair<BandSetup, Int> {
        val setup = lightestSetupFor(reps, strength, setups, bw)
        return setup to wholeRepsAt(strength, setup.assistKg, bw).coerceAtLeast(1)
    }

    return when (dayType) {
        DayType.VOLUME -> {
            val grip = rotate(enabledVariations(Exercise.PULLUPS, VariationKind.GRIP, ctx.disabled), ctx.trainingDaysBefore)
            val gripName = grip?.name ?: "Klimmzüge"
            when {
                hasBands && m0 < PULLUP_BAND_VOLUME_UNTIL -> {
                    val (setup, reps) = onBand(6)
                    Prescription(
                        Exercise.PULLUPS, dayType, bandVariant(gripName, setup),
                        sets = List(5) { PlannedSet(share((reps * (grip?.gripFactor ?: 1.0)).roundToInt(), 0.65)) },
                        restSeconds = 120,
                        note = "Mit dem Band kommt das Volumen zusammen, das ohne noch fehlt. Wird es leicht, schlägt die App das nächstleichtere Band vor.",
                        focus = grip?.focus,
                        band = setup,
                    )
                }
                m0 < PULLUP_BEGINNER_MAX -> negatives(dayType, m0)
                else -> Prescription(
                    Exercise.PULLUPS, dayType, gripName,
                    sets = List(5) { PlannedSet(share((m0 * (grip?.gripFactor ?: 1.0)).roundToInt(), 0.65)) },
                    restSeconds = 120,
                    note = "Volle Streckung unten, Kinn über die Stange. Der Griff wechselt von Volumentag zu Volumentag.",
                    focus = grip?.focus,
                )
            }
        }
        DayType.MAX -> when {
            m0 >= PULLUP_BEGINNER_MAX -> Prescription(
                Exercise.PULLUPS, dayType, "Klimmzüge (Obergriff)",
                sets = listOf(PlannedSet(m0, nearFailure = true)) + List(3) { PlannedSet(share(m0, 0.5)) },
                restSeconds = 90,
                note = "Erster Satz bis kurz vor dem Versagen, dann drei kürzere Sätze. Immer im Obergriff, damit die Werte vergleichbar bleiben.",
            )
            hasBands -> {
                // The band of the last test if it is still there, so the values compare.
                val setup = setups.firstOrNull { it.assistKg == ctx.pullupAssistKg && !it.isNone }
                    ?: onBand(3).first
                val reps = wholeRepsAt(strength, setup.assistKg, bw).coerceAtLeast(1)
                Prescription(
                    Exercise.PULLUPS, dayType, bandVariant("Klimmzüge (Obergriff)", setup),
                    sets = listOf(PlannedSet(reps, nearFailure = true)) + List(3) { PlannedSet(share(reps, 0.5)) },
                    restSeconds = 90,
                    note = "Erster Satz bis kurz vor dem Versagen. Mehr als das Ziel zählt als neuer Höchstwert mit diesem Band.",
                    band = setup,
                )
            }
            else -> negatives(dayType, m0)
        }
        DayType.STRENGTH -> when {
            m0 >= PULLUP_BEGINNER_MAX -> strengthVariation(Exercise.PULLUPS, m0, ctx.disabled).let { v ->
                Prescription(
                    Exercise.PULLUPS, dayType, v.name,
                    sets = List(4) { PlannedSet(if (v.id == "pl_negative") 5 else 6) },
                    restSeconds = 150,
                    note = "Schwer, aber sauber. 6–8 Wiederholungen; schaffst du sie locker, mach die Variante schwerer.",
                    focus = v.focus,
                )
            }
            hasBands -> {
                val (setup, reps) = onBand(5)
                Prescription(
                    Exercise.PULLUPS, dayType, bandVariant("Klimmzüge, 3 s ablassen", setup),
                    sets = List(4) { PlannedSet(reps.coerceAtMost(6)) },
                    restSeconds = 150,
                    note = "So wenig Hilfe wie möglich, langsam nach unten.",
                    band = setup,
                )
            }
            else -> negatives(dayType, m0)
        }
        else -> when {
            m0 >= PULLUP_BEGINNER_MAX -> Prescription(
                Exercise.PULLUPS, DayType.GTG, "Klimmzüge",
                sets = listOf(PlannedSet(share(m0, 0.5))),
                restSeconds = 0,
                note = "Locker, nie bis zur Erschöpfung. Über den Tag verteilt.",
            )
            hasBands -> {
                val (setup, reps) = onBand(4)
                Prescription(
                    Exercise.PULLUPS, DayType.GTG, bandVariant("Klimmzüge", setup),
                    sets = listOf(PlannedSet(share(reps, 0.5))),
                    restSeconds = 0,
                    note = "Locker, nie bis zur Erschöpfung. Über den Tag verteilt.",
                    band = setup,
                )
            }
            else -> negatives(DayType.GTG, m0)
        }
    }
}

/** "Untergriff (Chin-ups) mit Band Rot" */
private fun bandVariant(name: String, setup: BandSetup): String =
    if (setup.isNone) name else "$name mit Band ${setup.label}"

/** Fewer than three clean pull-ups and no band: the movement is built with negatives. */
private fun negatives(dayType: DayType, m: Int): Prescription = when (dayType) {
    DayType.VOLUME -> Prescription(
        Exercise.PULLUPS, dayType, "Negativ-Klimmzüge (3–5 s ablassen)",
        sets = List(5) { PlannedSet(3) },
        restSeconds = 120,
        note = "Hochspringen oder -steigen, oben halten, langsam ablassen. Mit einem Band in den Einstellungen geht es auch anders.",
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
    else -> Prescription(
        Exercise.PULLUPS, DayType.GTG, "Negativ-Klimmzüge",
        sets = listOf(PlannedSet(2)),
        restSeconds = 0,
        note = "Zwei langsame Negative, wann immer du an der Stange vorbeikommst.",
    )
}

private fun plank(dayType: DayType, m: Int, ctx: PlanContext): Prescription = when (dayType) {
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
    DayType.STRENGTH -> strengthVariation(Exercise.PLANK, m, ctx.disabled).let { v ->
        Prescription(
            Exercise.PLANK, dayType, v.name,
            sets = List(4) { PlannedSet((m * 0.4).roundToInt().coerceIn(10, 30)) },
            restSeconds = 60,
            note = "Kurz, aber mit voller Spannung.",
            focus = v.focus,
        )
    }
    else -> Prescription(
        Exercise.PLANK, DayType.GTG, "Plank",
        sets = listOf(PlannedSet(share(m, 0.5))),
        restSeconds = 0,
        note = "Locker halten, nie bis zum Zittern.",
    )
}

/** The pull-ups possible without band, from a max that may have been tested on one. */
fun unassistedMax(max: Int, ctx: PlanContext): Int =
    if (ctx.pullupAssistKg <= 0) {
        max.coerceAtLeast(0)
    } else {
        wholeRepsAt(pullStrength(max, ctx.pullupAssistKg, ctx.bodyWeightKg), 0, ctx.bodyWeightKg)
    }

/**
 * The Ergänzung of a training day: on Volumen- and Krafttag, one variation for
 * other muscles, 2 sets after the main ones. It rotates one step per training
 * day, each exercise offset so the three do not move in step. Null on other
 * days, or with every Ergänzung of the exercise switched off.
 */
fun accessoryFor(exercise: Exercise, dayType: DayType, max: Int, ctx: PlanContext = PlanContext()): Prescription? {
    if (dayType != DayType.VOLUME && dayType != DayType.STRENGTH) return null
    val options = enabledVariations(exercise, VariationKind.ACCESSORY, ctx.disabled)
    val v = rotate(options, ctx.trainingDaysBefore + exercise.ordinal) ?: return null
    val base = if (exercise == Exercise.PULLUPS) unassistedMax(max, ctx) else max.coerceAtLeast(0)
    return Prescription(
        exercise = exercise,
        dayType = DayType.ACCESSORY,
        variant = v.name,
        sets = List(2) { PlannedSet(v.target(base).coerceAtLeast(1)) },
        restSeconds = 60,
        note = "Ergänzung für ${v.focus}. Locker bis mittelschwer, die Hauptsätze gehen vor.",
        measure = v.measure,
        focus = v.focus,
        perSide = v.perSide,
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
    trainedToday?.takeIf { it in DayType.ROTATION } ?: nextDayType(lastBeforeToday)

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
