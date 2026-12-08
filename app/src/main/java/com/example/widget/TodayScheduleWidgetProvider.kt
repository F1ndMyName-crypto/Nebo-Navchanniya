package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.WidgetScheduleCache
import com.example.data.model.dayOfWeekFullRu
import com.example.data.model.formatMinutes
import java.util.Calendar

class TodayScheduleWidgetProvider : AppWidgetProvider() {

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
            ScheduleWidgetUpdater.updateTodayWidgets(context)
        }
    }

    companion object {
        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_today_schedule)

            val cal = Calendar.getInstance()
            val isoDay = calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
            val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

            val allLessons = WidgetScheduleCache.loadLessons(context)
            val todayLessons = allLessons
                .filter { it.dayOfWeek == isoDay }
                .sortedBy { it.startMinutes }

            views.setTextViewText(
                R.id.widget_today_day_title,
                "Сегодня • ${dayOfWeekFullRu(isoDay)}"
            )

            val countText = when (todayLessons.size) {
                0 -> "Нет уроков"
                1 -> "1 урок"
                in 2..4 -> "${todayLessons.size} урока"
                else -> "${todayLessons.size} уроков"
            }
            views.setTextViewText(R.id.widget_today_subtitle, "$countText • Небо Уроки")

            val activeOrNext = todayLessons.firstOrNull { nowMinutes < it.endMinutes }
            val badgeText = when {
                todayLessons.isEmpty() -> "Выходной"
                activeOrNext == null -> "Все завершены"
                nowMinutes in activeOrNext.startMinutes until activeOrNext.endMinutes ->
                    "Идёт сейчас"
                else -> "След. ${formatMinutes(activeOrNext.startMinutes)}"
            }
            views.setTextViewText(R.id.widget_today_status_badge, badgeText)

            val rowIds = listOf(
                Triple(R.id.widget_row_1, R.id.widget_row_1_time, R.id.widget_row_1_title) to R.id.widget_row_1_room,
                Triple(R.id.widget_row_2, R.id.widget_row_2_time, R.id.widget_row_2_title) to R.id.widget_row_2_room,
                Triple(R.id.widget_row_3, R.id.widget_row_3_time, R.id.widget_row_3_title) to R.id.widget_row_3_room,
                Triple(R.id.widget_row_4, R.id.widget_row_4_time, R.id.widget_row_4_title) to R.id.widget_row_4_room
            )

            // Prioritize upcoming/current lessons if there are more than 4
            val upcomingSlice = todayLessons.filter { it.endMinutes > nowMinutes }
            val displayLessons = (if (upcomingSlice.isNotEmpty()) upcomingSlice else todayLessons).take(4)

            if (displayLessons.isEmpty()) {
                views.setViewVisibility(R.id.widget_today_empty, View.VISIBLE)
                views.setViewVisibility(R.id.widget_today_rows_container, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_today_empty, View.GONE)
                views.setViewVisibility(R.id.widget_today_rows_container, View.VISIBLE)

                rowIds.forEachIndexed { index, (triple, roomId) ->
                    val (rowId, timeId, titleId) = triple
                    if (index < displayLessons.size) {
                        val lesson = displayLessons[index]
                        val isCurrent = nowMinutes in lesson.startMinutes until lesson.endMinutes
                        views.setViewVisibility(rowId, View.VISIBLE)
                        views.setInt(
                            rowId,
                            "setBackgroundResource",
                            if (isCurrent) R.drawable.widget_row_active_bg else R.drawable.widget_row_bg
                        )
                        views.setTextViewText(timeId, formatMinutes(lesson.startMinutes))
                        views.setTextViewText(titleId, lesson.title)
                        views.setTextViewText(
                            roomId,
                            lesson.room.ifBlank { formatMinutes(lesson.endMinutes) }
                        )
                    } else {
                        views.setViewVisibility(rowId, View.GONE)
                    }
                }
            }

            val openIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context,
                2001,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_today_root, openPending)

            val refreshIntent = Intent(context, TodayScheduleWidgetProvider::class.java).apply {
                action = ScheduleWidgetUpdater.ACTION_WIDGET_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                2002,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_today_refresh_btn, refreshPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}

internal fun calendarDayToIso(calendarDay: Int): Int = when (calendarDay) {
    Calendar.MONDAY -> 1
    Calendar.TUESDAY -> 2
    Calendar.WEDNESDAY -> 3
    Calendar.THURSDAY -> 4
    Calendar.FRIDAY -> 5
    Calendar.SATURDAY -> 6
    Calendar.SUNDAY -> 7
    else -> 1
}
