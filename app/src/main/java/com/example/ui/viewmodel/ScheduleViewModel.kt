package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Lesson
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserPreferences
import com.example.data.repository.ScheduleRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

class ScheduleViewModel(
    private val repository: ScheduleRepository,
    private val currentUserId: String
) : ViewModel() {

    val lessonsState: StateFlow<UiState<List<Lesson>>> = repository.observeLessons(currentUserId)
        .map<List<Lesson>, UiState<List<Lesson>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing lessons", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Не удалось загрузить расписание"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val preferencesState: StateFlow<UserPreferences> = repository.observePreferences(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing preferences", firestoreError ?: error)
            emit(UserPreferences(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserPreferences(userId = currentUserId)
        )

    private val _selectedDayOfWeek = MutableStateFlow(currentIsoDayOfWeek())
    val selectedDayOfWeek: StateFlow<Int> = _selectedDayOfWeek.asStateFlow()

    private val _nowMinutes = MutableStateFlow(currentMinutesOfDay())
    val nowMinutes: StateFlow<Int> = _nowMinutes.asStateFlow()

    private val _todayIsoDay = MutableStateFlow(currentIsoDayOfWeek())
    val todayIsoDay: StateFlow<Int> = _todayIsoDay.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    init {
        viewModelScope.launch {
            while (isActive) {
                _nowMinutes.value = currentMinutesOfDay()
                _todayIsoDay.value = currentIsoDayOfWeek()
                delay(20_000L)
            }
        }
    }

    fun selectDay(dayOfWeek: Int) {
        _selectedDayOfWeek.value = dayOfWeek.coerceIn(1, 7)
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun saveLesson(lesson: Lesson, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (lesson.id.isBlank()) {
                repository.addLesson(lesson)
            } else {
                repository.updateLesson(lesson)
            }
            _isSaving.value = false
            result.onSuccess {
                _selectedDayOfWeek.value = lesson.dayOfWeek
                _feedbackMessage.value = if (lesson.id.isBlank()) "Урок добавлен" else "Урок обновлён"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Не удалось сохранить урок"
            }
        }
    }

    fun deleteLesson(lessonId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteLesson(lessonId)
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = "Урок удалён"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Не удалось удалить урок"
            }
        }
    }

    fun toggleLessonNotification(lesson: Lesson) {
        viewModelScope.launch {
            val currentlyAnyEnabled = lesson.notifyEnabled || lesson.notifyEndEnabled
            val next = !currentlyAnyEnabled
            val result = repository.toggleLessonNotifications(lesson.id, next, next)
            result.onSuccess {
                _feedbackMessage.value = if (next) {
                    "Уведомления для «${lesson.title}» включены"
                } else {
                    "Уведомления для «${lesson.title}» отключены"
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Ошибка обновления уведомления"
            }
        }
    }

    fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        val current = preferencesState.value
        val updated = transform(current)
        viewModelScope.launch {
            val result = repository.savePreferences(updated)
            result.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Не удалось сохранить настройки"
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        updatePreferences { it.copy(themeMode = mode.name) }
    }

    fun seedSampleSchedule() {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.seedSampleSchedule()
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = "Пример расписания добавлен"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Не удалось создать пример расписания"
            }
        }
    }

    private companion object {
        const val TAG = "ScheduleVM"
        const val STOP_TIMEOUT_MILLIS = 5000L

        fun currentIsoDayOfWeek(): Int {
            return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                Calendar.SATURDAY -> 6
                Calendar.SUNDAY -> 7
                else -> 1
            }
        }

        fun currentMinutesOfDay(): Int {
            val cal = Calendar.getInstance()
            return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        }
    }
}
