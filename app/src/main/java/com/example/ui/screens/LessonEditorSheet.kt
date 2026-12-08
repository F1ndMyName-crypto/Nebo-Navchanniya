package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Lesson
import com.example.data.model.LessonColorKey
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import com.example.data.model.dayOfWeekShortRu
import com.example.data.model.formatMinutes
import com.example.ui.components.LeadTimeChipSelector

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonEditorSheet(
    initialLesson: Lesson?,
    initialDayOfWeek: Int,
    preferences: UserPreferences,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Lesson) -> Unit,
    onDelete: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEdit = initialLesson != null && initialLesson.id.isNotBlank()

    var title by remember(initialLesson) { mutableStateOf(initialLesson?.title ?: "") }
    var dayOfWeek by remember(initialLesson, initialDayOfWeek) {
        mutableIntStateOf(initialLesson?.dayOfWeek ?: initialDayOfWeek)
    }
    var startMinutes by remember(initialLesson) {
        mutableIntStateOf(initialLesson?.startMinutes ?: 510)
    }
    var endMinutes by remember(initialLesson, preferences.defaultLessonDuration) {
        mutableIntStateOf(
            initialLesson?.endMinutes ?: (510 + preferences.defaultLessonDuration).coerceAtMost(1440)
        )
    }
    var room by remember(initialLesson) { mutableStateOf(initialLesson?.room ?: "") }
    var teacher by remember(initialLesson) { mutableStateOf(initialLesson?.teacher ?: "") }
    var note by remember(initialLesson) { mutableStateOf(initialLesson?.note ?: "") }
    var colorKey by remember(initialLesson) {
        mutableStateOf(initialLesson?.resolvedColorKey() ?: LessonColorKey.SKY)
    }
    var notifyEnabled by remember(initialLesson) {
        mutableStateOf(initialLesson?.notifyEnabled ?: true)
    }
    var notifyMinutesBefore by remember(initialLesson) {
        mutableStateOf(initialLesson?.notifyMinutesBefore)
    }
    var notifyEndEnabled by remember(initialLesson) {
        mutableStateOf(initialLesson?.notifyEndEnabled ?: true)
    }
    var notifyMinutesBeforeEnd by remember(initialLesson) {
        mutableStateOf(initialLesson?.notifyMinutesBeforeEnd)
    }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val systemDark = isSystemInDarkTheme()
    val isDark = when (preferences.resolvedThemeMode()) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isEdit) "Редактировать урок" else "Новый урок",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 80) title = it
                    validationError = null
                },
                label = { Text("Название предмета") },
                placeholder = { Text("Например: Математика") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_title_input")
            )

            if (!isEdit) {
                val quickSubjects = listOf(
                    "Математика", "Английский", "Физика", "История", "Информатика", "Биология"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickSubjects.forEach { subject ->
                        FilterChip(
                            selected = title == subject,
                            onClick = {
                                title = subject
                                validationError = null
                            },
                            label = { Text(subject) },
                            shape = RoundedCornerShape(999.dp)
                        )
                    }
                }
            }

            // Day selector
            Text(
                text = "День недели",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..7).forEach { day ->
                    val selected = day == dayOfWeek
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { dayOfWeek = day }
                            .testTag("editor_day_$day"),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayOfWeekShortRu(day),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // Start & End Time
            Text(
                text = "Время занятия",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showStartTimePicker = true }
                        .testTag("editor_start_time_button"),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = "Выбрать время начала",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Начало",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMinutes(startMinutes),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showEndTimePicker = true }
                        .testTag("editor_end_time_button"),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = "Выбрать время окончания",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Конец",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMinutes(endMinutes),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Quick duration chips
            val currentDuration = endMinutes - startMinutes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(40, 45, 60, 80, 90).forEach { mins ->
                    FilterChip(
                        selected = currentDuration == mins,
                        onClick = {
                            endMinutes = (startMinutes + mins).coerceAtMost(1440)
                            validationError = null
                        },
                        label = { Text("$mins мин") },
                        shape = RoundedCornerShape(999.dp)
                    )
                }
            }

            // Room and teacher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = room,
                    onValueChange = { if (it.length <= 40) room = it },
                    label = { Text("Кабинет") },
                    placeholder = { Text("Каб. 204") },
                    leadingIcon = { Icon(Icons.Rounded.MeetingRoom, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lesson_room_input")
                )

                OutlinedTextField(
                    value = teacher,
                    onValueChange = { if (it.length <= 60) teacher = it },
                    label = { Text("Учитель") },
                    placeholder = { Text("Иванова Е.А.") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lesson_teacher_input")
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 200) note = it },
                label = { Text("Заметка или домашнее задание") },
                placeholder = { Text("Необязательно") },
                maxLines = 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_note_input")
            )

            // Color tag
            Text(
                text = "Цвет карточки",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LessonColorKey.entries.forEach { option ->
                    val swatch = if (isDark) option.darkAccent else option.lightAccent
                    val selected = option == colorKey
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (selected) 3.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { colorKey = option }
                            .testTag("color_swatch_${option.name}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = option.displayName,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Start Notification section
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Push о начале урока",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (notifyEnabled) {
                                        val mins = notifyMinutesBefore ?: preferences.defaultMinutesBefore
                                        if (mins == 0) "В момент начала урока" else "За $mins мин до начала"
                                    } else {
                                        "Уведомление о начале отключено"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = notifyEnabled,
                            onCheckedChange = { notifyEnabled = it },
                            modifier = Modifier.testTag("editor_notify_start_switch")
                        )
                    }

                    if (notifyEnabled) {
                        LeadTimeChipSelector(
                            selectedMinutes = notifyMinutesBefore,
                            presets = listOf(0, 1, 5, 10, 15),
                            zeroLabel = "В начале",
                            customDialogTitle = "За сколько мин до начала?",
                            defaultFallbackMinutes = preferences.defaultMinutesBefore,
                            testTagPrefix = "editor_start_lead",
                            onSelectMinutes = { notifyMinutesBefore = it }
                        )
                    }
                }
            }

            // End / Finish Notification section
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Push об окончании урока",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (notifyEndEnabled) {
                                        val mins = notifyMinutesBeforeEnd ?: preferences.defaultMinutesBeforeEnd
                                        if (mins == 0) "Точно по окончании урока" else "За $mins мин до конца"
                                    } else {
                                        "Уведомление об окончании отключено"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = notifyEndEnabled,
                            onCheckedChange = { notifyEndEnabled = it },
                            modifier = Modifier.testTag("editor_notify_end_switch")
                        )
                    }

                    if (notifyEndEnabled) {
                        LeadTimeChipSelector(
                            selectedMinutes = notifyMinutesBeforeEnd,
                            presets = listOf(0, 1, 3, 5, 10),
                            zeroLabel = "В конце",
                            customDialogTitle = "За сколько мин до конца?",
                            defaultFallbackMinutes = preferences.defaultMinutesBeforeEnd,
                            testTagPrefix = "editor_end_lead",
                            onSelectMinutes = { notifyMinutesBeforeEnd = it }
                        )
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isEdit && initialLesson != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("editor_delete_button")
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить урок")
                    }
                }

                Button(
                    onClick = {
                        val trimmed = title.trim()
                        if (trimmed.isEmpty()) {
                            validationError = "Введите название предмета"
                            return@Button
                        }
                        if (endMinutes <= startMinutes) {
                            validationError = "Время окончания должно быть позже начала"
                            return@Button
                        }
                        onSave(
                            Lesson(
                                id = initialLesson?.id ?: "",
                                userId = initialLesson?.userId ?: "",
                                title = trimmed,
                                dayOfWeek = dayOfWeek,
                                startMinutes = startMinutes,
                                endMinutes = endMinutes,
                                room = room.trim(),
                                teacher = teacher.trim(),
                                note = note.trim(),
                                colorKey = colorKey.name,
                                notifyEnabled = notifyEnabled,
                                notifyMinutesBefore = notifyMinutesBefore,
                                notifyEndEnabled = notifyEndEnabled,
                                notifyMinutesBeforeEnd = notifyMinutesBeforeEnd,
                                createdAt = initialLesson?.createdAt,
                                updatedAt = initialLesson?.updatedAt
                            )
                        )
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("editor_save_button")
                ) {
                    Text(
                        text = if (isSaving) "Сохранение..." else if (isEdit) "Сохранить" else "Добавить урок",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showStartTimePicker) {
        TimePickerModalDialog(
            title = "Начало урока",
            initialMinutes = startMinutes,
            onDismiss = { showStartTimePicker = false },
            onConfirm = { picked ->
                val prevDuration = (endMinutes - startMinutes).coerceAtLeast(15)
                startMinutes = picked
                endMinutes = (picked + prevDuration).coerceAtMost(1440)
                if (endMinutes <= startMinutes) {
                    endMinutes = (startMinutes + 45).coerceAtMost(1440)
                }
                showStartTimePicker = false
            }
        )
    }

    if (showEndTimePicker) {
        TimePickerModalDialog(
            title = "Окончание урока",
            initialMinutes = endMinutes,
            onDismiss = { showEndTimePicker = false },
            onConfirm = { picked ->
                if (picked <= startMinutes) {
                    validationError = "Время окончания должно быть позже начала"
                } else {
                    endMinutes = picked
                    validationError = null
                }
                showEndTimePicker = false
            }
        )
    }

    if (showDeleteConfirm && initialLesson != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Удалить урок?") },
            text = { Text("Занятие «${initialLesson.title}» будет удалено из расписания, а его напоминания отменены.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(initialLesson.id)
                    }
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerModalDialog(
    title: String,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = (initialMinutes / 60).coerceIn(0, 23),
        initialMinute = (initialMinutes % 60).coerceIn(0, 59),
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            TimePicker(state = state)
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text("Готово")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
