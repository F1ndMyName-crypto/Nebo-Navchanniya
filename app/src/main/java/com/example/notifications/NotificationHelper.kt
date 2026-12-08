package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.WidgetScheduleCache
import com.example.data.model.Lesson
import com.example.data.model.formatMinutes

enum class ReminderKind {
    START,
    END;

    companion object {
        fun fromRaw(raw: String?): ReminderKind =
            entries.firstOrNull { it.name == raw } ?: START
    }
}

object NotificationHelper {
    const val CHANNEL_ID_REMINDERS = "lesson_reminders_v1"
    private const val TEST_START_NOTIFICATION_ID = 90001
    private const val TEST_END_NOTIFICATION_ID = 90002

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val prefs = WidgetScheduleCache.loadPreferences(context)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID_REMINDERS)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID_REMINDERS,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                    enableVibration(prefs.vibrationEnabled)
                    if (!prefs.soundEnabled) {
                        setSound(null, null)
                    }
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showLessonReminder(
        context: Context,
        lesson: Lesson,
        reminderKind: ReminderKind,
        minutesBefore: Int
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val prefs = WidgetScheduleCache.loadPreferences(context)
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val baseId = (lesson.id.hashCode() and 0x3FFFFFFF) * 2 +
            if (reminderKind == ReminderKind.END) 1 else 0

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            baseId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val titleText = when (reminderKind) {
            ReminderKind.START -> when {
                minutesBefore <= 0 -> "Урок начался: ${lesson.title}"
                else -> "Через ${formatMinutesDeclension(minutesBefore)} начало: ${lesson.title}"
            }
            ReminderKind.END -> when {
                minutesBefore <= 0 -> "Урок закончился: ${lesson.title}"
                else -> "До конца урока ${formatMinutesDeclension(minutesBefore)}: ${lesson.title}"
            }
        }

        val details = buildList {
            add("${formatMinutes(lesson.startMinutes)} – ${formatMinutes(lesson.endMinutes)}")
            if (lesson.room.isNotBlank()) add(lesson.room)
            if (lesson.teacher.isNotBlank()) add(lesson.teacher)
        }.joinToString(" • ")

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_bell)
            .setColor(0xFF0EA5E9.toInt())
            .setContentTitle(titleText)
            .setContentText(details)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    if (lesson.note.isNotBlank()) "$details\n${lesson.note}" else details
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        if (!prefs.soundEnabled) {
            builder.setSilent(true)
        }
        if (prefs.vibrationEnabled) {
            builder.setDefaults(NotificationCompat.DEFAULT_VIBRATE)
        }

        try {
            NotificationManagerCompat.from(context).notify(baseId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked mid-flight
        }
    }

    fun showTestNotification(
        context: Context,
        reminderKind: ReminderKind = ReminderKind.START
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val notificationId = if (reminderKind == ReminderKind.END) {
            TEST_END_NOTIFICATION_ID
        } else {
            TEST_START_NOTIFICATION_ID
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prefs = WidgetScheduleCache.loadPreferences(context)
        val title = when (reminderKind) {
            ReminderKind.START -> if (prefs.defaultMinutesBefore == 0) {
                "Урок начался: Математика"
            } else {
                "Через ${formatMinutesDeclension(prefs.defaultMinutesBefore)} начало: Математика"
            }
            ReminderKind.END -> if (prefs.defaultMinutesBeforeEnd == 0) {
                "Урок закончился: Математика"
            } else {
                "До конца урока ${formatMinutesDeclension(prefs.defaultMinutesBeforeEnd)}: Математика"
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_bell)
            .setColor(0xFF0EA5E9.toInt())
            .setContentTitle(title)
            .setContentText("08:30 – 09:15 • Каб. 204 • Тестовое push-уведомление")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        if (!prefs.soundEnabled) {
            builder.setSilent(true)
        }

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun formatMinutesDeclension(minutes: Int): String {
        val mod100 = minutes % 100
        val mod10 = minutes % 10
        val unit = when {
            mod100 in 11..19 -> "мин"
            mod10 == 1 -> "мин"
            mod10 in 2..4 -> "мин"
            else -> "мин"
        }
        return "$minutes $unit"
    }
}
