package com.example.etasports

import com.example.etasports.domain.progress.Point
import com.example.etasports.domain.progress.Verdict
import com.example.etasports.domain.progress.assess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressTest {

    @Test
    fun `nothing to assess without a test`() {
        assertNull(assess(emptyList(), 50))
    }

    @Test
    fun `one test is a first value`() {
        assertEquals(Verdict.FIRST, assess(listOf(Point(0, 20)), 50)!!.verdict)
    }

    @Test
    fun `rising tests are progress, with a projected date for the goal`() {
        val a = assess(listOf(Point(0, 20), Point(14, 24), Point(28, 28)), 50)!!
        assertEquals(Verdict.IMPROVING, a.verdict)
        assertEquals(4.0, a.delta!!, 1e-9)
        assertEquals(40, a.sinceStartPercent)
        assertEquals(2.0, a.perWeek!!, 1e-9)
        // 22 more at 2 per week: 11 weeks after the last test.
        assertEquals(28L + 77, a.goalEpochDay)
    }

    @Test
    fun `a change within noise is a plateau`() {
        assertEquals(Verdict.PLATEAU, assess(listOf(Point(0, 40), Point(14, 41)), 60)!!.verdict)
        assertEquals(Verdict.PLATEAU, assess(listOf(Point(0, 40), Point(14, 40)), 60)!!.verdict)
    }

    @Test
    fun `falling tests are a decline, with no goal date`() {
        val a = assess(listOf(Point(0, 30), Point(14, 25)), 50)!!
        assertEquals(Verdict.DECLINING, a.verdict)
        assertNull(a.goalEpochDay)
    }

    @Test
    fun `reaching the goal says so`() {
        val a = assess(listOf(Point(0, 45), Point(14, 51)), 50)
        assertNotNull(a)
        assertEquals(Verdict.GOAL_REACHED, a!!.verdict)
    }
}
