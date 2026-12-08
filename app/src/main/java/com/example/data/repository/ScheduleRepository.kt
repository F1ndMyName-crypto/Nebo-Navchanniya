package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.WidgetScheduleCache
import com.example.data.model.Lesson
import com.example.data.model.LessonColorKey
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.notifications.LessonAlarmScheduler
import com.example.widget.ScheduleWidgetUpdater
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ScheduleRepository(
    private val db: FirebaseFirestore,
    private val appContext: Context,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        appContext = context.applicationContext
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeLessons(userId: String): Flow<List<Lesson>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/lessons"
        emitAll(
            db.collection("users").document(uid).collection("lessons")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(
                        Lesson::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<Lesson> { it.dayOfWeek }.thenBy { it.startMinutes })
                    WidgetScheduleCache.saveLessons(appContext, list)
                    val prefs = WidgetScheduleCache.loadPreferences(appContext)
                    LessonAlarmScheduler.rescheduleAll(appContext, list, prefs)
                    ScheduleWidgetUpdater.updateAllWidgets(appContext)
                    list
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePreferences(userId: String): Flow<UserPreferences> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/settings/preferences"
        emitAll(
            db.collection("users").document(uid).collection("settings").document("preferences")
                .snapshots()
                .map { snapshot ->
                    val prefs = if (snapshot.exists()) {
                        snapshot.toObject(
                            UserPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: UserPreferences(userId = uid)
                    } else {
                        UserPreferences(userId = uid)
                    }
                    WidgetScheduleCache.savePreferences(appContext, prefs)
                    val lessons = WidgetScheduleCache.loadLessons(appContext)
                    LessonAlarmScheduler.rescheduleAll(appContext, lessons, prefs)
                    ScheduleWidgetUpdater.updateAllWidgets(appContext)
                    prefs
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addLesson(lesson: Lesson): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lessons"
        return try {
            val uid = requireUserId()
            val cleanTitle = lesson.title.trim()
            require(cleanTitle.length in 1..80) { "Название урока должно быть от 1 до 80 символов" }
            require(lesson.dayOfWeek in 1..7) { "Некорректный день недели" }
            require(lesson.startMinutes in 0..1439) { "Некорректное время начала" }
            require(lesson.endMinutes in (lesson.startMinutes + 1)..1440) {
                "Время окончания должно быть позже времени начала"
            }

            val cleanRoom = lesson.room.trim().take(40)
            val cleanTeacher = lesson.teacher.trim().take(60)
            val cleanNote = lesson.note.trim().take(200)
            val validColor = LessonColorKey.fromRaw(lesson.colorKey).name
            val validNotifyBefore = lesson.notifyMinutesBefore?.coerceIn(0, 120)
            val validNotifyBeforeEnd = lesson.notifyMinutesBeforeEnd?.coerceIn(0, 120)

            val docRef = db.collection("users").document(uid).collection("lessons").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to cleanTitle,
                "dayOfWeek" to lesson.dayOfWeek,
                "startMinutes" to lesson.startMinutes,
                "endMinutes" to lesson.endMinutes,
                "room" to cleanRoom.takeIf { it.isNotEmpty() },
                "teacher" to cleanTeacher.takeIf { it.isNotEmpty() },
                "note" to cleanNote.takeIf { it.isNotEmpty() },
                "colorKey" to validColor,
                "notifyEnabled" to lesson.notifyEnabled,
                "notifyMinutesBefore" to validNotifyBefore,
                "notifyEndEnabled" to lesson.notifyEndEnabled,
                "notifyMinutesBeforeEnd" to validNotifyBeforeEnd,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLesson(lesson: Lesson): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lessons/${lesson.id}"
        return try {
            val uid = requireUserId()
            require(lesson.id.isNotBlank()) { "ID урока не может быть пустым" }
            val cleanTitle = lesson.title.trim()
            require(cleanTitle.length in 1..80) { "Название урока должно быть от 1 до 80 символов" }
            require(lesson.dayOfWeek in 1..7) { "Некорректный день недели" }
            require(lesson.startMinutes in 0..1439) { "Некорректное время начала" }
            require(lesson.endMinutes in (lesson.startMinutes + 1)..1440) {
                "Время окончания должно быть позже времени начала"
            }

            val cleanRoom = lesson.room.trim().take(40)
            val cleanTeacher = lesson.teacher.trim().take(60)
            val cleanNote = lesson.note.trim().take(200)
            val validColor = LessonColorKey.fromRaw(lesson.colorKey).name
            val validNotifyBefore = lesson.notifyMinutesBefore?.coerceIn(0, 120)
            val validNotifyBeforeEnd = lesson.notifyMinutesBeforeEnd?.coerceIn(0, 120)

            val docRef = db.collection("users").document(uid).collection("lessons").document(lesson.id)
            docPath = docRef.path

            val updates = mapOf<String, Any>(
                "title" to cleanTitle,
                "dayOfWeek" to lesson.dayOfWeek,
                "startMinutes" to lesson.startMinutes,
                "endMinutes" to lesson.endMinutes,
                "room" to (cleanRoom.ifEmpty { FieldValue.delete() }),
                "teacher" to (cleanTeacher.ifEmpty { FieldValue.delete() }),
                "note" to (cleanNote.ifEmpty { FieldValue.delete() }),
                "colorKey" to validColor,
                "notifyEnabled" to lesson.notifyEnabled,
                "notifyMinutesBefore" to (validNotifyBefore ?: FieldValue.delete()),
                "notifyEndEnabled" to lesson.notifyEndEnabled,
                "notifyMinutesBeforeEnd" to (validNotifyBeforeEnd ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLessonNotifications(
        lessonId: String,
        startEnabled: Boolean,
        endEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lessons/$lessonId"
        return try {
            val uid = requireUserId()
            require(lessonId.isNotBlank()) { "ID урока не может быть пустым" }
            val docRef = db.collection("users").document(uid).collection("lessons").document(lessonId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "notifyEnabled" to startEnabled,
                    "notifyEndEnabled" to endEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLesson(lessonId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lessons/$lessonId"
        return try {
            val uid = requireUserId()
            require(lessonId.isNotBlank()) { "ID урока не может быть пустым" }
            val docRef = db.collection("users").document(uid).collection("lessons").document(lessonId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(prefs: UserPreferences): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/preferences"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("settings").document("preferences")
            docPath = docRef.path

            val safeMinutesBefore = prefs.defaultMinutesBefore.coerceIn(0, 120)
            val safeMinutesBeforeEnd = prefs.defaultMinutesBeforeEnd.coerceIn(0, 120)
            val safeDuration = prefs.defaultLessonDuration.coerceIn(15, 180)
            val safeTheme = ThemeMode.fromRaw(prefs.themeMode).name

            val exists = docRef.get().await().exists()
            if (!exists) {
                val createPayload = mapOf<String, Any>(
                    "userId" to uid,
                    "notificationsEnabled" to prefs.notificationsEnabled,
                    "defaultMinutesBefore" to safeMinutesBefore,
                    "endNotificationsEnabled" to prefs.endNotificationsEnabled,
                    "defaultMinutesBeforeEnd" to safeMinutesBeforeEnd,
                    "soundEnabled" to prefs.soundEnabled,
                    "vibrationEnabled" to prefs.vibrationEnabled,
                    "weekendNotifications" to prefs.weekendNotifications,
                    "defaultLessonDuration" to safeDuration,
                    "themeMode" to safeTheme,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf<String, Any>(
                    "notificationsEnabled" to prefs.notificationsEnabled,
                    "defaultMinutesBefore" to safeMinutesBefore,
                    "endNotificationsEnabled" to prefs.endNotificationsEnabled,
                    "defaultMinutesBeforeEnd" to safeMinutesBeforeEnd,
                    "soundEnabled" to prefs.soundEnabled,
                    "vibrationEnabled" to prefs.vibrationEnabled,
                    "weekendNotifications" to prefs.weekendNotifications,
                    "defaultLessonDuration" to safeDuration,
                    "themeMode" to safeTheme,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            WidgetScheduleCache.saveThemeModeLocal(appContext, ThemeMode.fromRaw(safeTheme))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedSampleSchedule(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lessons"
        return try {
            val uid = requireUserId()
            val collectionRef = db.collection("users").document(uid).collection("lessons")
            val samples = listOf(
                Lesson(title = "Математика", dayOfWeek = 1, startMinutes = 510, endMinutes = 555, room = "Каб. 204", teacher = "Смирнова О.В.", colorKey = LessonColorKey.SKY.name),
                Lesson(title = "Английский язык", dayOfWeek = 1, startMinutes = 565, endMinutes = 610, room = "Каб. 312", teacher = "Петрова М.А.", colorKey = LessonColorKey.TEAL.name),
                Lesson(title = "Информатика", dayOfWeek = 1, startMinutes = 625, endMinutes = 670, room = "Комп. класс", teacher = "Козлов Д.И.", colorKey = LessonColorKey.INDIGO.name),
                Lesson(title = "Физика", dayOfWeek = 2, startMinutes = 510, endMinutes = 555, room = "Каб. 108", teacher = "Волков А.С.", colorKey = LessonColorKey.OCEAN.name),
                Lesson(title = "Литература", dayOfWeek = 2, startMinutes = 565, endMinutes = 610, room = "Каб. 215", teacher = "Соколова Н.П.", colorKey = LessonColorKey.AMBER.name),
                Lesson(title = "История", dayOfWeek = 3, startMinutes = 510, endMinutes = 555, room = "Каб. 301", teacher = "Морозов В.К.", colorKey = LessonColorKey.VIOLET.name),
                Lesson(title = "Биология", dayOfWeek = 3, startMinutes = 565, endMinutes = 610, room = "Каб. 114", teacher = "Зайцева Т.Л.", colorKey = LessonColorKey.EMERALD.name),
                Lesson(title = "Химия", dayOfWeek = 4, startMinutes = 510, endMinutes = 555, room = "Лаб. 102", teacher = "Новикова И.Р.", colorKey = LessonColorKey.CORAL.name),
                Lesson(title = "География", dayOfWeek = 5, startMinutes = 510, endMinutes = 555, room = "Каб. 209", teacher = "Орлов П.Е.", colorKey = LessonColorKey.SKY.name)
            )
            val batch = db.batch()
            samples.forEach { sample ->
                val docRef = collectionRef.document()
                docPath = docRef.path
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "title" to sample.title,
                    "dayOfWeek" to sample.dayOfWeek,
                    "startMinutes" to sample.startMinutes,
                    "endMinutes" to sample.endMinutes,
                    "room" to sample.room,
                    "teacher" to sample.teacher,
                    "colorKey" to sample.colorKey,
                    "notifyEnabled" to true,
                    "notifyEndEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(docRef, payload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
