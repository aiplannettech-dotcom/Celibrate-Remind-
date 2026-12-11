package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.date.ReminderDateCalculator
import com.example.domain.model.ThemeMode
import com.example.domain.model.WeekStartDay
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import com.example.ui.components.CategoryIconMapper
import com.example.ui.components.NewCategoryDialog
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  uiState: MainUiState,
  onThemeChange: (ThemeMode) -> Unit,
  onFirstDayOfWeekChange: (WeekStartDay) -> Unit,
  onSoundChange: (Boolean) -> Unit,
  onVibrationChange: (Boolean) -> Unit,
  onUpdateDefaultPrefs: (
    hour: Int?,
    minute: Int?,
    onDay: Boolean?,
    oneDay: Boolean?,
    threeDays: Boolean?,
    sevenDays: Boolean?,
  ) -> Unit,
  onCreateCategory: (String, String, Long, Boolean, Boolean) -> Unit,
  onDeleteCustomCategory: (Long) -> Unit,
  onToggleDemoMode: (Boolean) -> Unit,
  onClearAllReminders: () -> Unit,
  onExportBackup: suspend () -> String,
  onRestoreBackup: suspend (String) -> Result<Int>,
  onSendTestNotification: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val prefs = uiState.preferences

  var showDefaultTimePicker by remember { mutableStateOf(false) }
  var showNewCategoryDialog by remember { mutableStateOf(false) }
  var showClearConfirm by remember { mutableStateOf(false) }
  var showPrivacyDialog by remember { mutableStateOf(false) }
  var showAboutDialog by remember { mutableStateOf(false) }

  val hasNotificationPermission = NotificationHelper.hasNotificationPermission(context)
  val canScheduleExact = ReminderScheduler.canScheduleExactAlarms(context)

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        runCatching {
          val json = onExportBackup()
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
          }
        }.onSuccess {
          onShowMessage("Backup exported successfully")
        }.onFailure {
          onShowMessage("Could not export backup: ${it.localizedMessage}")
        }
      }
    }
  }

  val restoreLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        runCatching {
          val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("Empty file")
          onRestoreBackup(json).getOrThrow()
        }.onSuccess { count ->
          onShowMessage("Restored $count reminder${if (count == 1) "" else "s"}")
        }.onFailure {
          onShowMessage("Restore failed: invalid backup file")
        }
      }
    }
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Appearance / Theme
      item {
        SettingsCard(
          title = "Appearance",
          icon = Icons.Rounded.Palette,
        ) {
          Text("App Theme", style = MaterialTheme.typography.bodyMedium)
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { index, mode ->
              SegmentedButton(
                selected = prefs.themeMode == mode,
                onClick = { onThemeChange(mode) },
                shape = SegmentedButtonDefaults.itemShape(
                  index = index,
                  count = ThemeMode.entries.size,
                ),
                modifier = Modifier.testTag("theme_${mode.name.lowercase()}"),
              ) {
                Text(mode.label, maxLines = 1)
              }
            }
          }
        }
      }

      // Notification Settings
      item {
        SettingsCard(
          title = "Notifications & Reliability",
          icon = Icons.Rounded.NotificationsActive,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Notification Sound", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = prefs.soundEnabled, onCheckedChange = onSoundChange)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Vibration", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = prefs.vibrationEnabled, onCheckedChange = onVibrationChange)
          }

          HorizontalDivider()

          if (!hasNotificationPermission) {
            FilledTonalButton(
              onClick = onRequestNotificationPermission,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Grant Notification Permission")
            }
          }

          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canScheduleExact) {
            OutlinedButton(
              onClick = {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                runCatching { context.startActivity(intent) }
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Allow Exact Alarms in System Settings")
            }
          }

          OutlinedButton(
            onClick = onSendTestNotification,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("settings_test_notification_button"),
          ) {
            Text("Send Test Notification")
          }
        }
      }

      // Default Reminder Preferences
      item {
        SettingsCard(
          title = "Default Reminder Preferences",
          icon = Icons.Rounded.Schedule,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Default Alert Time", style = MaterialTheme.typography.bodyLarge)
            OutlinedButton(onClick = { showDefaultTimePicker = true }) {
              Text(ReminderDateCalculator.formatTime(prefs.defaultNotifyHour, prefs.defaultNotifyMinute))
            }
          }

          Text("Default Advance Alerts", style = MaterialTheme.typography.bodyMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(
              selected = prefs.defaultNotifyOnDay,
              onClick = { onUpdateDefaultPrefs(null, null, !prefs.defaultNotifyOnDay, null, null, null) },
              label = { Text("On day") },
            )
            FilterChip(
              selected = prefs.defaultNotifyOneDayBefore,
              onClick = { onUpdateDefaultPrefs(null, null, null, !prefs.defaultNotifyOneDayBefore, null, null) },
              label = { Text("1 day before") },
            )
            FilterChip(
              selected = prefs.defaultNotifyThreeDaysBefore,
              onClick = { onUpdateDefaultPrefs(null, null, null, null, !prefs.defaultNotifyThreeDaysBefore, null) },
              label = { Text("3 days before") },
            )
            FilterChip(
              selected = prefs.defaultNotifySevenDaysBefore,
              onClick = { onUpdateDefaultPrefs(null, null, null, null, null, !prefs.defaultNotifySevenDaysBefore) },
              label = { Text("7 days before") },
            )
          }
        }
      }

      // Calendar First Day of Week
      item {
        SettingsCard(
          title = "Calendar Preferences",
          icon = Icons.Rounded.CalendarMonth,
        ) {
          Text("First Day of the Week", style = MaterialTheme.typography.bodyMedium)
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            WeekStartDay.entries.forEachIndexed { index, day ->
              SegmentedButton(
                selected = prefs.firstDayOfWeek == day,
                onClick = { onFirstDayOfWeekChange(day) },
                shape = SegmentedButtonDefaults.itemShape(
                  index = index,
                  count = WeekStartDay.entries.size,
                ),
              ) {
                Text(day.label)
              }
            }
          }
        }
      }

      // Custom Categories Management
      item {
        val customCategories = uiState.categories.filter { !it.isBuiltIn }
        SettingsCard(
          title = "Custom Categories",
          icon = Icons.Rounded.AutoAwesome,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${uiState.categories.size} total categories (${customCategories.size} custom)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { showNewCategoryDialog = true }) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Create")
            }
          }

          if (customCategories.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              customCategories.forEach { cat ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = CategoryIconMapper.iconForKey(cat.iconKey),
                      contentDescription = null,
                      tint = CategoryIconMapper.colorForHex(cat.colorHex),
                      modifier = Modifier.size(18.dp),
                    )
                    Text(cat.name, style = MaterialTheme.typography.bodyMedium)
                  }
                  IconButton(onClick = { onDeleteCustomCategory(cat.id) }) {
                    Icon(
                      Icons.Rounded.DeleteOutline,
                      contentDescription = "Delete custom category",
                      tint = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Backup & Restore + Demo Mode
      item {
        SettingsCard(
          title = "Data, Backup & Demo Mode",
          icon = Icons.Rounded.Backup,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Demo Mode", style = MaterialTheme.typography.bodyLarge)
              Text(
                text = "Load sample birthdays, anniversaries, bills, and medicines",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = prefs.demoModeEnabled,
              onCheckedChange = onToggleDemoMode,
              modifier = Modifier.testTag("demo_mode_switch"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            FilledTonalButton(
              onClick = { exportLauncher.launch("celebrate_remind_backup.json") },
              modifier = Modifier
                .weight(1f)
                .testTag("export_backup_button"),
            ) {
              Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Backup")
            }
            OutlinedButton(
              onClick = { restoreLauncher.launch(arrayOf("application/json", "text/*")) },
              modifier = Modifier
                .weight(1f)
                .testTag("restore_backup_button"),
            ) {
              Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Restore")
            }
          }

          TextButton(
            onClick = { showClearConfirm = true },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Clear All Reminders")
          }
        }
      }

      // Privacy Policy & About
      item {
        SettingsCard(
          title = "Legal & App Info",
          icon = Icons.Rounded.Info,
        ) {
          OutlinedButton(
            onClick = { showPrivacyDialog = true },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Privacy Policy")
          }
          OutlinedButton(
            onClick = { showAboutDialog = true },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("About Celebrate & Remind")
          }
        }
      }
    }
  }

  if (showDefaultTimePicker) {
    val timeState = rememberTimePickerState(
      initialHour = prefs.defaultNotifyHour,
      initialMinute = prefs.defaultNotifyMinute,
    )
    AlertDialog(
      onDismissRequest = { showDefaultTimePicker = false },
      title = { Text("Default Alert Time") },
      text = { TimePicker(state = timeState) },
      confirmButton = {
        TextButton(
          onClick = {
            onUpdateDefaultPrefs(timeState.hour, timeState.minute, null, null, null, null)
            showDefaultTimePicker = false
          },
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDefaultTimePicker = false }) {
          Text("Cancel")
        }
      },
    )
  }

  if (showNewCategoryDialog) {
    NewCategoryDialog(
      onDismiss = { showNewCategoryDialog = false },
      onCreate = { name, iconKey, colorHex, isBirthday, isAnniversary ->
        onCreateCategory(name, iconKey, colorHex, isBirthday, isAnniversary)
        showNewCategoryDialog = false
      },
    )
  }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      title = { Text("Clear All Reminders") },
      text = { Text("This removes all saved reminders, photos, and scheduled alarms from this device. Custom categories will remain.") },
      confirmButton = {
        Button(
          onClick = {
            onClearAllReminders()
            showClearConfirm = false
            onShowMessage("All reminders cleared")
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Clear All")
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) {
          Text("Cancel")
        }
      },
    )
  }

  if (showPrivacyDialog) {
    AlertDialog(
      onDismissRequest = { showPrivacyDialog = false },
      title = { Text("Privacy Policy") },
      text = {
        Text(
          "Celebrate & Remind stores all reminders, custom categories, profile photos, and preferences locally on your device. No account is required and no personal data is uploaded or shared with third-party servers. Optional JSON backups are exported only to locations you explicitly choose."
        )
      },
      confirmButton = {
        TextButton(onClick = { showPrivacyDialog = false }) {
          Text("Close")
        }
      },
    )
  }

  if (showAboutDialog) {
    AlertDialog(
      onDismissRequest = { showAboutDialog = false },
      title = { Text("About Celebrate & Remind") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Version 1.0", style = MaterialTheme.typography.titleSmall)
          Text(
            "An all-in-one celebration and personal reminder tracker designed for birthdays, anniversaries, special occasions, bills, medicines, and daily tasks.",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { showAboutDialog = false }) {
          Text("Done")
        }
      },
    )
  }
}

@Composable
private fun SettingsCard(
  title: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(text = title, style = MaterialTheme.typography.titleMedium)
      }
      content()
    }
  }
}
