package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.WidgetScheduleCache
import com.example.data.model.dayOfWeekShortRu
import com.example.data.model.formatMinutes
import java.util.Calendar

class NextLessonWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateAppWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ScheduleWidgetUpdater.ACTION_WIDGET_REFRESH) {
            ScheduleWidgetUpdater.updateNextWidgets(context)
        }
    }

    companion object {
        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_next_lesson)

            val cal = Calendar.getInstance()
            val isoDay = calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
            val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

            val allLessons = WidgetScheduleCache.loadLessons(context)
            val todayLessons = allLessons
                .filter { it.dayOfWeek == isoDay }
                .sortedBy { it.startMinutes }

            val currentLesson = todayLessons.firstOrNull { nowMinutes in it.startMinutes until it.endMinutes }
            val nextToday = todayLessons.firstOrNull { it.startMinutes > nowMinutes }

            when {
                currentLesson != null -> {
                    val leftMin = currentLesson.endMinutes - nowMinutes
                    views.setTextViewText(R.id.widget_next_badge, "Идёт сейчас • ещё $leftMin мин")
                    views.setTextViewText(R.id.widget_next_title, currentLesson.title)
                    val meta = buildList {
                        add(currentLesson.formatTimeRange())
                        if (currentLesson.room.isNotBlank()) add(currentLesson.room)
                    }.joinToString(" • ")
                    views.setTextViewText(R.id.widget_next_meta, meta)
                    views.setTextViewText(R.id.widget_next_countdown, formatMinutes(currentLesson.endMinutes))
                }
                nextToday != null -> {
                    val untilMin = nextToday.startMinutes - nowMinutes
                    val badge = if (untilMin <= 60) "Через $untilMin мин" else "Следующий сегодня"
                    views.setTextViewText(R.id.widget_next_badge, badge)
                    views.setTextViewText(R.id.widget_next_title, nextToday.title)
                    val meta = buildList {
                        add(nextToday.formatTimeRange())
                        if (nextToday.room.isNotBlank()) add(nextToday.room)
                    }.joinToString(" • ")
                    views.setTextViewText(R.id.widget_next_meta, meta)
                    views.setTextViewText(R.id.widget_next_countdown, formatMinutes(nextToday.startMinutes))
                }
                else -> {
                    val nextDayPair = (1..7).firstNotNullOfOrNull { offset ->
                        val checkDay = ((isoDay - 1 + offset) % 7) + 1
                        val first = allLessons
                            .filter { it.dayOfWeek == checkDay }
                            .minByOrNull { it.startMinutes }
                        first?.let { checkDay to it }
                    }
                    if (nextDayPair != null) {
                        val (day, lesson) = nextDayPair
                        views.setTextViewText(
                            R.id.widget_next_badge,
                            "Ближайший • ${dayOfWeekShortRu(day)}"
                        )
                        views.setTextViewText(R.id.widget_next_title, lesson.title)
                        val meta = buildList {
                            add(lesson.formatTimeRange())
                            if (lesson.room.isNotBlank()) add(lesson.room)
                        }.joinToString(" • ")
                        views.setTextViewText(R.id.widget_next_meta, meta)
                        views.setTextViewText(R.id.widget_next_countdown, formatMinutes(lesson.startMinutes))
                    } else {
                        views.setTextViewText(R.id.widget_next_badge, "Небо Уроки")
                        views.setTextViewText(R.id.widget_next_title, "Расписание пусто")
                        views.setTextViewText(R.id.widget_next_meta, "Нажмите, чтобы добавить уроки")
                        views.setTextViewText(R.id.widget_next_countdown, "+")
                    }
                }
            }

            val openIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context,
                2003,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_next_root, openPending)

            val refreshIntent = Intent(context, NextLessonWidgetProvider::class.java).apply {
                action = ScheduleWidgetUpdater.ACTION_WIDGET_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                2004,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_next_refresh_btn, refreshPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
