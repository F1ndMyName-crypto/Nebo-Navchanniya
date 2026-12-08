package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.UserPreferences
import com.example.notifications.LessonAlarmScheduler
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderKind
import com.example.ui.components.LeadTimeChipSelector

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationsSettingsScreen(
    preferences: UserPreferences,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
    onShowFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var canExactAlarms by remember {
        mutableStateOf(LessonAlarmScheduler.canScheduleExactAlarms(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            LessonAlarmScheduler.rescheduleAll(context)
            onShowFeedback("Разрешение на уведомления получено")
        } else {
            onShowFeedback("Разрешение на уведомления отклонено")
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "notif_header") {
                Column {
                    Text(
                        text = "Уведомления",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Настройте push-сообщения о начале и окончании каждого занятия с любым временем",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                item(key = "permission_banner") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Нужно разрешение на уведомления",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Разрешите приложению показывать push-уведомления о начале и окончании уроков.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            Button(
                                onClick = {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("grant_notifications_permission_button")
                            ) {
                                Text("Разрешить уведомления")
                            }
                        }
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canExactAlarms) {
                item(key = "exact_alarm_banner") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AlarmOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Точные будильники звонков",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "Чтобы push-уведомления приходили секунда в секунду, разрешите точные будильники в настройках системы.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                    context.startActivity(intent)
                                    canExactAlarms = LessonAlarmScheduler.canScheduleExactAlarms(context)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("grant_exact_alarm_button")
                            ) {
                                Text("Открыть настройки точности")
                            }
                        }
                    }
                }
            }

            // Start of lesson push card
            item(key = "start_notifications_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingSwitchRow(
                            icon = Icons.Rounded.PlayCircle,
                            title = "Начало урока",
                            subtitle = if (preferences.notificationsEnabled) {
                                if (preferences.defaultMinutesBefore == 0) {
                                    "Push приходит точно в момент начала"
                                } else {
                                    "Push приходит за ${preferences.defaultMinutesBefore} мин до начала"
                                }
                            } else {
                                "Push о начале отключены"
                            },
                            checked = preferences.notificationsEnabled,
                            testTag = "master_notifications_switch",
                            onCheckedChange = { enabled ->
                                onUpdatePreferences { it.copy(notificationsEnabled = enabled) }
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )

                        if (preferences.notificationsEnabled) {
                            LeadTimeChipSelector(
                                selectedMinutes = preferences.defaultMinutesBefore,
                                presets = listOf(0, 1, 5, 10, 15, 30),
                                zeroLabel = "В начале",
                                customDialogTitle = "Push до начала урока",
                                testTagPrefix = "lead_time_chip",
                                onSelectMinutes = { mins ->
                                    if (mins != null) {
                                        onUpdatePreferences { it.copy(defaultMinutesBefore = mins) }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // End / finish of lesson push card
            item(key = "end_notifications_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingSwitchRow(
                            icon = Icons.Rounded.Alarm,
                            title = "Окончание урока",
                            subtitle = if (preferences.endNotificationsEnabled) {
                                if (preferences.defaultMinutesBeforeEnd == 0) {
                                    "Push приходит точно в момент окончания"
                                } else {
                                    "Push приходит за ${preferences.defaultMinutesBeforeEnd} мин до конца"
                                }
                            } else {
                                "Push об окончании отключены"
                            },
                            checked = preferences.endNotificationsEnabled,
                            testTag = "end_notifications_switch",
                            onCheckedChange = { enabled ->
                                onUpdatePreferences { it.copy(endNotificationsEnabled = enabled) }
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )

                        if (preferences.endNotificationsEnabled) {
                            LeadTimeChipSelector(
                                selectedMinutes = preferences.defaultMinutesBeforeEnd,
                                presets = listOf(0, 1, 3, 5, 10, 15),
                                zeroLabel = "В конце",
                                customDialogTitle = "Push до конца урока",
                                testTagPrefix = "end_lead_time_chip",
                                onSelectMinutes = { mins ->
                                    if (mins != null) {
                                        onUpdatePreferences { it.copy(defaultMinutesBeforeEnd = mins) }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            item(key = "behavior_toggles") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingSwitchRow(
                            icon = Icons.Rounded.VolumeUp,
                            title = "Звук уведомления",
                            subtitle = "Воспроизводить звуковой сигнал",
                            checked = preferences.soundEnabled,
                            testTag = "sound_notifications_switch",
                            onCheckedChange = { enabled ->
                                onUpdatePreferences { it.copy(soundEnabled = enabled) }
                            }
                        )

                        SettingSwitchRow(
                            icon = Icons.Rounded.Vibration,
                            title = "Вибрация",
                            subtitle = "Вибросигнал вместе с уведомлением",
                            checked = preferences.vibrationEnabled,
                            testTag = "vibration_notifications_switch",
                            onCheckedChange = { enabled ->
                                onUpdatePreferences { it.copy(vibrationEnabled = enabled) }
                            }
                        )

                        SettingSwitchRow(
                            icon = Icons.Rounded.Weekend,
                            title = "Уведомления в выходные",
                            subtitle = "Напоминать о занятиях в субботу и воскресенье",
                            checked = preferences.weekendNotifications,
                            testTag = "weekend_notifications_switch",
                            onCheckedChange = { enabled ->
                                onUpdatePreferences { it.copy(weekendNotifications = enabled) }
                            }
                        )
                    }
                }
            }

            item(key = "duration_defaults") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Стандартная длительность урока",
                            style = MaterialTheme.typography.titleMedium
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(40, 45, 60, 80, 90).forEach { mins ->
                                FilterChip(
                                    selected = preferences.defaultLessonDuration == mins,
                                    onClick = {
                                        onUpdatePreferences { it.copy(defaultLessonDuration = mins) }
                                    },
                                    label = { Text("$mins мин") },
                                    shape = RoundedCornerShape(999.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "test_notification") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val sent = NotificationHelper.showTestNotification(context, ReminderKind.START)
                                onShowFeedback(
                                    if (sent) "Тестовое push-уведомление о начале отправлено"
                                    else "Не удалось показать уведомление"
                                )
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("send_test_start_notification_button")
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Тест начала")
                    }

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val sent = NotificationHelper.showTestNotification(context, ReminderKind.END)
                                onShowFeedback(
                                    if (sent) "Тестовое push-уведомление об окончании отправлено"
                                    else "Не удалось показать уведомление"
                                )
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("send_test_end_notification_button")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Тест конца")
                    }
                }
                Spacer(modifier = Modifier.height(76.dp))
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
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
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
