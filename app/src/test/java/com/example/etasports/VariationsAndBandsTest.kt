package com.example.etasports

import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.Measure
import com.example.etasports.domain.plan.Band
import com.example.etasports.domain.plan.PlanContext
import com.example.etasports.domain.plan.VariationKind
import com.example.etasports.domain.plan.Variations
import com.example.etasports.domain.plan.accessoryFor
import com.example.etasports.domain.plan.bandSetups
import com.example.etasports.domain.plan.prescribe
import com.example.etasports.domain.plan.pullStrength
import com.example.etasports.domain.plan.strengthVariation
import com.example.etasports.domain.plan.unassistedEquivalent
import com.example.etasports.domain.plan.unassistedMax
import com.example.etasports.domain.plan.wholeRepsAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VariationsAndBandsTest {

    private val bands = listOf(Band("Gelb", 7), Band("Rot", 12), Band("Schwarz", 18))

    @Test
    fun `setups are none, singles and pairs, lightest help first`() {
        val setups = bandSetups(bands)
        assertEquals(1 + 3 + 3, setups.size)
        assertTrue(setups.first().isNone)
        assertEquals(30, setups.last().assistKg)
        assertEquals(setups.map { it.assistKg }.sorted(), setups.map { it.assistKg })
    }

    @Test
    fun `without band the strength gives back the tested reps`() {
        val s = pullStrength(8, 0, 80)
        assertEquals(8, wholeRepsAt(s, 0, 80))
        assertEquals(8.0, unassistedEquivalent(8, 0, 80), 1e-9)
    }

    @Test
    fun `a band adds reps, and a test on a band is fewer without`() {
        val s = pullStrength(2, 0, 80)
        assertTrue(wholeRepsAt(s, 18, 80) > 2)
        assertTrue(unassistedEquivalent(6, 18, 80) < 6)
        // Six on a strong band are not yet one without.
        assertTrue(unassistedEquivalent(6, 30, 80) < 1)
    }

    @Test
    fun `a beginner with bands trains volume on the lightest band that gives six`() {
        val ctx = PlanContext(bands = bands, bodyWeightKg = 80, pullupAssistKg = 18)
        val p = prescribe(Exercise.PULLUPS, DayType.VOLUME, 6, ctx)
        val strength = pullStrength(6, 18, 80)
        assertTrue(p.variant.contains("mit Band"))
        assertTrue(wholeRepsAt(strength, p.band.assistKg, 80) >= 6)
        // No lighter setup would have given six.
        bandSetups(bands).filter { it.assistKg < p.band.assistKg }.forEach {
            assertTrue(wholeRepsAt(strength, it.assistKg, 80) < 6)
        }
    }

    @Test
    fun `getting stronger moves to a lighter band`() {
        val weak = prescribe(Exercise.PULLUPS, DayType.VOLUME, 4, PlanContext(bands = bands, bodyWeightKg = 80, pullupAssistKg = 25))
        val strong = prescribe(Exercise.PULLUPS, DayType.VOLUME, 10, PlanContext(bands = bands, bodyWeightKg = 80, pullupAssistKg = 25))
        assertTrue(strong.band.assistKg < weak.band.assistKg)
    }

    @Test
    fun `without bands a beginner does negatives`() {
        val p = prescribe(Exercise.PULLUPS, DayType.VOLUME, 1, PlanContext())
        assertTrue(p.variant.startsWith("Negativ"))
        assertTrue(p.band.isNone)
    }

    @Test
    fun `the max day stays on the band of the last test`() {
        val ctx = PlanContext(bands = bands, bodyWeightKg = 80, pullupAssistKg = 12)
        val p = prescribe(Exercise.PULLUPS, DayType.MAX, 5, ctx)
        assertEquals(12, p.band.assistKg)
        assertEquals(5, p.sets.first().target)
    }

    @Test
    fun `a band test turns into the unassisted max`() {
        assertEquals(0, unassistedMax(5, PlanContext(bodyWeightKg = 80, pullupAssistKg = 25)))
        assertEquals(7, unassistedMax(7, PlanContext(bodyWeightKg = 80)))
    }

    @Test
    fun `the grip rotates through the volume days, skipping those switched off`() {
        val grips = (0 until 4).map { step ->
            prescribe(Exercise.PULLUPS, DayType.VOLUME, 10, PlanContext(trainingDaysBefore = step)).variant
        }
        assertEquals(grips.size, grips.distinct().size)
        assertTrue(grips.none { it.startsWith("Neutralgriff") })
        val withNeutral = (0 until 5).map { step ->
            prescribe(Exercise.PULLUPS, DayType.VOLUME, 10, PlanContext(trainingDaysBefore = step, disabled = emptySet())).variant
        }
        assertTrue(withNeutral.any { it.startsWith("Neutralgriff") })
    }

    @Test
    fun `a wide grip asks for fewer reps`() {
        val wideStep = Variations.of(Exercise.PULLUPS, VariationKind.GRIP).indexOfFirst { it.id == "grip_wide" }
        val over = prescribe(Exercise.PULLUPS, DayType.VOLUME, 10, PlanContext(trainingDaysBefore = 0))
        val wide = prescribe(Exercise.PULLUPS, DayType.VOLUME, 10, PlanContext(trainingDaysBefore = wideStep))
        assertTrue(wide.sets.first().target < over.sets.first().target)
    }

    @Test
    fun `the strength ladder climbs with the max and skips what is off`() {
        assertEquals("pu_tempo", strengthVariation(Exercise.PUSHUPS, 5, emptySet()).id)
        assertEquals("pu_diamond", strengthVariation(Exercise.PUSHUPS, 30, emptySet()).id)
        assertEquals("pu_feet", strengthVariation(Exercise.PUSHUPS, 30, setOf("pu_diamond")).id)
        // All off: the easiest all the same.
        val all = Variations.of(Exercise.PUSHUPS, VariationKind.HARDER).map { it.id }.toSet()
        assertEquals("pu_tempo", strengthVariation(Exercise.PUSHUPS, 30, all).id)
    }

    @Test
    fun `an accessory comes on volume and strength days and changes each training day`() {
        assertNull(accessoryFor(Exercise.PUSHUPS, DayType.MAX, 20))
        val a = accessoryFor(Exercise.PUSHUPS, DayType.VOLUME, 20, PlanContext(trainingDaysBefore = 0))!!
        val b = accessoryFor(Exercise.PUSHUPS, DayType.STRENGTH, 20, PlanContext(trainingDaysBefore = 1))!!
        assertEquals(DayType.ACCESSORY, a.dayType)
        assertNotEquals(a.variant, b.variant)
        assertEquals(2, a.sets.size)
    }

    @Test
    fun `an accessory may count in its own unit`() {
        val hang = Variations.byId.getValue("pl_hang")
        val step = Variations.of(Exercise.PULLUPS, VariationKind.ACCESSORY).indexOf(hang) - Exercise.PULLUPS.ordinal
        val p = accessoryFor(Exercise.PULLUPS, DayType.VOLUME, 5, PlanContext(trainingDaysBefore = step))!!
        assertEquals(hang.name, p.variant)
        assertEquals(Measure.SECONDS, p.measure)
    }

    @Test
    fun `no accessory when all are off`() {
        val off = Variations.of(Exercise.PLANK, VariationKind.ACCESSORY).map { it.id }.toSet()
        assertNull(accessoryFor(Exercise.PLANK, DayType.VOLUME, 60, PlanContext(disabled = off)))
    }

    @Test
    fun `every set of every prescription asks for at least one`() {
        val ctxs = listOf(PlanContext(), PlanContext(bands = bands, bodyWeightKg = 80, pullupAssistKg = 30))
        ctxs.forEach { ctx ->
            Exercise.entries.forEach { e ->
                DayType.ROTATION.plus(DayType.GTG).forEach { t ->
                    listOf(0, 1, 5, 20, 60).forEach { m ->
                        assertTrue(prescribe(e, t, m, ctx).sets.all { it.target >= 1 })
                        accessoryFor(e, t, m, ctx)?.let { p -> assertTrue(p.sets.all { it.target >= 1 }) }
                    }
                }
            }
        }
    }
}
