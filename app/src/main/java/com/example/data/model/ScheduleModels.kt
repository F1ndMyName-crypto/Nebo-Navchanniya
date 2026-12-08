package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class LessonColorKey(
    val displayName: String,
    val lightAccent: Color,
    val darkAccent: Color,
    val lightContainer: Color,
    val darkContainer: Color
) {
    SKY(
        displayName = "Небесный",
        lightAccent = Color(0xFF0284C7),
        darkAccent = Color(0xFF38BDF8),
        lightContainer = Color(0xFFE0F2FE),
        darkContainer = Color(0xFF0C3A5A)
    ),
    OCEAN(
        displayName = "Лазурный",
        lightAccent = Color(0xFF0369A1),
        darkAccent = Color(0xFF60A5FA),
        lightContainer = Color(0xFFDBEAFE),
        darkContainer = Color(0xFF132F54)
    ),
    TEAL(
        displayName = "Бирюзовый",
        lightAccent = Color(0xFF0D9488),
        darkAccent = Color(0xFF2DD4BF),
        lightContainer = Color(0xFFCCFBF1),
        darkContainer = Color(0xFF0E3E3B)
    ),
    INDIGO(
        displayName = "Индиго",
        lightAccent = Color(0xFF4F46E5),
        darkAccent = Color(0xFF818CF8),
        lightContainer = Color(0xFFE0E7FF),
        darkContainer = Color(0xFF212659)
    ),
    EMERALD(
        displayName = "Изумрудный",
        lightAccent = Color(0xFF059669),
        darkAccent = Color(0xFF34D399),
        lightContainer = Color(0xFFD1FAE5),
        darkContainer = Color(0xFF0D3B2E)
    ),
    AMBER(
        displayName = "Янтарный",
        lightAccent = Color(0xFFD97706),
        darkAccent = Color(0xFFFBBF24),
        lightContainer = Color(0xFFFEF3C7),
        darkContainer = Color(0xFF47300A)
    ),
    CORAL(
        displayName = "Коралловый",
        lightAccent = Color(0xFFE11D48),
        darkAccent = Color(0xFFFB7185),
        lightContainer = Color(0xFFFFE4E6),
        darkContainer = Color(0xFF4A1324)
    ),
    VIOLET(
        displayName = "Сиреневый",
        lightAccent = Color(0xFF7C3AED),
        darkAccent = Color(0xFFA78BFA),
        lightContainer = Color(0xFFEDE9FE),
        darkContainer = Color(0xFF2E1E59)
    );

    companion object {
        fun fromRaw(raw: String?): LessonColorKey =
            entries.firstOrNull { it.name == raw } ?: SKY
    }
}

enum class ThemeMode(val labelRu: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

@Keep
@IgnoreExtraProperties
data class Lesson(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val dayOfWeek: Int = 1,
    val startMinutes: Int = 510,
    val endMinutes: Int = 555,
    val room: String = "",
    val teacher: String = "",
    val note: String = "",
    val colorKey: String = LessonColorKey.SKY.name,
    val notifyEnabled: Boolean = true,
    val notifyMinutesBefore: Int? = null,
    val notifyEndEnabled: Boolean = true,
    val notifyMinutesBeforeEnd: Int? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedColorKey(): LessonColorKey = LessonColorKey.fromRaw(colorKey)

    fun formatTimeRange(): String = "${formatMinutes(startMinutes)} – ${formatMinutes(endMinutes)}"
}

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    val userId: String = "",
    val notificationsEnabled: Boolean = true,
    val defaultMinutesBefore: Int = 0,
    val endNotificationsEnabled: Boolean = true,
    val defaultMinutesBeforeEnd: Int = 5,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val weekendNotifications: Boolean = false,
    val defaultLessonDuration: Int = 45,
    val themeMode: String = ThemeMode.SYSTEM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedThemeMode(): ThemeMode = ThemeMode.fromRaw(themeMode)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun formatMinutes(totalMinutes: Int): String {
    val clamped = totalMinutes.coerceIn(0, 1440)
    val h = clamped / 60
    val m = clamped % 60
    return "%02d:%02d".format(h, m)
}

fun dayOfWeekShortRu(dayOfWeek: Int): String = when (dayOfWeek) {
    1 -> "Пн"
    2 -> "Вт"
    3 -> "Ср"
    4 -> "Чт"
    5 -> "Пт"
    6 -> "Сб"
    7 -> "Вс"
    else -> "Пн"
}

fun dayOfWeekFullRu(dayOfWeek: Int): String = when (dayOfWeek) {
    1 -> "Понедельник"
    2 -> "Вторник"
    3 -> "Среда"
    4 -> "Четверг"
    5 -> "Пятница"
    6 -> "Суббота"
    7 -> "Воскресенье"
    else -> "Понедельник"
}
