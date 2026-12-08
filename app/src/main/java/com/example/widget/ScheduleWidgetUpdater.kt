package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build

object ScheduleWidgetUpdater {
    const val ACTION_WIDGET_REFRESH = "com.aistudio.skyschedule.ACTION_WIDGET_REFRESH"

    fun updateAllWidgets(context: Context) {
        updateTodayWidgets(context)
        updateNextWidgets(context)
    }

    fun updateTodayWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, TodayScheduleWidgetProvider::class.java)
        )
        ids.forEach { id ->
            TodayScheduleWidgetProvider.updateAppWidget(context, manager, id)
        }
    }

    fun updateNextWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, NextLessonWidgetProvider::class.java)
        )
        ids.forEach { id ->
            NextLessonWidgetProvider.updateAppWidget(context, manager, id)
        }
    }

    fun isPinSupported(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
        } else {
            false
        }
    }

    fun requestPinTodayWidget(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = AppWidgetManager.getInstance(context)
            if (manager.isRequestPinAppWidgetSupported) {
                return manager.requestPinAppWidget(
                    ComponentName(context, TodayScheduleWidgetProvider::class.java),
                    null,
                    null
                )
            }
        }
        return false
    }

    fun requestPinNextWidget(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = AppWidgetManager.getInstance(context)
            if (manager.isRequestPinAppWidgetSupported) {
                return manager.requestPinAppWidget(
                    ComponentName(context, NextLessonWidgetProvider::class.java),
                    null,
                    null
                )
            }
        }
        return false
    }
}
