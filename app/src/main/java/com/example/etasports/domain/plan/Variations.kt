package com.example.etasports.domain.plan

import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.Measure
import kotlin.math.roundToInt

/** What a variation is for. */
enum class VariationKind(val label: String) {
    /** A rung on the ladder of the Krafttag: the same movement, harder. */
    HARDER("Schwerer"),
    /** Another movement, for other muscles: the Ergänzung of a training day. */
    ACCESSORY("Ergänzung"),
    /** Another way to hold the bar, rotated through the Volumentage of the pull-ups. */
    GRIP("Griff"),
}

/**
 * One variation of an exercise.
 *
 * [id] is what the settings store when a variation is switched off — stable,
 * never shown. [focus] is the muscles it adds, in a few words.
 */
data class Variation(
    val id: String,
    val exercise: Exercise,
    val kind: VariationKind,
    val name: String,
    val focus: String,
    /** HARDER: the max from which this rung is offered. */
    val fromMax: Int = 0,
    /** The unit the sets count in, which for an Ergänzung need not be the exercise's. */
    val measure: Measure = exercise.measure,
    /** ACCESSORY: the target of a set, from the exercise's current max. */
    val target: (max: Int) -> Int = { it },
    /** GRIP: how much of the usual set size this grip allows. */
    val gripFactor: Double = 1.0,
    /** Shown beside it in the settings when it needs something not every bar has. */
    val needs: String? = null,
    /** Off until the user switches it on, because it needs [needs]. */
    val offByDefault: Boolean = false,
    /** Done on each leg or side. */
    val perSide: Boolean = false,
)

private fun part(max: Int, fraction: Double, floor: Int = 1, ceiling: Int = Int.MAX_VALUE): Int =
    (max * fraction).roundToInt().coerceIn(floor, ceiling)

/**
 * Every variation the app knows. The ladders are ordered from easy to hard; the
 * Krafttag takes the hardest rung the max has reached and the user has left on.
 * The Ergänzungen and grips rotate, one step per training day.
 */
object Variations {

    val all: List<Variation> = listOf(
        // Push-ups: the ladder.
        Variation("pu_tempo", Exercise.PUSHUPS, VariationKind.HARDER, "Tempo-Liegestütze (3 s ablassen)", "Brust, Trizeps", fromMax = 0),
        Variation("pu_feet", Exercise.PUSHUPS, VariationKind.HARDER, "Liegestütze mit erhöhten Füßen", "obere Brust, Schultern", fromMax = 12),
        Variation("pu_diamond", Exercise.PUSHUPS, VariationKind.HARDER, "Diamant-Liegestütze", "Trizeps", fromMax = 25),
        Variation("pu_archer", Exercise.PUSHUPS, VariationKind.HARDER, "Archer-Liegestütze", "einseitige Kraft", fromMax = 35),
        Variation("pu_planche", Exercise.PUSHUPS, VariationKind.HARDER, "Pseudo-Planche-Liegestütze", "vordere Schulter", fromMax = 45),
        // Push-ups: other muscles.
        Variation("pu_wide", Exercise.PUSHUPS, VariationKind.ACCESSORY, "Breite Liegestütze", "Brust", target = { part(it, 0.6) }),
        Variation("pu_pike", Exercise.PUSHUPS, VariationKind.ACCESSORY, "Pike-Liegestütze", "Schultern", target = { part(it, 0.4) }),
        Variation("pu_spiderman", Exercise.PUSHUPS, VariationKind.ACCESSORY, "Spiderman-Liegestütze", "Rumpf, Hüfte", target = { part(it, 0.5) }),
        Variation("pu_t", Exercise.PUSHUPS, VariationKind.ACCESSORY, "T-Liegestütze (mit Drehung)", "schräge Bauchmuskeln", target = { part(it, 0.4) }),
        Variation("pu_dips", Exercise.PUSHUPS, VariationKind.ACCESSORY, "Dips an Stuhl oder Bank", "Trizeps", target = { part(it, 0.6, floor = 5) }),

        // Pull-ups: the ladder (from three clean ones; below that the plan uses negatives or bands).
        Variation("pl_negative", Exercise.PULLUPS, VariationKind.HARDER, "Negativ-Klimmzüge (5 s ablassen)", "Latissimus, Bizeps", fromMax = 0),
        Variation("pl_pause", Exercise.PULLUPS, VariationKind.HARDER, "Klimmzüge mit 2 s Pause oben", "Schulterblätter, Bizeps", fromMax = 8),
        Variation("pl_lsit", Exercise.PULLUPS, VariationKind.HARDER, "L-Sit-Klimmzüge", "Rumpf, Hüftbeuger", fromMax = 11),
        Variation("pl_weighted", Exercise.PULLUPS, VariationKind.HARDER, "Klimmzüge mit Zusatzgewicht", "Maximalkraft", fromMax = 15, needs = "Rucksack oder Gewichtsgürtel"),
        Variation("pl_archer", Exercise.PULLUPS, VariationKind.HARDER, "Archer-Klimmzüge", "einseitige Kraft", fromMax = 18),
        // Pull-ups: grips.
        Variation("grip_over", Exercise.PULLUPS, VariationKind.GRIP, "Obergriff, schulterbreit", "Latissimus — der Standard"),
        Variation("grip_chin", Exercise.PULLUPS, VariationKind.GRIP, "Untergriff (Chin-ups)", "mehr Bizeps"),
        Variation("grip_wide", Exercise.PULLUPS, VariationKind.GRIP, "Weiter Obergriff", "breiter Rücken", gripFactor = 0.8),
        Variation(
            "grip_neutral", Exercise.PULLUPS, VariationKind.GRIP, "Neutralgriff (Hammergriff)", "Unterarme, schont die Schultern",
            needs = "parallele Griffe an der Stange", offByDefault = true,
        ),
        Variation("grip_mixed", Exercise.PULLUPS, VariationKind.GRIP, "Kammgriff (eine Hand oben, eine unten)", "Griffkraft, Rumpf", gripFactor = 0.9),
        // Pull-ups: other muscles.
        Variation("pl_australian", Exercise.PULLUPS, VariationKind.ACCESSORY, "Australian Pull-ups (Rudern unter Tisch oder Stange)", "mittlerer Rücken", target = { part(it, 2.0, floor = 8, ceiling = 20) }),
        Variation("pl_scapula", Exercise.PULLUPS, VariationKind.ACCESSORY, "Scapula Pull-ups", "Schulterblätter", target = { 8 }),
        Variation("pl_knees", Exercise.PULLUPS, VariationKind.ACCESSORY, "Hängendes Knieheben", "Bauch", target = { 10 }),
        Variation("pl_hang", Exercise.PULLUPS, VariationKind.ACCESSORY, "Dead Hang", "Griffkraft", measure = Measure.SECONDS, target = { (30 + it * 3).coerceAtMost(90) }),

        // Plank: the ladder.
        Variation("pk_rkc", Exercise.PLANK, VariationKind.HARDER, "RKC-Plank (maximale Spannung)", "ganzer Rumpf", fromMax = 0),
        Variation("pk_leg", Exercise.PLANK, VariationKind.HARDER, "Plank mit angehobenem Bein (abwechselnd)", "Po, Anti-Rotation", fromMax = 60),
        Variation("pk_lever", Exercise.PLANK, VariationKind.HARDER, "Long-Lever-Plank (Ellbogen weit vorn)", "vorderer Rumpf", fromMax = 120),
        Variation("pk_weight", Exercise.PLANK, VariationKind.HARDER, "Plank mit Gewicht auf dem Rücken", "Maximalkraft", fromMax = 150, needs = "Rucksack oder Gewichtsscheibe"),
        // Plank: other muscles.
        Variation("pk_side", Exercise.PLANK, VariationKind.ACCESSORY, "Seitstütz (je Seite)", "schräge Bauchmuskeln", target = { part(it, 0.5, floor = 10) }),
        Variation("pk_reverse", Exercise.PLANK, VariationKind.ACCESSORY, "Reverse Plank", "Po, unterer Rücken", target = { part(it, 0.5, floor = 10) }),
        Variation("pk_hollow", Exercise.PLANK, VariationKind.ACCESSORY, "Hollow Hold", "vorderer Rumpf", target = { part(it, 0.4, floor = 10) }),
        Variation("pk_taps", Exercise.PLANK, VariationKind.ACCESSORY, "Plank mit Schulter-Tippen", "Anti-Rotation", measure = Measure.REPS, target = { 16 }),
        Variation("pk_birddog", Exercise.PLANK, VariationKind.ACCESSORY, "Bird-Dog (je Seite)", "unterer Rücken", measure = Measure.REPS, target = { 10 }),

        // Squats: other muscles on the way to the pistol. Their ladder is `SQUAT_LADDER`, not a HARDER list.
        Variation("sq_calf", Exercise.SQUATS, VariationKind.ACCESSORY, "Einbeiniges Wadenheben", "Waden, Stabilität im Sprunggelenk", target = { 12 }, perSide = true),
        Variation("sq_tibialis", Exercise.SQUATS, VariationKind.ACCESSORY, "Tibialis-Heben an der Wand", "Schienbein — zieht den Fuß hoch", target = { 15 }),
        Variation("sq_bridge", Exercise.SQUATS, VariationKind.ACCESSORY, "Einbeinige Glute Bridge", "Po", target = { 10 }, perSide = true),
        Variation("sq_cossack", Exercise.SQUATS, VariationKind.ACCESSORY, "Cossack Squats", "Adduktoren, Hüftbeweglichkeit", target = { 6 }, perSide = true),
        Variation("sq_stepdown", Exercise.SQUATS, VariationKind.ACCESSORY, "Step-downs von der Stufe", "Kniekontrolle auf einem Bein", target = { 8 }, perSide = true),

        // Ankle: stretches and strength around the joint, rotating beside the daily mobilisation.
        Variation("an_calf", Exercise.ANKLE, VariationKind.ACCESSORY, "Wadendehnung, Knie gestreckt", "Zwillingswadenmuskel", measure = Measure.SECONDS, target = { 40 }, perSide = true),
        Variation("an_soleus", Exercise.ANKLE, VariationKind.ACCESSORY, "Wadendehnung, Knie gebeugt", "Schollenmuskel — der wichtigste für die Knie-zur-Wand-Strecke", measure = Measure.SECONDS, target = { 40 }, perSide = true),
        Variation("an_squathold", Exercise.ANKLE, VariationKind.ACCESSORY, "Tiefe Hocke mit Gewichtsverlagerung", "Sprunggelenk unter Last", measure = Measure.REPS, target = { 10 }, perSide = true),
        Variation("an_eccentric", Exercise.ANKLE, VariationKind.ACCESSORY, "Exzentrisches Wadensenken von der Stufe", "Waden lang und kräftig", measure = Measure.REPS, target = { 10 }, perSide = true),
        Variation(
            "an_band", Exercise.ANKLE, VariationKind.ACCESSORY, "Band-Mobilisation (Band zieht das Sprunggelenk nach hinten)", "Gelenkspiel vorn",
            measure = Measure.REPS, target = { 15 }, needs = "ein Band und ein fester Pfosten", offByDefault = true, perSide = true,
        ),
    )

    val byId: Map<String, Variation> = all.associateBy { it.id }

    fun of(exercise: Exercise, kind: VariationKind): List<Variation> =
        all.filter { it.exercise == exercise && it.kind == kind }

    /** The variations switched off when nothing was chosen: those that need equipment many lack. */
    val offByDefault: Set<String> = all.filter { it.offByDefault }.map { it.id }.toSet()
}

/** The variations of [kind] for [exercise] that are switched on, in catalogue order. */
fun enabledVariations(exercise: Exercise, kind: VariationKind, disabled: Set<String>): List<Variation> =
    Variations.of(exercise, kind).filter { it.id !in disabled }

/**
 * The Krafttag's rung: the hardest one switched on whose [Variation.fromMax] the
 * max has reached. With every rung off, the easiest is used all the same: the
 * day needs some harder variant.
 */
fun strengthVariation(exercise: Exercise, max: Int, disabled: Set<String>): Variation {
    val ladder = Variations.of(exercise, VariationKind.HARDER)
    val on = ladder.filter { it.id !in disabled }
    return on.lastOrNull { max >= it.fromMax } ?: on.firstOrNull() ?: ladder.first()
}

/** The [index]-th of a rotation through [options], round and round; null if there are none. */
fun <T> rotate(options: List<T>, index: Int): T? =
    if (options.isEmpty()) null else options[index.mod(options.size)]
