package com.example.etasports

import com.example.etasports.domain.model.Benchmark
import com.example.etasports.domain.model.BenchmarkSource
import com.example.etasports.domain.model.DayType
import com.example.etasports.domain.model.Exercise
import com.example.etasports.domain.model.Measure
import com.example.etasports.domain.model.Side
import com.example.etasports.domain.model.weaker
import com.example.etasports.domain.model.weakerSide
import com.example.etasports.domain.plan.MAINTAIN_SETS
import com.example.etasports.domain.plan.MAINTAIN_TEST_INTERVAL_DAYS
import com.example.etasports.domain.plan.PISTOL_LEVEL
import com.example.etasports.domain.plan.PlanContext
import com.example.etasports.domain.plan.SQUAT_LADDER
import com.example.etasports.domain.plan.dayOverview
import com.example.etasports.domain.plan.prescribe
import com.example.etasports.domain.plan.squatScore
import com.example.etasports.domain.plan.squatStanding
import com.example.etasports.domain.progress.goalReached
import com.example.etasports.domain.progress.goalsToCelebrate
import com.example.etasports.domain.progress.progressValue
import com.example.etasports.domain.settings.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SquatsTest {

    private fun test(exercise: Exercise, value: Int, right: Int = -1, level: Int = 0, day: Long = 100) =
        Benchmark(
            exercise = exercise,
            epochDay = day,
            value = value,
            source = BenchmarkSource.TEST,
            createdAt = day,
            level = level,
            rightValue = right,
        )

    @Test
    fun `the ladder climbs from two legs to the pistol`() {
        assertEquals("Kniebeugen", SQUAT_LADDER.first().name)
        assertEquals("Pistol Squat", SQUAT_LADDER[PISTOL_LEVEL].name)
        assertFalse(SQUAT_LADDER.first().perLeg)
        assertTrue(SQUAT_LADDER.drop(1).all { it.perLeg })
    }

    @Test
    fun `the score is continuous across stages and counts pistols from zero`() {
        for (l in 0 until PISTOL_LEVEL) {
            assertEquals(squatScore(l + 1, 0), squatScore(l, SQUAT_LADDER[l].advanceAt), 1e-9)
        }
        assertEquals(-PISTOL_LEVEL.toDouble(), squatScore(0, 0), 1e-9)
        assertEquals(3.0, squatScore(PISTOL_LEVEL, 3), 1e-9)
        assertTrue(squatScore(2, 5) < squatScore(3, 1))
    }

    @Test
    fun `passing a stage's threshold moves up, starting low`() {
        assertEquals(1, squatStanding(0, 30).level)
        assertEquals(4, squatStanding(0, 30).max)
        assertEquals(0, squatStanding(0, 29).level)
        assertEquals(PISTOL_LEVEL, squatStanding(PISTOL_LEVEL, 50).level)
    }

    @Test
    fun `the weaker side counts`() {
        val b = test(Exercise.ANKLE, value = 7, right = 11)
        assertEquals(7, b.weaker())
        assertEquals(Side.LEFT, b.weakerSide())
        assertNull(test(Exercise.ANKLE, 9, 9).weakerSide())
        assertNull(test(Exercise.PUSHUPS, 20).weakerSide())
        assertEquals(7.0, progressValue(b, 75), 1e-9)
    }

    @Test
    fun `a stiff ankle raises the heel on the deep stages only`() {
        val stiff = PlanContext(squatLevel = 4, ankleCm = 6)
        assertTrue(prescribe(Exercise.SQUATS, DayType.VOLUME, 5, stiff).variant.contains("Ferse erhöht"))
        val shallow = PlanContext(squatLevel = 1, ankleCm = 6)
        assertFalse(prescribe(Exercise.SQUATS, DayType.VOLUME, 5, shallow).variant.contains("Ferse"))
        val loose = PlanContext(squatLevel = 4, ankleCm = 12)
        assertFalse(prescribe(Exercise.SQUATS, DayType.VOLUME, 5, loose).variant.contains("Ferse"))
    }

    @Test
    fun `the krafttag works on the next stage`() {
        val p = prescribe(Exercise.SQUATS, DayType.STRENGTH, 6, PlanContext(squatLevel = 2, ankleCm = 12))
        assertEquals(SQUAT_LADDER[3].name, p.variant)
        assertTrue(p.perSide)
    }

    @Test
    fun `the weaker ankle gets one set more`() {
        val p = prescribe(Exercise.ANKLE, DayType.VOLUME, 7, PlanContext(ankleCm = 7, ankleWeaker = Side.LEFT))
        assertEquals(4, p.sets.size)
        assertEquals("nur links", p.sets.last().label)
        assertEquals(3, prescribe(Exercise.ANKLE, DayType.VOLUME, 9, PlanContext(ankleCm = 9)).sets.size)
        assertEquals(Measure.SECONDS, prescribe(Exercise.ANKLE, DayType.MAX, 9).measure)
    }

    @Test
    fun `squats and the ankle have Ergänzungen too`() {
        for (exercise in listOf(Exercise.SQUATS, Exercise.ANKLE)) {
            assertTrue(com.example.etasports.domain.plan.accessoryFor(exercise, DayType.VOLUME, 10, PlanContext()) != null)
        }
    }

    @Test
    fun `keeping a level trims the volume, not the max day`() {
        val keep = PlanContext(maintain = setOf(Exercise.PUSHUPS))
        assertEquals(MAINTAIN_SETS, prescribe(Exercise.PUSHUPS, DayType.VOLUME, 30, keep).sets.size)
        assertEquals(prescribe(Exercise.PUSHUPS, DayType.MAX, 30).sets, prescribe(Exercise.PUSHUPS, DayType.MAX, 30, keep).sets)
    }

    @Test
    fun `a goal is congratulated on once`() {
        val latest = mapOf(Exercise.PUSHUPS to test(Exercise.PUSHUPS, 52))
        val goals = { _: Exercise -> 50 }
        assertEquals(listOf(Exercise.PUSHUPS), goalsToCelebrate(latest, goals, emptyMap(), 75))
        assertEquals(emptyList<Exercise>(), goalsToCelebrate(latest, goals, mapOf(Exercise.PUSHUPS to 50), 75))
        // A new goal reached is a new occasion.
        assertEquals(listOf(Exercise.PUSHUPS), goalsToCelebrate(latest, { 52 }, mapOf(Exercise.PUSHUPS to 50), 75))
    }

    @Test
    fun `squat goals count pistols, so a lower stage never reaches them`() {
        assertFalse(goalReached(test(Exercise.SQUATS, 30, level = 6), 1, 75))
        assertTrue(goalReached(test(Exercise.SQUATS, 5, 6, level = PISTOL_LEVEL), 5, 75))
        assertFalse(goalReached(test(Exercise.SQUATS, 5, 4, level = PISTOL_LEVEL), 5, 75))
    }

    @Test
    fun `the overview trains squats on the earned stage and tests a kept level less often`() {
        val settings = Settings(maintain = setOf(Exercise.ANKLE))
        val benchmarks = listOf(
            test(Exercise.SQUATS, 12, 14, level = 1, day = 100),
            test(Exercise.ANKLE, 6, 10, day = 100),
        )
        val o = dayOverview(110, 1, settings, benchmarks, emptyList())
        assertEquals(2, o.context.squatLevel)
        assertEquals(6, o.context.ankleCm)
        assertEquals(Side.LEFT, o.context.ankleWeaker)
        assertEquals(100L + MAINTAIN_TEST_INTERVAL_DAYS - 110, o.daysToTest.getValue(Exercise.ANKLE))
        assertEquals(2, o.testInput(Exercise.SQUATS).level)
    }
}

class DumbbellsTest {

    @Test
    fun `the heaviest dumbbell that still gives the target reps`() {
        val choice = com.example.etasports.domain.plan.dumbbellFor(12, listOf(2, 4, 6, 8, 10), 75, 8)
        assertEquals(6, choice?.kg)
        assertTrue(choice!!.reps >= 8)
        // Stronger, heavier.
        val stronger = com.example.etasports.domain.plan.dumbbellFor(20, listOf(2, 4, 6, 8, 10), 75, 8)!!
        assertTrue(stronger.kg > choice.kg)
        // Too weak for even the lightest: none.
        assertNull(com.example.etasports.domain.plan.dumbbellFor(4, listOf(2, 4), 75, 8))
        assertNull(com.example.etasports.domain.plan.dumbbellFor(30, emptyList(), 75, 8))
    }

    @Test
    fun `with dumbbells the krafttag loads the current stage, without it practises the next`() {
        val ctx = PlanContext(squatLevel = 1, ankleCm = 12, dumbbells = listOf(4, 6, 8))
        val loaded = prescribe(Exercise.SQUATS, DayType.STRENGTH, 12, ctx)
        assertEquals("Bulgarian Split Squats mit Hantel (6 kg)", loaded.variant)
        val bare = prescribe(Exercise.SQUATS, DayType.STRENGTH, 12, ctx.copy(dumbbells = emptyList()))
        assertEquals(SQUAT_LADDER[2].name, bare.variant)
        // The volume stays without.
        assertEquals(SQUAT_LADDER[1].name, prescribe(Exercise.SQUATS, DayType.VOLUME, 12, ctx).variant)
    }

    @Test
    fun `the counterweight stage names the dumbbell`() {
        val ctx = PlanContext(squatLevel = 5, ankleCm = 12, dumbbells = listOf(1, 4, 10))
        assertTrue(prescribe(Exercise.SQUATS, DayType.VOLUME, 3, ctx).variant.contains("4-kg-Hantel"))
    }
}
