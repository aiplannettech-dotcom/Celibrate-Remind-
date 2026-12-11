package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ReminderCategoryEntity
import com.example.domain.date.ReminderDateCalculator
import com.example.domain.model.ReminderDisplayItem
import com.example.domain.model.ReminderPriority
import com.example.domain.model.RepeatFrequency
import com.example.ui.theme.CelebrationPink
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.SkyBlueAccent
import com.example.ui.theme.SoftOrangeAccent
import java.io.File

@Composable
fun ProfileOrCategoryAvatar(
  photoPath: String?,
  category: ReminderCategoryEntity?,
  size: Dp = 48.dp,
  modifier: Modifier = Modifier,
) {
  val accentColor = CategoryIconMapper.colorForHex(category?.colorHex)
  val icon = CategoryIconMapper.iconForKey(category?.iconKey)
  val hasPhoto = !photoPath.isNullOrBlank() && File(photoPath).exists()

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(accentColor.copy(alpha = 0.14f))
      .border(1.5.dp, accentColor.copy(alpha = 0.35f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    if (hasPhoto) {
      AsyncImage(
        model = File(photoPath!!),
        contentDescription = "Reminder profile photo",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Icon(
        imageVector = icon,
        contentDescription = category?.name ?: "Reminder category",
        tint = accentColor,
        modifier = Modifier.size(size * 0.52f),
      )
    }
  }
}

@Composable
fun CountdownBadge(
  daysRemaining: Int,
  isCompleted: Boolean,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val label = ReminderDateCalculator.formatCountdownBadge(daysRemaining, isCompleted)
  val bg = when {
    isCompleted -> MaterialTheme.colorScheme.surfaceVariant
    daysRemaining == 0 -> CelebrationPink.copy(alpha = 0.16f)
    daysRemaining in 1..3 -> SoftOrangeAccent.copy(alpha = 0.16f)
    else -> accentColor.copy(alpha = 0.14f)
  }
  val fg = when {
    isCompleted -> MaterialTheme.colorScheme.onSurfaceVariant
    daysRemaining == 0 -> CelebrationPink
    daysRemaining in 1..3 -> SoftOrangeAccent
    else -> accentColor
  }

  Surface(
    color = bg,
    shape = RoundedCornerShape(50),
    modifier = modifier,
  ) {
    Text(
      text = label,
      color = fg,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    )
  }
}

@Composable
fun PriorityDot(priority: ReminderPriority) {
  val color = when (priority) {
    ReminderPriority.HIGH -> CelebrationPink
    ReminderPriority.MEDIUM -> SoftOrangeAccent
    ReminderPriority.LOW -> SkyBlueAccent
  }
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(color),
    )
    Text(
      text = priority.label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
fun ReminderListCard(
  item: ReminderDisplayItem,
  onClick: () -> Unit,
  onToggleNotifications: (Boolean) -> Unit,
  onToggleCompleted: (Boolean) -> Unit,
  onDelete: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val r = item.reminder
  val category = item.category
  val accentColor = CategoryIconMapper.colorForHex(category?.colorHex)
  val milestoneText = when {
    item.turningAge != null && item.turningAge > 0 -> "Turning ${item.turningAge}"
    item.yearsCompleted != null && item.yearsCompleted > 0 ->
      "${ReminderDateCalculator.ordinalSuffix(item.yearsCompleted)} anniversary"
    else -> null
  }

  ElevatedCard(
    onClick = onClick,
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.elevatedCardColors(
      containerColor = MaterialTheme.colorScheme.surface,
    ),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag("reminder_card_${r.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .width(4.dp)
          .height(54.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(if (r.isCompleted) MaterialTheme.colorScheme.outline else accentColor),
      )

      Spacer(modifier = Modifier.width(12.dp))

      ProfileOrCategoryAvatar(
        photoPath = r.photoPath,
        category = category,
        size = 48.dp,
      )

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = r.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (r.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
            modifier = Modifier.weight(1f, fill = false),
          )
        }

        val subtitleParts = buildList {
          r.personName?.takeIf { it.isNotBlank() }?.let { add(it) }
          category?.name?.let { add(it) }
        }
        if (subtitleParts.isNotEmpty()) {
          Text(
            text = subtitleParts.joinToString(" • "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = ReminderDateCalculator.formatShortDate(item.nextOccurrence),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          if (milestoneText != null) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = milestoneText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
          if (r.repeatFrequency != RepeatFrequency.NONE) {
            Icon(
              imageVector = Icons.Rounded.Repeat,
              contentDescription = "Recurring",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        CountdownBadge(
          daysRemaining = item.daysRemaining,
          isCompleted = r.isCompleted,
          accentColor = accentColor,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { onToggleNotifications(!r.notificationsEnabled) },
            modifier = Modifier.size(48.dp),
          ) {
            Icon(
              imageVector = if (r.notificationsEnabled) {
                Icons.Rounded.NotificationsActive
              } else {
                Icons.Rounded.NotificationsOff
              },
              contentDescription = if (r.notificationsEnabled) "Mute notifications" else "Enable notifications",
              tint = if (r.notificationsEnabled) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
              },
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = { onToggleCompleted(!r.isCompleted) },
            modifier = Modifier.size(48.dp),
          ) {
            Icon(
              imageVector = if (r.isCompleted) {
                Icons.Rounded.CheckCircle
              } else {
                Icons.Rounded.RadioButtonUnchecked
              },
              contentDescription = if (r.isCompleted) "Mark upcoming" else "Mark completed",
              tint = if (r.isCompleted) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }

          if (onDelete != null) {
            IconButton(
              onClick = onDelete,
              modifier = Modifier.size(48.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete reminder",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun CountdownCarouselCard(
  item: ReminderDisplayItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accentColor = CategoryIconMapper.colorForHex(item.category?.colorHex)
  val milestone = when {
    item.turningAge != null && item.turningAge > 0 -> "Turning ${item.turningAge}"
    item.yearsCompleted != null && item.yearsCompleted > 0 ->
      "${ReminderDateCalculator.ordinalSuffix(item.yearsCompleted)} yr"
    else -> item.category?.name?.substringBefore(" Reminder") ?: "Event"
  }

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
    tonalElevation = 2.dp,
    modifier = modifier.width(172.dp),
  ) {
    Box(
      modifier = Modifier
        .background(
          Brush.verticalGradient(
            listOf(
              accentColor.copy(alpha = 0.14f),
              MaterialTheme.colorScheme.surface,
            )
          )
        )
        .padding(14.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ProfileOrCategoryAvatar(
            photoPath = item.reminder.photoPath,
            category = item.category,
            size = 38.dp,
          )
          Surface(
            color = accentColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = milestone,
              style = MaterialTheme.typography.labelSmall,
              color = accentColor,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }

        Column {
          Text(
            text = if (item.daysRemaining == 0) "TODAY" else "${item.daysRemaining}",
            style = MaterialTheme.typography.displayMedium,
            color = if (item.daysRemaining == 0) CelebrationPink else accentColor,
          )
          if (item.daysRemaining > 0) {
            Text(
              text = if (item.daysRemaining == 1) "day left" else "days left",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Text(
          text = item.reminder.title,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = ReminderDateCalculator.formatShortDate(item.nextOccurrence),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun EmptyRemindersState(
  title: String,
  subtitle: String,
  onAddClick: () -> Unit,
  onLoadDemoClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_empty_reminders),
        contentDescription = "No reminders yet",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(width = 210.dp, height = 156.dp)
          .clip(RoundedCornerShape(18.dp)),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(top = 4.dp),
      ) {
        Button(
          onClick = onAddClick,
          modifier = Modifier.testTag("empty_add_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Add Reminder")
        }
        if (onLoadDemoClick != null) {
          OutlinedButton(
            onClick = onLoadDemoClick,
            modifier = Modifier.testTag("empty_demo_button"),
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Try Demo Mode")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewCategoryDialog(
  onDismiss: () -> Unit,
  onCreate: (name: String, iconKey: String, colorHex: Long, isBirthday: Boolean, isAnniversary: Boolean) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var selectedIconKey by remember { mutableStateOf("bookmark") }
  var selectedColorHex by remember { mutableLongStateOf(CategoryIconMapper.customColorChoices.first()) }
  var isAnnualCelebration by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Custom Category") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            errorText = null
          },
          label = { Text("Category Name") },
          placeholder = { Text("e.g., Pet Care, Travel") },
          singleLine = true,
          isError = errorText != null,
          supportingText = errorText?.let { { Text(it) } },
          modifier = Modifier.fillMaxWidth(),
        )

        Text("Choose Icon", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CategoryIconMapper.customIconChoices.take(12).forEach { choice ->
            val selected = choice.key == selectedIconKey
            Surface(
              onClick = { selectedIconKey = choice.key },
              shape = CircleShape,
              color = if (selected) Color(selectedColorHex).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
              border = if (selected) BorderStroke(2.dp, Color(selectedColorHex)) else null,
              modifier = Modifier.size(40.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = choice.icon,
                  contentDescription = choice.label,
                  tint = if (selected) Color(selectedColorHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }

        Text("Choose Color", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CategoryIconMapper.customColorChoices.forEach { hex ->
            val selected = hex == selectedColorHex
            Box(
              modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color(hex))
                .clickable { selectedColorHex = hex },
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "Selected color",
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Annual celebration", style = MaterialTheme.typography.bodyMedium)
            Text(
              "Track years completed & auto-repeat yearly",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = isAnnualCelebration,
            onCheckedChange = { isAnnualCelebration = it },
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.trim().isEmpty()) {
            errorText = "Please enter a category name"
          } else {
            onCreate(name.trim(), selectedIconKey, selectedColorHex, false, isAnnualCelebration)
          }
        },
      ) {
        Text("Create")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}
