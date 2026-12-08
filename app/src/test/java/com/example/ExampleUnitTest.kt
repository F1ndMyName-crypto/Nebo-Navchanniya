package com.example

import com.example.notifications.LessonAlarmScheduler
import com.example.notifications.ReminderKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun alarmSchedulerComputesStartAndCustomEndTriggerTimes() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 7, 8, 0, 0) // Monday 08:00
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val startTrigger = LessonAlarmScheduler.computeNextTriggerMillis(
            isoDayOfWeek = 1,
            targetMinutes = 510, // 08:30
            leadMinutes = 0,
            nowMillis = now
        )
        assertNotNull(startTrigger)
        assertTrue(startTrigger!! > now)
        val startCal = Calendar.getInstance().apply { timeInMillis = startTrigger }
        assertEquals(8, startCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, startCal.get(Calendar.MINUTE))

        // 5 minutes before end of 08:30 - 09:15 -> 09:10
        val end5Trigger = LessonAlarmScheduler.computeNextTriggerMillis(
            isoDayOfWeek = 1,
            targetMinutes = 555,
            leadMinutes = 5,
            nowMillis = now
        )
        val end5Cal = Calendar.getInstance().apply { timeInMillis = end5Trigger!! }
        assertEquals(9, end5Cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(10, end5Cal.get(Calendar.MINUTE))

        // 1 minute before end of 08:30 - 09:15 -> 09:14
        val end1Trigger = LessonAlarmScheduler.computeNextTriggerMillis(
            isoDayOfWeek = 1,
            targetMinutes = 555,
            leadMinutes = 1,
            nowMillis = now
        )
        val end1Cal = Calendar.getInstance().apply { timeInMillis = end1Trigger!! }
        assertEquals(9, end1Cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(14, end1Cal.get(Calendar.MINUTE))

        // Distinct request codes for start and end reminders
        assertNotEquals(
            LessonAlarmScheduler.requestCodeFor("lesson_1", ReminderKind.START),
            LessonAlarmScheduler.requestCodeFor("lesson_1", ReminderKind.END)
        )
    }
}
