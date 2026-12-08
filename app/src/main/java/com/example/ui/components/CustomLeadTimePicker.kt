package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeadTimeChipSelector(
    selectedMinutes: Int?,
    presets: List<Int>,
    zeroLabel: String,
    customDialogTitle: String,
    defaultFallbackMinutes: Int? = null,
    testTagPrefix: String,
    onSelectMinutes: (Int?) -> Unit
) {
    var showCustomDialog by remember { mutableStateOf(false) }

    val isCustomSelected = selectedMinutes != null && selectedMinutes !in presets

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (defaultFallbackMinutes != null) {
            FilterChip(
                selected = selectedMinutes == null,
                onClick = { onSelectMinutes(null) },
                label = {
                    val text = if (defaultFallbackMinutes == 0) {
                        "По умолчанию (0 мин)"
                    } else {
                        "По умолчанию ($defaultFallbackMinutes мин)"
                    }
                    Text(text)
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("${testTagPrefix}_default")
            )
        }

        presets.forEach { mins ->
            FilterChip(
                selected = selectedMinutes == mins,
                onClick = { onSelectMinutes(mins) },
                label = {
                    Text(if (mins == 0) zeroLabel else "За $mins мин")
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("${testTagPrefix}_$mins")
            )
        }

        FilterChip(
            selected = isCustomSelected,
            onClick = { showCustomDialog = true },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null
                )
            },
            label = {
                Text(
                    if (isCustomSelected) "За $selectedMinutes мин" else "Своё время"
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.testTag("${testTagPrefix}_custom")
        )
    }

    if (showCustomDialog) {
        CustomMinutesDialog(
            title = customDialogTitle,
            initialMinutes = selectedMinutes ?: defaultFallbackMinutes ?: 5,
            zeroHint = zeroLabel,
            onDismiss = { showCustomDialog = false },
            onConfirm = { value ->
                onSelectMinutes(value.coerceIn(0, 120))
                showCustomDialog = false
            }
        )
    }
}

@Composable
private fun CustomMinutesDialog(
    title: String,
    initialMinutes: Int,
    zeroHint: String,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var textValue by remember(initialMinutes) {
        mutableStateOf(initialMinutes.coerceIn(0, 120).toString())
    }
    val parsed = textValue.toIntOrNull()?.coerceIn(0, 120) ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Укажите время в минутах (от 0 до 120). 0 — $zeroHint.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            val next = (parsed - 1).coerceIn(0, 120)
                            textValue = next.toString()
                        },
                        modifier = Modifier.testTag("custom_minutes_minus")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Уменьшить на 1 минуту")
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    OutlinedTextField(
                        value = textValue,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            val num = digits.toIntOrNull()
                            textValue = if (num != null && num > 120) "120" else digits
                        },
                        label = { Text("Минуты") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .width(110.dp)
                            .testTag("custom_minutes_input")
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    FilledTonalIconButton(
                        onClick = {
                            val next = (parsed + 1).coerceIn(0, 120)
                            textValue = next.toString()
                        },
                        modifier = Modifier.testTag("custom_minutes_plus")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Увеличить на 1 минуту")
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (parsed == 0) "Сработает точно по расписанию (0 мин)"
                    else "Push придёт за $parsed мин",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(parsed) },
                modifier = Modifier.testTag("custom_minutes_confirm")
            ) {
                Text("Применить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
