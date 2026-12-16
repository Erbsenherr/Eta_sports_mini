package com.example.etasports

import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.plan.daysUntilTest
import com.example.etasports.domain.plan.dayTypeFor
import com.example.etasports.domain.plan.hasRestBetween
import com.example.etasports.domain.plan.nextDayType
import com.example.etasports.domain.plan.prescribe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingPlanTest {

    @Test
    fun `volume day is five sets at about two thirds of the max`() {
        val p = prescribe(Exercise.PUSHUPS, DayType.VOLUME, 30)
        assertEquals(5, p.sets.size)
        assertTrue(p.sets.all { it.target == 20 })
        assertTrue(p.restSeconds in 60..120)
    }

    @Test
    fun `max day opens with one set near failure and follows with shorter ones`() {
        val p = prescribe(Exercise.PUSHUPS, DayType.MAX, 30)
        assertTrue(p.sets.first().nearFailure)
        assertEquals(30, p.sets.first().target)
        assertEquals(3, p.sets.drop(1).size)
        assertTrue(p.sets.drop(1).all { it.target == 15 && !it.nearFailure })
    }

    @Test
    fun `strength day is four sets of six to ten in a harder variant`() {
        val p = prescribe(Exercise.PUSHUPS, DayType.STRENGTH, 30)
        assertEquals(4, p.sets.size)
        assertTrue(p.sets.all { it.target in 6..10 })
        assertEquals("Diamant-Liegestütze", p.variant)
    }

    @Test
    fun `grease the groove is half the max`() {
        assertEquals(15, prescribe(Exercise.PUSHUPS, DayType.GTG, 30).sets.single().target)
        assertEquals(5, prescribe(Exercise.PULLUPS, DayType.GTG, 10).sets.single().target)
    }

    @Test
    fun `no set is ever empty, even from a max of zero`() {
        Exercise.entries.forEach { exercise ->
            DayType.entries.forEach { type ->
                assertTrue(prescribe(exercise, type, 0).sets.all { it.target >= 1 })
            }
        }
    }

    @Test
    fun `few pull-ups are trained with negatives`() {
        assertTrue(prescribe(Exercise.PULLUPS, DayType.VOLUME, 1).variant.startsWith("Negativ"))
        assertEquals("Obergriff, schulterbreit", prescribe(Exercise.PULLUPS, DayType.VOLUME, 5).variant)
    }

    @Test
    fun `the days rotate volume, max, strength`() {
        assertEquals(DayType.VOLUME, nextDayType(null))
        assertEquals(DayType.MAX, nextDayType(DayType.VOLUME))
        assertEquals(DayType.STRENGTH, nextDayType(DayType.MAX))
        assertEquals(DayType.VOLUME, nextDayType(DayType.STRENGTH))
    }

    @Test
    fun `a day already trained keeps its kind`() {
        assertEquals(DayType.STRENGTH, dayTypeFor(DayType.STRENGTH, DayType.VOLUME))
        assertEquals(DayType.MAX, dayTypeFor(null, DayType.VOLUME))
    }

    @Test
    fun `a test is due two weeks after the last`() {
        assertEquals(0, daysUntilTest(null, 100))
        assertEquals(14, daysUntilTest(100, 100))
        assertEquals(0, daysUntilTest(100, 114))
        assertEquals(-2, daysUntilTest(100, 116))
    }

    @Test
    fun `neighbouring training days leave no rest day`() {
        assertTrue(hasRestBetween(setOf(1, 3, 5)))
        assertTrue(hasRestBetween(setOf(1, 3, 6)))
        assertFalse(hasRestBetween(setOf(1, 2, 5)))
        assertFalse(hasRestBetween(setOf(1, 3, 7)))
        // Four days: one pair may touch, two may not.
        assertTrue(hasRestBetween(setOf(1, 3, 5, 6)))
        assertFalse(hasRestBetween(setOf(1, 2, 4, 5)))
    }
}
