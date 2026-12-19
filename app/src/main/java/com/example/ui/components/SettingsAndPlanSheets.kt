package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppPreferences
import com.example.data.UserProfile
import com.example.data.WellnessCatalog
import com.example.data.formatFriendlyDate
import com.example.notifications.ReminderManager
import com.example.ui.theme.ThemeMode
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuitPlanEditorSheet(
    profile: UserProfile?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        quitDateMillis: Long,
        dailyGoalCigs: Long,
        baselineCigsPerDay: Long,
        pricePerPack: Double,
        cigsPerPack: Long,
        currencyCode: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var quitDateMillis by remember { mutableLongStateOf(profile?.quitDateMillis ?: System.currentTimeMillis()) }
    var dailyGoalText by remember { mutableStateOf((profile?.dailyGoalCigs ?: 0L).toString()) }
    var baselineText by remember { mutableStateOf((profile?.baselineCigsPerDay ?: 15L).toString()) }
    var priceText by remember { mutableStateOf(String.format(Locale.US, "%.2f", profile?.pricePerPack ?: 10.0)) }
    var packSizeText by remember { mutableStateOf((profile?.cigsPerPack ?: 20L).toString()) }
    var currency by remember { mutableStateOf(profile?.currencyCode ?: "USD") }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = quitDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { quitDateMillis = it }
                        showDatePicker = false
                    }
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(state = state)
        }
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
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Edit quit plan", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
                }
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Quit date: ${formatFriendlyDate(quitDateMillis)}")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = dailyGoalText,
                    onValueChange = { dailyGoalText = it.filter(Char::isDigit) },
                    label = { Text("Daily goal (cigs)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = baselineText,
                    onValueChange = { baselineText = it.filter(Char::isDigit) },
                    label = { Text("Usual / day before") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price per pack") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = packSizeText,
                    onValueChange = { packSizeText = it.filter(Char::isDigit) },
                    label = { Text("Cigs per pack") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Currency", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WellnessCatalog.currencies.forEach { code ->
                    FilterChip(
                        selected = currency == code,
                        onClick = { currency = code },
                        label = { Text(code) }
                    )
                }
            }

            Button(
                onClick = {
                    onSave(
                        quitDateMillis,
                        dailyGoalText.toLongOrNull()?.coerceIn(0L, 200L) ?: 0L,
                        baselineText.toLongOrNull()?.coerceIn(1L, 200L) ?: 15L,
                        priceText.toDoubleOrNull()?.coerceIn(0.01, 500.0) ?: 10.0,
                        packSizeText.toLongOrNull()?.coerceIn(1L, 100L) ?: 20L,
                        currency
                    )
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Text(if (isSaving) "Saving..." else stringResource(R.string.save))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    userEmail: String?,
    userName: String?,
    preferences: AppPreferences,
    onDismiss: () -> Unit,
    onThemeChanged: (ThemeMode) -> Unit,
    onReminderChanged: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onEditQuitPlan: () -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedHour by remember(preferences.reminderHour) { mutableIntStateOf(preferences.reminderHour) }
    var selectedMinute by remember(preferences.reminderMinute) { mutableIntStateOf(preferences.reminderMinute) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderManager.scheduleDailyReminder(context, selectedHour, selectedMinute)
            onReminderChanged(true, selectedHour, selectedMinute)
            onShowMessage("Daily reminders scheduled around ${String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute)}.")
        } else {
            onReminderChanged(false, selectedHour, selectedMinute)
            onShowMessage("Notifications permission denied. You can enable it in Android Settings.")
        }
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
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
                }
            }

            // Appearance / Dark Mode
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(ThemeMode.SYSTEM, "System", Icons.Rounded.SettingsBrightness),
                        Triple(ThemeMode.LIGHT, "Light", Icons.Rounded.LightMode),
                        Triple(ThemeMode.DARK, "Dark", Icons.Rounded.DarkMode)
                    ).forEach { (mode, label, icon) ->
                        FilterChip(
                            selected = preferences.themeMode == mode,
                            onClick = { onThemeChanged(mode) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Push Notifications
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily push reminders", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Gentle check-in and milestone celebrations",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.reminderEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ReminderManager.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    ReminderManager.scheduleDailyReminder(context, selectedHour, selectedMinute)
                                    onReminderChanged(true, selectedHour, selectedMinute)
                                    onShowMessage("Daily reminder enabled.")
                                }
                            } else {
                                ReminderManager.cancelDailyReminder(context)
                                onReminderChanged(false, selectedHour, selectedMinute)
                                onShowMessage("Daily reminders paused.")
                            }
                        }
                    )
                }

                Text("Reminder time", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(8 to 0, 9 to 0, 12 to 30, 17 to 0, 20 to 0).forEach { (h, m) ->
                        FilterChip(
                            selected = selectedHour == h && selectedMinute == m,
                            onClick = {
                                selectedHour = h
                                selectedMinute = m
                                if (preferences.reminderEnabled) {
                                    ReminderManager.scheduleDailyReminder(context, h, m)
                                    onReminderChanged(true, h, m)
                                }
                            },
                            label = { Text(String.format(Locale.US, "%02d:%02d", h, m)) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !ReminderManager.hasNotificationPermission(context)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            ReminderManager.sendDailyNotification(
                                context,
                                "Breathe deep—every smoke-free hour is a win you can feel."
                            )
                            onShowMessage("Test reminder sent!")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.notif_test_btn))
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onEditQuitPlan()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Edit quit date & daily goal")
            }

            // Account card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userName?.ifBlank { "ClearLeaf Member" } ?: "ClearLeaf Member",
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(onClick = onSignOut) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.sign_out))
                    }
                }
            }
        }
    }
}
