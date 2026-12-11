package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.date.ReminderDateCalculator
import com.example.domain.model.ReminderDisplayItem
import com.example.domain.model.SimpleDate
import com.example.ui.components.CategoryIconMapper
import com.example.ui.components.CountdownBadge
import com.example.ui.components.PriorityDot
import com.example.ui.components.ProfileOrCategoryAvatar
import com.example.ui.theme.CelebrationPink

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderDetailScreen(
  item: ReminderDisplayItem?,
  onBack: () -> Unit,
  onEdit: (Long) -> Unit,
  onDelete: (Long) -> Unit,
  onToggleNotifications: (Long, Boolean) -> Unit,
  onToggleCompleted: (Long, Boolean) -> Unit,
  onSendTestNotification: (Long) -> Unit,
) {
  var showDeleteConfirm by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Reminder Details") },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (item != null) {
            IconButton(
              onClick = { onEdit(item.reminder.id) },
              modifier = Modifier.testTag("detail_edit_button"),
            ) {
              Icon(Icons.Rounded.Edit, contentDescription = "Edit reminder")
            }
            IconButton(
              onClick = { showDeleteConfirm = true },
              modifier = Modifier.testTag("detail_delete_button"),
            ) {
              Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = "Delete reminder",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        },
      )
    },
  ) { innerPadding ->
    if (item == null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        Text("Reminder not found", style = MaterialTheme.typography.titleMedium)
      }
      return@Scaffold
    }

    val r = item.reminder
    val accentColor = CategoryIconMapper.colorForHex(item.category?.colorHex)
    val originalDate = SimpleDate(r.eventYear, r.eventMonth, r.eventDay)
    val milestoneBanner = when {
      item.turningAge != null && item.turningAge > 0 ->
        "Turning ${item.turningAge} on ${ReminderDateCalculator.formatShortDate(item.nextOccurrence)}"
      item.yearsCompleted != null && item.yearsCompleted > 0 ->
        "Celebrating ${ReminderDateCalculator.ordinalSuffix(item.yearsCompleted)} anniversary"
      else -> null
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Hero Header Card
        item {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = accentColor.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              ProfileOrCategoryAvatar(
                photoPath = r.photoPath,
                category = item.category,
                size = 84.dp,
              )
              Text(
                text = r.title,
                style = MaterialTheme.typography.headlineMedium,
              )
              r.personName?.takeIf { it.isNotBlank() }?.let { person ->
                Text(
                  text = person,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.surface,
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = item.category?.name ?: "Reminder",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  )
                }
                CountdownBadge(
                  daysRemaining = item.daysRemaining,
                  isCompleted = r.isCompleted,
                  accentColor = accentColor,
                )
                PriorityDot(priority = r.priority)
              }

              if (milestoneBanner != null) {
                Surface(
                  color = CelebrationPink.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Text(
                    text = milestoneBanner,
                    style = MaterialTheme.typography.labelLarge,
                    color = CelebrationPink,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                  )
                }
              }
            }
          }
        }

        // Schedule & Details Card
        item {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              DetailRow(
                icon = Icons.Rounded.CalendarMonth,
                label = "Next Occurrence",
                value = ReminderDateCalculator.formatFullDate(item.nextOccurrence),
              )
              if (r.hasKnownYear && originalDate != item.nextOccurrence) {
                DetailRow(
                  icon = Icons.Rounded.CalendarMonth,
                  label = "Original Date",
                  value = ReminderDateCalculator.formatFullDate(originalDate),
                )
              }
              if (r.eventHour != null && r.eventMinute != null) {
                DetailRow(
                  icon = Icons.Rounded.Schedule,
                  label = "Event Time",
                  value = ReminderDateCalculator.formatTime(r.eventHour, r.eventMinute),
                )
              }
              DetailRow(
                icon = Icons.Rounded.Repeat,
                label = "Repeat",
                value = r.repeatFrequency.label,
              )

              if (!r.description.isNullOrBlank()) {
                HorizontalDivider()
                Text("Notes", style = MaterialTheme.typography.labelLarge)
                Text(
                  text = r.description,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // Notification Settings Card
        item {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                    imageVector = if (r.notificationsEnabled) {
                      Icons.Rounded.NotificationsActive
                    } else {
                      Icons.Rounded.NotificationsPaused
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Text("Notifications", style = MaterialTheme.typography.titleMedium)
                }
                Switch(
                  checked = r.notificationsEnabled,
                  onCheckedChange = { onToggleNotifications(r.id, it) },
                )
              }

              val offsetsText = buildList {
                if (r.notifyOnDay) add("On event day")
                if (r.notifyOneDayBefore) add("1 day before")
                if (r.notifyThreeDaysBefore) add("3 days before")
                if (r.notifySevenDaysBefore) add("7 days before")
              }.ifEmpty { listOf("No lead-time alerts selected") }

              Text(
                text = "Alerts: ${offsetsText.joinToString(" • ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "Alert time: ${ReminderDateCalculator.formatTime(r.customNotifyHour, r.customNotifyMinute)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              OutlinedButton(
                onClick = { onSendTestNotification(r.id) },
                modifier = Modifier.testTag("detail_test_notification_button"),
              ) {
                Text("Preview Notification Now")
              }
            }
          }
        }

        // Action Buttons
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            FilledTonalButton(
              onClick = { onToggleCompleted(r.id, !r.isCompleted) },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (r.isCompleted) "Reopen" else "Mark Done")
            }
            Button(
              onClick = { onEdit(r.id) },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Edit")
            }
          }
          Spacer(Modifier.height(24.dp))
        }
      }
    }
  }

  if (showDeleteConfirm && item != null) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Delete Reminder") },
      text = { Text("Are you sure you want to delete \"${item.reminder.title}\"?") },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onDelete(item.reminder.id)
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun DetailRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(20.dp),
    )
    Column {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodyLarge,
      )
    }
  }
}
