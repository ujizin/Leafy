package com.ujizin.leafy.alarm

import com.ujizin.leafy.alarm.scheduler.nextTriggerAtMillis
import com.ujizin.leafy.domain.model.WeekDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class NextTriggerTest {

    private val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    private fun at(date: String): Calendar = Calendar.getInstance().apply {
        time = format.parse(date)!!
    }

    private fun List<WeekDay>.nextTrigger(now: String, hours: Int = 8, minutes: Int = 0) =
        nextTriggerAtMillis(hours, minutes, at(now))?.let(format::format)

    @Test
    fun `when daily alarm rings, then next trigger is tomorrow`() {
        // 2026-11-30 is a Monday.
        val actual = WeekDay.entries.nextTrigger(now = "2026-11-30 08:00:00.200")

        assertEquals("2026-12-01 08:00:00.000", actual)
    }

    @Test
    fun `when today's time is still ahead, then next trigger is today`() {
        val actual = WeekDay.entries.nextTrigger(now = "2026-11-30 07:00:15.000")

        assertEquals("2026-11-30 08:00:00.000", actual)
    }

    @Test
    fun `when today's time passed, then next trigger is the next selected day this week`() {
        val weekDays = listOf(WeekDay.Monday, WeekDay.Wednesday, WeekDay.Friday)

        val actual = weekDays.nextTrigger(now = "2026-11-30 09:00:15.000")

        assertEquals("2026-12-02 08:00:00.000", actual)
    }

    @Test
    fun `when selected days are earlier in the week, then next trigger is next week`() {
        val weekDays = listOf(WeekDay.Monday, WeekDay.Tuesday)

        // 2026-12-02 is a Wednesday, before the alarm time.
        val actual = weekDays.nextTrigger(now = "2026-12-02 07:00:15.000")

        assertEquals("2026-12-07 08:00:00.000", actual)
    }

    @Test
    fun `when daily alarm rings on saturday, then next trigger is sunday`() {
        // 2026-12-05 is a Saturday.
        val actual = WeekDay.entries.nextTrigger(now = "2026-12-05 08:00:00.200")

        assertEquals("2026-12-06 08:00:00.000", actual)
    }

    @Test
    fun `when single day alarm rings, then next trigger is the same day next week`() {
        val actual = listOf(WeekDay.Monday).nextTrigger(now = "2026-11-30 08:00:00.200")

        assertEquals("2026-12-07 08:00:00.000", actual)
    }

    @Test
    fun `when week days are empty, then there is no trigger`() {
        assertNull(emptyList<WeekDay>().nextTrigger(now = "2026-11-30 07:00:00.000"))
    }
}
