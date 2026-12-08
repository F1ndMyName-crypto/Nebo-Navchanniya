package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.WidgetScheduleCache
import com.example.widget.ScheduleWidgetUpdater

class LessonAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            LessonAlarmScheduler.ACTION_LESSON_REMINDER -> {
                val lessonId = intent.getStringExtra(LessonAlarmScheduler.EXTRA_LESSON_ID) ?: return
                val minutesBefore = intent.getIntExtra(LessonAlarmScheduler.EXTRA_MINUTES_BEFORE, 0)
                val kind = ReminderKind.fromRaw(
                    intent.getStringExtra(LessonAlarmScheduler.EXTRA_REMINDER_KIND)
                )
                val prefs = WidgetScheduleCache.loadPreferences(context)

                val lesson = WidgetScheduleCache.loadLessons(context)
                    .firstOrNull { it.id == lessonId } ?: return

                val shouldNotify = when (kind) {
                    ReminderKind.START -> prefs.notificationsEnabled && lesson.notifyEnabled
                    ReminderKind.END -> prefs.endNotificationsEnabled && lesson.notifyEndEnabled
                }

                if (shouldNotify) {
                    NotificationHelper.showLessonReminder(context, lesson, kind, minutesBefore)
                }

                LessonAlarmScheduler.rescheduleAll(context)
                ScheduleWidgetUpdater.updateAllWidgets(context)
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                LessonAlarmScheduler.rescheduleAll(context)
                ScheduleWidgetUpdater.updateAllWidgets(context)
            }
        }
    }
}
