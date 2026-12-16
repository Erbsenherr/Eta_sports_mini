package com.example.etasports

import com.example.etasports.domain.settings.ReminderKind
import com.example.etasports.domain.settings.Settings
import com.example.etasports.domain.settings.gtgMinutes
import com.example.etasports.domain.settings.nextReminder
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemindersTest {

    // 2026-12-14 is a Monday.
    private val mondayMorning = LocalDateTime(2026, 12, 14, 8, 0)

    @Test
    fun `the training reminder rings on a training day at its time`() {
        val next = nextReminder(mondayMorning, Settings(trainingDays = setOf(1, 3, 5), reminderMinute = 18 * 60))
        assertEquals(LocalDateTime(2026, 12, 14, 18, 0), next!!.at)
        assertEquals(ReminderKind.TRAINING, next.kind)
    }

    @Test
    fun `after the reminder it is the next training day`() {
        val evening = LocalDateTime(2026, 12, 14, 18, 0)
        val next = nextReminder(evening, Settings(trainingDays = setOf(1, 3, 5), reminderMinute = 18 * 60))
        assertEquals(LocalDateTime(2026, 12, 16, 18, 0), next!!.at)
    }

    @Test
    fun `grease the groove rings in between`() {
        val settings = Settings(trainingDays = setOf(1), reminderMinute = 18 * 60, gtgOn = true, gtgStartMinute = 9 * 60, gtgEndMinute = 20 * 60, gtgIntervalMinutes = 120)
        val next = nextReminder(mondayMorning, settings)
        assertEquals(LocalDateTime(2026, 12, 14, 9, 0), next!!.at)
        assertEquals(ReminderKind.GTG, next.kind)
        assertEquals(listOf(540, 660, 780, 900, 1020, 1140), gtgMinutes(settings))
    }

    @Test
    fun `grease the groove can keep off training days`() {
        val settings = Settings(trainingDays = setOf(1), remindersOn = false, gtgOn = true, gtgOnTrainingDays = false, gtgStartMinute = 9 * 60)
        assertEquals(LocalDateTime(2026, 12, 15, 9, 0), nextReminder(mondayMorning, settings)!!.at)
    }

    @Test
    fun `nothing switched on rings nothing`() {
        assertNull(nextReminder(mondayMorning, Settings(remindersOn = false, gtgOn = false)))
    }
}
