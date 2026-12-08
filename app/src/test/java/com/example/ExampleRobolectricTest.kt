package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.WidgetScheduleCache
import com.example.data.model.Lesson
import com.example.data.model.LessonColorKey
import com.example.notifications.LessonAlarmScheduler
import com.example.notifications.ReminderKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Небо Уроки", appName)
    }

    @Test
    fun `widget cache persists and loads lessons with start and end alerts`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sample = listOf(
            Lesson(
                id = "l1",
                userId = "u1",
                title = "Математика",
                dayOfWeek = 1,
                startMinutes = 510,
                endMinutes = 555,
                room = "Каб. 204",
                teacher = "Смирнова О.В.",
                colorKey = LessonColorKey.SKY.name,
                notifyEnabled = true,
                notifyMinutesBefore = 0,
                notifyEndEnabled = true,
                notifyMinutesBeforeEnd = 1
            )
        )
        WidgetScheduleCache.saveLessons(context, sample)
        val loaded = WidgetScheduleCache.loadLessons(context)
        assertEquals(1, loaded.size)
        assertEquals("Математика", loaded.first().title)
        assertEquals(0, loaded.first().notifyMinutesBefore)
        assertEquals(true, loaded.first().notifyEndEnabled)
        assertEquals(1, loaded.first().notifyMinutesBeforeEnd)
    }

    @Test
    fun `alarm scheduler computes start and custom end trigger times with distinct codes`() {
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
            targetMinutes = 555, // 09:15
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

        // Request codes for START and END of same lesson must differ
        assertNotEquals(
            LessonAlarmScheduler.requestCodeFor("lesson_1", ReminderKind.START),
            LessonAlarmScheduler.requestCodeFor("lesson_1", ReminderKind.END)
        )
    }
}
