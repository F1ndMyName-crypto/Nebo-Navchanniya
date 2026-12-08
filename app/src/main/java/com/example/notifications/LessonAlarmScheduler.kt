package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.local.WidgetScheduleCache
import com.example.data.model.Lesson
import com.example.data.model.UserPreferences
import java.util.Calendar

object LessonAlarmScheduler {
    private const val TAG = "LessonAlarmScheduler"
    const val ACTION_LESSON_REMINDER = "com.aistudio.skyschedule.ACTION_LESSON_REMINDER"
    const val EXTRA_LESSON_ID = "extra_lesson_id"
    const val EXTRA_MINUTES_BEFORE = "extra_minutes_before"
    const val EXTRA_REMINDER_KIND = "extra_reminder_kind"
    private const val PREFS_ALARM_IDS = "nebo_scheduled_alarm_ids"
    private const val KEY_CODES = "codes"

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun rescheduleAll(context: Context) {
        val appContext = context.applicationContext
        val lessons = WidgetScheduleCache.loadLessons(appContext)
        val prefs = WidgetScheduleCache.loadPreferences(appContext)
        rescheduleAll(appContext, lessons, prefs)
    }

    fun rescheduleAll(
        context: Context,
        lessons: List<Lesson>,
        prefs: UserPreferences
    ) {
        val appContext = context.applicationContext
        cancelAllAlarms(appContext)

        if (!prefs.notificationsEnabled && !prefs.endNotificationsEnabled) return
        NotificationHelper.ensureChannel(appContext)

        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nowMillis = System.currentTimeMillis()
        val scheduledCodes = mutableSetOf<String>()
        val canExact = canScheduleExactAlarms(appContext)

        lessons.forEach { lesson ->
            if (!prefs.weekendNotifications && (lesson.dayOfWeek == 6 || lesson.dayOfWeek == 7)) {
                return@forEach
            }

            // 1. Start alarm
            if (prefs.notificationsEnabled && lesson.notifyEnabled) {
                val leadStart = (lesson.notifyMinutesBefore ?: prefs.defaultMinutesBefore).coerceIn(0, 120)
                val triggerAtMillis = computeNextTriggerMillis(
                    isoDayOfWeek = lesson.dayOfWeek,
                    targetMinutes = lesson.startMinutes,
                    leadMinutes = leadStart,
                    nowMillis = nowMillis
                )
                if (triggerAtMillis != null) {
                    val code = requestCodeFor(lesson.id, ReminderKind.START)
                    scheduleSingleAlarm(
                        appContext = appContext,
                        alarmManager = alarmManager,
                        canExact = canExact,
                        requestCode = code,
                        lessonId = lesson.id,
                        kind = ReminderKind.START,
                        leadMinutes = leadStart,
                        triggerAtMillis = triggerAtMillis
                    )
                    scheduledCodes.add(code.toString())
                }
            }

            // 2. End / Finish alarm
            if (prefs.endNotificationsEnabled && lesson.notifyEndEnabled) {
                val leadEnd = (lesson.notifyMinutesBeforeEnd ?: prefs.defaultMinutesBeforeEnd).coerceIn(0, 120)
                val triggerAtMillis = computeNextTriggerMillis(
                    isoDayOfWeek = lesson.dayOfWeek,
                    targetMinutes = lesson.endMinutes,
                    leadMinutes = leadEnd,
                    nowMillis = nowMillis
                )
                if (triggerAtMillis != null) {
                    val code = requestCodeFor(lesson.id, ReminderKind.END)
                    scheduleSingleAlarm(
                        appContext = appContext,
                        alarmManager = alarmManager,
                        canExact = canExact,
                        requestCode = code,
                        lessonId = lesson.id,
                        kind = ReminderKind.END,
                        leadMinutes = leadEnd,
                        triggerAtMillis = triggerAtMillis
                    )
                    scheduledCodes.add(code.toString())
                }
            }
        }

        appContext.getSharedPreferences(PREFS_ALARM_IDS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_CODES, scheduledCodes)
            .apply()
    }

    private fun scheduleSingleAlarm(
        appContext: Context,
        alarmManager: AlarmManager,
        canExact: Boolean,
        requestCode: Int,
        lessonId: String,
        kind: ReminderKind,
        leadMinutes: Int,
        triggerAtMillis: Long
    ) {
        val intent = Intent(appContext, LessonAlarmReceiver::class.java).apply {
            action = ACTION_LESSON_REMINDER
            putExtra(EXTRA_LESSON_ID, lessonId)
            putExtra(EXTRA_MINUTES_BEFORE, leadMinutes)
            putExtra(EXTRA_REMINDER_KIND, kind.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm permission missing, falling back: ${e.message}")
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelAllAlarms(context: Context) {
        val appContext = context.applicationContext
        val sp = appContext.getSharedPreferences(PREFS_ALARM_IDS, Context.MODE_PRIVATE)
        val existingCodes = sp.getStringSet(KEY_CODES, emptySet()) ?: emptySet()
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        existingCodes.forEach { codeStr ->
            val code = codeStr.toIntOrNull() ?: return@forEach
            val intent = Intent(appContext, LessonAlarmReceiver::class.java).apply {
                action = ACTION_LESSON_REMINDER
            }
            val pending = PendingIntent.getBroadcast(
                appContext,
                code,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
        sp.edit().remove(KEY_CODES).apply()
    }

    fun computeNextTriggerMillis(
        isoDayOfWeek: Int,
        targetMinutes: Int,
        leadMinutes: Int,
        nowMillis: Long
    ): Long? {
        if (isoDayOfWeek !in 1..7) return null

        val targetCalendarDay = when (isoDayOfWeek) {
            1 -> Calendar.MONDAY
            2 -> Calendar.TUESDAY
            3 -> Calendar.WEDNESDAY
            4 -> Calendar.THURSDAY
            5 -> Calendar.FRIDAY
            6 -> Calendar.SATURDAY
            7 -> Calendar.SUNDAY
            else -> Calendar.MONDAY
        }

        val targetHour = targetMinutes / 60
        val targetMin = targetMinutes % 60

        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, targetHour)
            set(Calendar.MINUTE, targetMin)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            val currentDay = get(Calendar.DAY_OF_WEEK)
            val diffDays = (targetCalendarDay - currentDay + 7) % 7
            add(Calendar.DAY_OF_YEAR, diffDays)
            add(Calendar.MINUTE, -leadMinutes)

            if (timeInMillis <= nowMillis + 2_000L) {
                add(Calendar.DAY_OF_YEAR, 7)
            }
        }
        return candidate.timeInMillis
    }

    fun requestCodeFor(lessonId: String, kind: ReminderKind): Int =
        (lessonId.hashCode() and 0x07FFFFFF) * 2 + 1000 + if (kind == ReminderKind.END) 1 else 0
}
