package com.example.etasports.domain.plan

import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.Measure
import com.example.etasports.domain.model.Side
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * One stage on the way to the pistol squat.
 *
 * [advanceAt] is the clean reps (per leg, if [perLeg]) on the weaker leg that
 * earn the next stage. [needsDepth] marks the stages that go deep on one leg,
 * which a stiff ankle limits.
 */
data class SquatLevel(
    val index: Int,
    val name: String,
    val howTo: String,
    val advanceAt: Int,
    val perLeg: Boolean = true,
    val needsDepth: Boolean = false,
    /** What the stage is called with a dumbbell, where one fits the movement; null where it does not. */
    val loadedName: String? = null,
)

/**
 * The ladder, from two legs to one. The usual progression of the calisthenics
 * coaches: first strength and depth on two legs, then one leg with the range
 * cut short by a box, then the full range with help — a hold, a counterweight —
 * then the lowering alone, then the pistol. Each stage moves on at a rep count
 * that leaves strength to spare for the next.
 */
val SQUAT_LADDER = listOf(
    SquatLevel(0, "Kniebeugen", "Beidbeinig, Füße schulterbreit, so tief es sauber geht, Fersen am Boden.", advanceAt = 30, perLeg = false, loadedName = "Goblet Squats"),
    SquatLevel(1, "Bulgarian Split Squats", "Hinterer Fuß auf Stuhl oder Bank, vorderes Knie darf über die Zehen.", advanceAt = 12, loadedName = "Bulgarian Split Squats mit Hantel"),
    SquatLevel(2, "Pistol auf hohe Box", "Auf einem Bein auf eine Box in Kniehöhe setzen und wieder aufstehen, anderes Bein vorgestreckt.", advanceAt = 10, loadedName = "Pistol auf hohe Box mit Hantel"),
    SquatLevel(3, "Pistol auf niedrige Box", "Wie zuvor, Box etwa 30 cm hoch.", advanceAt = 8, needsDepth = true, loadedName = "Pistol auf niedrige Box mit Hantel"),
    SquatLevel(4, "Gestützte Pistol", "Volle Tiefe, mit einer Hand an Türrahmen oder Stange — nur so viel ziehen wie nötig.", advanceAt = 8, needsDepth = true),
    SquatLevel(5, "Pistol mit Gegengewicht", "Volle Tiefe ohne Halt, ein Gewicht (2–5 kg) mit gestreckten Armen vor dem Körper.", advanceAt = 5, needsDepth = true),
    SquatLevel(6, "Negative Pistol", "Auf einem Bein langsam (3–5 s) ganz nach unten, mit beiden Beinen wieder hoch.", advanceAt = 5, needsDepth = true),
    SquatLevel(7, "Pistol Squat", "Auf einem Bein ganz nach unten und ohne Hilfe wieder hoch.", advanceAt = Int.MAX_VALUE, needsDepth = true, loadedName = "Pistol Squats mit Hantel"),
)

val PISTOL_LEVEL: Int = SQUAT_LADDER.lastIndex

fun squatLevel(index: Int): SquatLevel = SQUAT_LADDER[index.coerceIn(0, PISTOL_LEVEL)]

/**
 * The squats as one number, in pistols: below the pistol stage each stage
 * counts one, and the reps on it the share of its [SquatLevel.advanceAt]
 * reached. Zero is the first pistol, five is five pistols, −1,4 is "the stage
 * before the negatives, 60 % of the way". Continuous: a stage's threshold
 * scores the same as the next stage with no reps.
 */
fun squatScore(level: Int, reps: Int): Double {
    val l = level.coerceIn(0, PISTOL_LEVEL)
    if (l == PISTOL_LEVEL) return reps.toDouble()
    val share = (reps.toDouble() / SQUAT_LADDER[l].advanceAt).coerceIn(0.0, 1.0)
    return (l - PISTOL_LEVEL) + share
}

/** The stage to train on, and its max, from the last test: a stage passed moves up, starting low. */
data class SquatStanding(val level: Int, val max: Int)

fun squatStanding(testedLevel: Int, reps: Int): SquatStanding {
    val l = testedLevel.coerceIn(0, PISTOL_LEVEL)
    if (l < PISTOL_LEVEL && reps >= SQUAT_LADDER[l].advanceAt) {
        val next = SQUAT_LADDER[l + 1]
        return SquatStanding(l + 1, startRepsOf(next))
    }
    return SquatStanding(l, reps.coerceAtLeast(0))
}

/** The stage held with a counterweight, whose name says which dumbbell. */
const val COUNTERWEIGHT_LEVEL = 5

/** What a stage just reached is begun with, before it is tested: a third of its goal. */
private fun startRepsOf(level: SquatLevel): Int =
    if (level.index == PISTOL_LEVEL) 1 else max(1, level.advanceAt / 3)

/** Below this many cm on the weaker side the knee-to-wall test limits a deep squat on one leg. */
const val ANKLE_DEPTH_CM = 10

private fun share(max: Int, fraction: Double): Int = max(1, (max * fraction).roundToInt())

/**
 * The squats of a day, on the stage [ctx] stands on, with [max] the reps of
 * the weaker leg there.
 *
 * - **Volumentag:** the stage, 4 sets at 65 % (5 on two legs).
 * - **Maximaltag:** the stage to just short of failure, then two at half —
 *   and a try at the next stage.
 * - **Krafttag:** the *next* stage in low reps, with as much help as needed:
 *   strength is built where it is still missing. On the pistol stage, with a weight.
 * - **Grease the Groove:** holding the deep squat — for the ankles and hips as much as the legs.
 *
 * While the ankle limits ([ANKLE_DEPTH_CM]), the deep stages are done with the
 * heel raised, and the note says why.
 */
internal fun squats(dayType: DayType, max: Int, ctx: PlanContext): Prescription {
    val level = squatLevel(ctx.squatLevel)
    val stiff = ctx.ankleCm in 0 until ANKLE_DEPTH_CM
    fun heel(l: SquatLevel) = if (stiff && l.needsDepth) " (Ferse erhöht)" else ""
    val heelNote = if (stiff) {
        " Dein Sprunggelenk (${ctx.ankleCm} cm) limitiert die Tiefe noch: ein Buch oder Keil (2–3 cm) unter der Ferse gleicht das aus, bis die Mobilisation wirkt."
    } else {
        ""
    }
    val sets = if (level.perLeg) 4 else 5
    // The counterweight stage names the dumbbell to hold, wherever it is trained.
    val counter = if (level.index == COUNTERWEIGHT_LEVEL) counterweightOf(ctx.dumbbells) else null
    fun nameOf(l: SquatLevel) =
        (if (l.index == COUNTERWEIGHT_LEVEL && counter != null) "Pistol mit $counter-kg-Hantel als Gegengewicht" else l.name) + heel(l)
    // With dumbbells, the Krafttag loads the current stage, where a dumbbell fits it and one is light enough.
    val loaded = level.loadedName?.let {
        val target = if (level.index == PISTOL_LEVEL) DUMBBELL_PISTOL_REPS else DUMBBELL_TARGET_REPS
        dumbbellFor(max, ctx.dumbbells, ctx.bodyWeightKg, target)
    }
    return when (dayType) {
        DayType.VOLUME -> Prescription(
            Exercise.SQUATS, dayType, nameOf(level),
            sets = List(sets) { PlannedSet(share(max, 0.65)) },
            restSeconds = 90,
            note = level.howTo + heelNote,
            perSide = level.perLeg,
        )
        DayType.MAX -> {
            val next = SQUAT_LADDER.getOrNull(level.index + 1)
            Prescription(
                Exercise.SQUATS, dayType, nameOf(level),
                sets = listOf(PlannedSet(max(1, max), nearFailure = true)) + List(2) { PlannedSet(share(max, 0.5)) },
                restSeconds = 90,
                note = "Erster Satz bis kurz vor dem Versagen, auf dem schwächeren Bein zuerst." +
                    (next?.let { " Danach 1–2 Versuche der nächsten Stufe: ${it.name}." } ?: "") + heelNote,
                perSide = level.perLeg,
            )
        }
        DayType.STRENGTH -> {
            val next = SQUAT_LADDER.getOrNull(level.index + 1)
            if (loaded != null) {
                Prescription(
                    Exercise.SQUATS, dayType, "${level.loadedName} (${loaded.kg} kg)" + heel(level),
                    sets = List(4) { PlannedSet(loaded.reps) },
                    restSeconds = 120,
                    note = when {
                        !level.perLeg -> "Hantel senkrecht vor der Brust (Goblet-Griff), Ellbogen zwischen die Knie. "
                        level.index == PISTOL_LEVEL -> "Hantel mit gestreckten Armen vor dem Körper oder vor der Brust. "
                        else -> "Hantel vor der Brust oder in der Hand auf der Seite des Standbeins. "
                    } + "Schaffst du alle Sätze sauber, kommt mit dem nächsten Test die schwerere Hantel." +
                        (next?.let { " Danach 1–2 Versuche der nächsten Stufe: ${it.name}." } ?: "") + heelNote,
                    focus = "Kraft mit Hantel",
                    perSide = level.perLeg,
                )
            } else if (next != null) {
                Prescription(
                    Exercise.SQUATS, dayType, nameOf(next),
                    sets = List(4) { PlannedSet(3) },
                    restSeconds = 120,
                    note = "Die nächste Stufe in wenigen, sauberen Wiederholungen — mit so viel Hilfe wie nötig " +
                        "(Halt, flachere Tiefe). ${next.howTo}" + heelNote,
                    focus = "die nächste Stufe",
                    perSide = next.perLeg,
                )
            } else {
                Prescription(
                    Exercise.SQUATS, dayType, "Pistol Squats mit Zusatzgewicht",
                    sets = List(4) { PlannedSet(max(1, minOf(5, max))) },
                    restSeconds = 120,
                    note = "Ein Gewicht vor der Brust oder ein Rucksack. Schaffst du 5 sauber, darf es mehr sein.",
                    focus = "Maximalkraft",
                    perSide = true,
                )
            }
        }
        else -> Prescription(
            Exercise.SQUATS, DayType.GTG, "Tiefe Hocke halten",
            sets = listOf(PlannedSet(30)),
            restSeconds = 0,
            note = "Fersen am Boden, Knie nach vorn schieben, locker halten. Gut für Sprunggelenk und Hüfte.",
            measure = Measure.SECONDS,
        )
    }
}

/**
 * Ankle mobility. The test is the knee-to-wall test; the training works the
 * same range, every training day, with one set more for the weaker side.
 *
 * - **Volumentag:** knee-to-wall rocks, many and easy.
 * - **Maximaltag:** holding the end of the range.
 * - **Krafttag:** the range under load — the split squat with the knee far over the toes.
 * - **Grease the Groove:** a few rocks, whenever there is a wall.
 */
internal fun ankle(dayType: DayType, cm: Int, ctx: PlanContext): Prescription {
    val weak = ctx.ankleWeaker
    fun withExtra(base: List<PlannedSet>, extra: Int): List<PlannedSet> =
        if (weak == null) base else base + PlannedSet(extra, label = "nur ${weak.label}")
    val weakNote = weak?.let { " Die ${it.label}e Seite ist schwächer und bekommt einen Satz mehr." } ?: ""
    return when (dayType) {
        DayType.VOLUME -> Prescription(
            Exercise.ANKLE, dayType, "Knie-zur-Wand-Wippen",
            sets = withExtra(List(3) { PlannedSet(15) }, 15),
            restSeconds = 30,
            note = "Fuß vor der Wand, Ferse bleibt unten, Knie rhythmisch Richtung Wand und zurück — gerade über die Zehen, nicht nach innen." + weakNote,
            measure = Measure.REPS,
            perSide = true,
        )
        DayType.MAX -> Prescription(
            Exercise.ANKLE, dayType, "Endposition an der Wand halten",
            sets = withExtra(List(3) { PlannedSet(30) }, 30),
            restSeconds = 30,
            note = "So weit weg von der Wand, wie das Knie gerade noch hinkommt, und dort halten. Mit jeder Runde einen Hauch weiter." + weakNote,
            measure = Measure.SECONDS,
            perSide = true,
        )
        DayType.STRENGTH -> Prescription(
            Exercise.ANKLE, dayType,
            variant = if (cm < ANKLE_DEPTH_CM) "Knie-über-Zehen-Ausfallschritt (Hand an der Wand)" else "ATG Split Squat",
            sets = withExtra(List(3) { PlannedSet(8) }, 8),
            restSeconds = 60,
            note = "Langsam tief, das vordere Knie weit über die Zehen, Ferse am Boden. Kräftigt die neue Beweglichkeit." + weakNote,
            measure = Measure.REPS,
            perSide = true,
        )
        else -> Prescription(
            Exercise.ANKLE, DayType.GTG, "Knie-zur-Wand-Wippen",
            sets = listOf(PlannedSet(10)),
            restSeconds = 0,
            note = "Zehn ruhige Wippen je Seite, wann immer eine Wand da ist.",
            measure = Measure.REPS,
            perSide = true,
        )
    }
}
