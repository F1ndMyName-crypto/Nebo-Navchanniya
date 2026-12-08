package com.example.data.local

import android.content.Context
import com.example.data.model.Lesson
import com.example.data.model.LessonColorKey
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight local snapshot cache used by home-screen AppWidgets and AlarmManager receivers
 * so they can read the latest schedule offline without launching an interactive Firestore session.
 */
object WidgetScheduleCache {
    private const val PREFS_NAME = "nebo_schedule_cache"
    private const val KEY_LESSONS = "lessons_json"
    private const val KEY_PREFS = "preferences_json"
    private const val KEY_THEME_MODE = "theme_mode"

    fun saveLessons(context: Context, lessons: List<Lesson>) {
        val array = JSONArray()
        lessons.forEach { lesson ->
            val obj = JSONObject().apply {
                put("id", lesson.id)
                put("userId", lesson.userId)
                put("title", lesson.title)
                put("dayOfWeek", lesson.dayOfWeek)
                put("startMinutes", lesson.startMinutes)
                put("endMinutes", lesson.endMinutes)
                put("room", lesson.room)
                put("teacher", lesson.teacher)
                put("note", lesson.note)
                put("colorKey", lesson.colorKey)
                put("notifyEnabled", lesson.notifyEnabled)
                if (lesson.notifyMinutesBefore != null) {
                    put("notifyMinutesBefore", lesson.notifyMinutesBefore)
                }
                put("notifyEndEnabled", lesson.notifyEndEnabled)
                if (lesson.notifyMinutesBeforeEnd != null) {
                    put("notifyMinutesBeforeEnd", lesson.notifyMinutesBeforeEnd)
                }
            }
            array.put(obj)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LESSONS, array.toString())
            .apply()
    }

    fun loadLessons(context: Context): List<Lesson> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LESSONS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        Lesson(
                            id = obj.optString("id", ""),
                            userId = obj.optString("userId", ""),
                            title = obj.optString("title", ""),
                            dayOfWeek = obj.optInt("dayOfWeek", 1),
                            startMinutes = obj.optInt("startMinutes", 510),
                            endMinutes = obj.optInt("endMinutes", 555),
                            room = obj.optString("room", ""),
                            teacher = obj.optString("teacher", ""),
                            note = obj.optString("note", ""),
                            colorKey = obj.optString("colorKey", LessonColorKey.SKY.name),
                            notifyEnabled = obj.optBoolean("notifyEnabled", true),
                            notifyMinutesBefore = if (obj.has("notifyMinutesBefore") && !obj.isNull("notifyMinutesBefore")) {
                                obj.optInt("notifyMinutesBefore")
                            } else null,
                            notifyEndEnabled = obj.optBoolean("notifyEndEnabled", true),
                            notifyMinutesBeforeEnd = if (obj.has("notifyMinutesBeforeEnd") && !obj.isNull("notifyMinutesBeforeEnd")) {
                                obj.optInt("notifyMinutesBeforeEnd")
                            } else null
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun savePreferences(context: Context, prefs: UserPreferences) {
        val obj = JSONObject().apply {
            put("userId", prefs.userId)
            put("notificationsEnabled", prefs.notificationsEnabled)
            put("defaultMinutesBefore", prefs.defaultMinutesBefore)
            put("endNotificationsEnabled", prefs.endNotificationsEnabled)
            put("defaultMinutesBeforeEnd", prefs.defaultMinutesBeforeEnd)
            put("soundEnabled", prefs.soundEnabled)
            put("vibrationEnabled", prefs.vibrationEnabled)
            put("weekendNotifications", prefs.weekendNotifications)
            put("defaultLessonDuration", prefs.defaultLessonDuration)
            put("themeMode", prefs.themeMode)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PREFS, obj.toString())
            .putString(KEY_THEME_MODE, prefs.themeMode)
            .apply()
    }

    fun loadPreferences(context: Context): UserPreferences {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PREFS, null) ?: return UserPreferences()
        return try {
            val obj = JSONObject(raw)
            UserPreferences(
                userId = obj.optString("userId", ""),
                notificationsEnabled = obj.optBoolean("notificationsEnabled", true),
                defaultMinutesBefore = obj.optInt("defaultMinutesBefore", 0),
                endNotificationsEnabled = obj.optBoolean("endNotificationsEnabled", true),
                defaultMinutesBeforeEnd = obj.optInt("defaultMinutesBeforeEnd", 5),
                soundEnabled = obj.optBoolean("soundEnabled", true),
                vibrationEnabled = obj.optBoolean("vibrationEnabled", true),
                weekendNotifications = obj.optBoolean("weekendNotifications", false),
                defaultLessonDuration = obj.optInt("defaultLessonDuration", 45),
                themeMode = obj.optString("themeMode", ThemeMode.SYSTEM.name)
            )
        } catch (_: Exception) {
            UserPreferences()
        }
    }

    fun loadThemeMode(context: Context): ThemeMode {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return ThemeMode.fromRaw(raw)
    }

    fun saveThemeModeLocal(context: Context, mode: ThemeMode) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
    }

    fun clearAll(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_LESSONS)
            .remove(KEY_PREFS)
            .apply()
    }
}
