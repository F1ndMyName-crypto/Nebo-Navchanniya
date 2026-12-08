package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Lesson
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserPreferences
import com.example.data.model.dayOfWeekFullRu
import com.example.data.model.dayOfWeekShortRu
import com.example.data.model.formatMinutes
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ScheduleScreen(
    lessonsState: UiState<List<Lesson>>,
    preferences: UserPreferences,
    selectedDayOfWeek: Int,
    todayIsoDay: Int,
    nowMinutes: Int,
    userDisplayName: String?,
    onSelectDay: (Int) -> Unit,
    onAddLessonClick: (Int) -> Unit,
    onEditLessonClick: (Lesson) -> Unit,
    onToggleLessonNotification: (Lesson) -> Unit,
    onQuickThemeToggle: () -> Unit,
    onSeedSampleSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (preferences.resolvedThemeMode()) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val weekDates = remember(todayIsoDay) { computeCurrentWeekDayNumbers(todayIsoDay) }
    val todayHeaderDate = remember(todayIsoDay) {
        val sdf = SimpleDateFormat("d MMMM, EEEE", Locale("ru"))
        sdf.format(Calendar.getInstance().time).replaceFirstChar { it.uppercase() }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (lessonsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Загружаем расписание...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Не удалось загрузить расписание",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = lessonsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            is UiState.Success -> {
                val allLessons = lessonsState.data
                val dayLessons = remember(allLessons, selectedDayOfWeek) {
                    allLessons.filter { it.dayOfWeek == selectedDayOfWeek }
                        .sortedBy { it.startMinutes }
                }
                val todayLessons = remember(allLessons, todayIsoDay) {
                    allLessons.filter { it.dayOfWeek == todayIsoDay }
                        .sortedBy { it.startMinutes }
                }
                val lessonCountsByDay = remember(allLessons) {
                    allLessons.groupingBy { it.dayOfWeek }.eachCount()
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "header") {
                        ScheduleTopHeader(
                            userDisplayName = userDisplayName,
                            dateLabel = todayHeaderDate,
                            isDark = isDark,
                            onQuickThemeToggle = onQuickThemeToggle
                        )
                    }

                    item(key = "live_hero") {
                        LiveStatusHeroCard(
                            todayLessons = todayLessons,
                            allLessonsCount = allLessons.size,
                            nowMinutes = nowMinutes,
                            isTodaySelected = selectedDayOfWeek == todayIsoDay,
                            onJumpToToday = { onSelectDay(todayIsoDay) }
                        )
                    }

                    item(key = "day_selector") {
                        WeekDaySelectorStrip(
                            selectedDay = selectedDayOfWeek,
                            todayIsoDay = todayIsoDay,
                            weekDates = weekDates,
                            lessonCountsByDay = lessonCountsByDay,
                            onSelectDay = onSelectDay
                        )
                    }

                    item(key = "day_summary_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = dayOfWeekFullRu(selectedDayOfWeek),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                val countLabel = when (dayLessons.size) {
                                    0 -> "Нет запланированных занятий"
                                    1 -> "1 занятие"
                                    in 2..4 -> "${dayLessons.size} занятия"
                                    else -> "${dayLessons.size} занятий"
                                }
                                Text(
                                    text = countLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onAddLessonClick(selectedDayOfWeek) }
                                    .testTag("header_add_lesson_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Добавить урок",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Добавить",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    if (dayLessons.isEmpty()) {
                        item(key = "empty_day") {
                            EmptyDayCard(
                                hasAnyLessonsInWeek = allLessons.isNotEmpty(),
                                selectedDayOfWeek = selectedDayOfWeek,
                                onAddLessonClick = { onAddLessonClick(selectedDayOfWeek) },
                                onSeedSampleSchedule = onSeedSampleSchedule
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = dayLessons,
                            key = { _, lesson -> lesson.id }
                        ) { index, lesson ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (index > 0) {
                                    val prev = dayLessons[index - 1]
                                    val breakMinutes = lesson.startMinutes - prev.endMinutes
                                    if (breakMinutes > 0) {
                                        BreakDurationDivider(breakMinutes = breakMinutes)
                                    }
                                }

                                val isCurrent = selectedDayOfWeek == todayIsoDay &&
                                    nowMinutes in lesson.startMinutes until lesson.endMinutes
                                val isCompleted = selectedDayOfWeek == todayIsoDay &&
                                    nowMinutes >= lesson.endMinutes

                                LessonTimelineCard(
                                    index = index + 1,
                                    lesson = lesson,
                                    preferences = preferences,
                                    isDark = isDark,
                                    isCurrent = isCurrent,
                                    isCompleted = isCompleted,
                                    nowMinutes = nowMinutes,
                                    onClick = { onEditLessonClick(lesson) },
                                    onToggleNotification = { onToggleLessonNotification(lesson) }
                                )
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleTopHeader(
    userDisplayName: String?,
    dateLabel: String,
    isDark: Boolean,
    onQuickThemeToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            val greeting = if (!userDisplayName.isNullOrBlank()) {
                "Привет, ${userDisplayName.substringBefore(" ")}"
            } else {
                "Небо Уроки"
            }
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            IconButton(
                onClick = onQuickThemeToggle,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("quick_theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (isDark) "Переключить на светлую тему" else "Переключить на тёмную тему",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun LiveStatusHeroCard(
    todayLessons: List<Lesson>,
    allLessonsCount: Int,
    nowMinutes: Int,
    isTodaySelected: Boolean,
    onJumpToToday: () -> Unit
) {
    val currentLesson = todayLessons.firstOrNull { nowMinutes in it.startMinutes until it.endMinutes }
    val nextLesson = todayLessons.firstOrNull { it.startMinutes > nowMinutes }

    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradientBrush)
            .clickable(enabled = !isTodaySelected, onClick = onJumpToToday)
            .padding(20.dp)
            .testTag("live_status_hero_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = when {
                            currentLesson != null -> "Идёт сейчас"
                            nextLesson != null -> "Ближайшее занятие"
                            todayLessons.isNotEmpty() -> "Занятия на сегодня завершены"
                            else -> "Сегодня без уроков"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                if (!isTodaySelected) {
                    Text(
                        text = "К сегодняшнему дню →",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                } else {
                    Text(
                        text = "Всего в неделе: $allLessonsCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            when {
                currentLesson != null -> {
                    val total = (currentLesson.endMinutes - currentLesson.startMinutes).coerceAtLeast(1)
                    val elapsed = (nowMinutes - currentLesson.startMinutes).coerceIn(0, total)
                    val left = (currentLesson.endMinutes - nowMinutes).coerceAtLeast(0)
                    val progress = elapsed.toFloat() / total.toFloat()

                    Text(
                        text = currentLesson.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(currentLesson.formatTimeRange())
                            if (currentLesson.room.isNotBlank()) append(" • ${currentLesson.room}")
                            append(" • осталось $left мин")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.28f)
                    )
                }

                nextLesson != null -> {
                    val waitMin = nextLesson.startMinutes - nowMinutes
                    val waitText = if (waitMin >= 60) {
                        val h = waitMin / 60
                        val m = waitMin % 60
                        if (m == 0) "через $h ч" else "через $h ч $m мин"
                    } else {
                        "через $waitMin мин"
                    }
                    Text(
                        text = nextLesson.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append("Начало в ${formatMinutes(nextLesson.startMinutes)} ($waitText)")
                            if (nextLesson.room.isNotBlank()) append(" • ${nextLesson.room}")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                todayLessons.isNotEmpty() -> {
                    Text(
                        text = "Отличная работа!",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Все ${todayLessons.size} занятий на сегодня уже прошли. Настройте звонки или загляните на завтра.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                else -> {
                    Text(
                        text = "Свободный день",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Добавьте уроки на любой день недели и включите напоминания перед началом.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekDaySelectorStrip(
    selectedDay: Int,
    todayIsoDay: Int,
    weekDates: Map<Int, Int>,
    lessonCountsByDay: Map<Int, Int>,
    onSelectDay: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        (1..7).forEach { day ->
            val isSelected = day == selectedDay
            val isToday = day == todayIsoDay
            val count = lessonCountsByDay[day] ?: 0

            val containerColor = when {
                isSelected -> MaterialTheme.colorScheme.primary
                isToday -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surface
            }
            val textColor = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary
                isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectDay(day) }
                    .testTag("day_tab_$day"),
                color = containerColor,
                shape = RoundedCornerShape(16.dp),
                border = if (!isSelected) {
                    BorderStroke(
                        1.dp,
                        if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                } else null
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = dayOfWeekShortRu(day),
                        style = MaterialTheme.typography.labelMedium,
                        color = textColor.copy(alpha = if (isSelected) 0.92f else 0.72f)
                    )
                    Text(
                        text = (weekDates[day] ?: day).toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    count == 0 -> Color.Transparent
                                    isSelected -> Color.White
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun BreakDurationDivider(breakMinutes: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Coffee,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = "Перемена $breakMinutes мин",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LessonTimelineCard(
    index: Int,
    lesson: Lesson,
    preferences: UserPreferences,
    isDark: Boolean,
    isCurrent: Boolean,
    isCompleted: Boolean,
    nowMinutes: Int,
    onClick: () -> Unit,
    onToggleNotification: () -> Unit
) {
    val colorOption = lesson.resolvedColorKey()
    val accentColor = if (isDark) colorOption.darkAccent else colorOption.lightAccent
    val badgeBg = if (isDark) colorOption.darkContainer else colorOption.lightContainer

    val effectiveStartLead = lesson.notifyMinutesBefore ?: preferences.defaultMinutesBefore
    val effectiveEndLead = lesson.notifyMinutesBeforeEnd ?: preferences.defaultMinutesBeforeEnd
    val startActive = preferences.notificationsEnabled && lesson.notifyEnabled
    val endActive = preferences.endNotificationsEnabled && lesson.notifyEndEnabled
    val reminderActive = startActive || endActive

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("lesson_card_${lesson.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.35f else 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (isCurrent) 1.5.dp else 1.dp,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left color pill + time column
            Column(
                modifier = Modifier.width(62.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = index.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatMinutes(lesson.startMinutes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = formatMinutes(lesson.endMinutes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Vertical accent indicator
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(accentColor.copy(alpha = if (isCompleted) 0.45f else 1f))
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Middle content
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = lesson.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(
                            alpha = if (isCompleted) 0.65f else 1f
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    AnimatedVisibility(
                        visible = isCurrent,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            val leftMin = (lesson.endMinutes - nowMinutes).coerceAtLeast(1)
                            Text(
                                text = "Сейчас • ${leftMin}м",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (lesson.room.isNotBlank() || lesson.teacher.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (lesson.room.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MeetingRoom,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = lesson.room,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (lesson.teacher.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = lesson.teacher,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (lesson.note.isNotBlank()) {
                    Text(
                        text = lesson.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Quick notification toggle
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(
                    onClick = onToggleNotification,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("toggle_notify_${lesson.id}")
                ) {
                    Icon(
                        imageVector = if (reminderActive) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Rounded.NotificationsOff
                        },
                        contentDescription = if (reminderActive) {
                            "Отключить напоминание для урока"
                        } else {
                            "Включить напоминание для урока"
                        },
                        tint = if (reminderActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        }
                    )
                }
                if (reminderActive) {
                    val badgeText = buildList {
                        if (startActive) add(if (effectiveStartLead == 0) "нач" else "-${effectiveStartLead}м")
                        if (endActive) add(if (effectiveEndLead == 0) "кон" else "к-${effectiveEndLead}м")
                    }.joinToString("·")
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyDayCard(
    hasAnyLessonsInWeek: Boolean,
    selectedDayOfWeek: Int,
    onAddLessonClick: () -> Unit,
    onSeedSampleSchedule: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.empty_schedule_art_1796727174969),
                contentDescription = "Пустое расписание",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(18.dp))
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "На ${dayOfWeekFullRu(selectedDayOfWeek).lowercase()} пока пусто",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Добавьте уроки с временем начала, кабинетом и напоминаниями — они сразу появятся и в виджете.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onAddLessonClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("empty_add_lesson_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Добавить урок")
            }

            if (!hasAnyLessonsInWeek) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onSeedSampleSchedule,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("seed_sample_schedule_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Заполнить пример расписания")
                }
            }
        }
    }
}

private fun computeCurrentWeekDayNumbers(todayIsoDay: Int): Map<Int, Int> {
    val result = mutableMapOf<Int, Int>()
    for (day in 1..7) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, day - todayIsoDay)
        result[day] = cal.get(Calendar.DAY_OF_MONTH)
    }
    return result
}
