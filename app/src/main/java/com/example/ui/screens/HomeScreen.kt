package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.date.ReminderDateCalculator
import com.example.domain.model.ReminderDisplayItem
import com.example.ui.components.CategoryIconMapper
import com.example.ui.components.CountdownCarouselCard
import com.example.ui.components.EmptyRemindersState
import com.example.ui.components.ProfileOrCategoryAvatar
import com.example.ui.components.ReminderListCard
import com.example.ui.theme.CelebrationPink
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.SkyBlueAccent
import com.example.ui.theme.SoftOrangeAccent
import com.example.ui.viewmodel.MainUiState

@Composable
fun HomeScreen(
  uiState: MainUiState,
  hasNotificationPermission: Boolean,
  onRequestNotificationPermission: () -> Unit,
  onQuickAddClick: () -> Unit,
  onReminderClick: (Long) -> Unit,
  onToggleNotifications: (Long, Boolean) -> Unit,
  onToggleCompleted: (Long, Boolean) -> Unit,
  onSeeAllReminders: () -> Unit,
  onOpenCalendar: () -> Unit,
  onEnableDemoMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeCount = uiState.allItems.count { !it.reminder.isCompleted }
  val todayCount = uiState.todayEvents.size
  val monthCount = uiState.thisMonthEvents.size

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 760.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // Hero Greeting Banner
      item {
        HeroDashboardCard(
          greeting = uiState.greeting,
          formattedDate = ReminderDateCalculator.formatFullDate(uiState.today),
          totalActive = activeCount,
          todayCount = todayCount,
          monthCount = monthCount,
          onQuickAddClick = onQuickAddClick,
          onCalendarClick = onOpenCalendar,
        )
      }

      // Notification Permission Prompt (Android 13+)
      if (!hasNotificationPermission) {
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Enable reminder alerts",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "Allow notifications so you never miss birthdays, bills, or medicines.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              FilledTonalButton(
                onClick = onRequestNotificationPermission,
                modifier = Modifier.testTag("enable_notifications_button"),
              ) {
                Text("Allow")
              }
            }
          }
        }
      }

      // Demo Mode Banner when active
      if (uiState.preferences.demoModeEnabled) {
        item {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "Demo Mode is active with sample celebrations.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // Empty State if no reminders exist
      if (!uiState.isLoading && uiState.allItems.isEmpty()) {
        item {
          EmptyRemindersState(
            title = "Celebrate every moment",
            subtitle = "Add birthdays, anniversaries, bills, medicines, and personal tasks to start smart countdowns and timely alerts.",
            onAddClick = onQuickAddClick,
            onLoadDemoClick = onEnableDemoMode,
          )
        }
      }

      // Today's Celebrations Spotlight
      if (uiState.todayEvents.isNotEmpty()) {
        item {
          SectionHeader(
            title = "Today's Celebrations & Events",
            icon = Icons.Rounded.Celebration,
            iconTint = CelebrationPink,
          )
        }
        items(uiState.todayEvents, key = { "today_${it.reminder.id}" }) { item ->
          TodaySpotlightCard(
            item = item,
            onClick = { onReminderClick(item.reminder.id) },
          )
        }
      }

      // Upcoming Countdowns Carousel
      if (uiState.upcomingCountdowns.isNotEmpty()) {
        item {
          SectionHeader(
            title = "Upcoming Countdowns",
            icon = Icons.Rounded.AutoAwesome,
            iconTint = MaterialTheme.colorScheme.primary,
            actionLabel = "See all",
            onActionClick = onSeeAllReminders,
          )
        }
        item {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(uiState.upcomingCountdowns, key = { "cd_${it.reminder.id}" }) { item ->
              CountdownCarouselCard(
                item = item,
                onClick = { onReminderClick(item.reminder.id) },
              )
            }
          }
        }
      }

      // Upcoming Birthdays
      if (uiState.upcomingBirthdays.isNotEmpty()) {
        item {
          SectionHeader(
            title = "Upcoming Birthdays",
            icon = Icons.Rounded.Cake,
            iconTint = CelebrationPink,
          )
        }
        items(uiState.upcomingBirthdays, key = { "bday_${it.reminder.id}" }) { item ->
          ReminderListCard(
            item = item,
            onClick = { onReminderClick(item.reminder.id) },
            onToggleNotifications = { onToggleNotifications(item.reminder.id, it) },
            onToggleCompleted = { onToggleCompleted(item.reminder.id, it) },
          )
        }
      }

      // Upcoming Anniversaries
      if (uiState.upcomingAnniversaries.isNotEmpty()) {
        item {
          SectionHeader(
            title = "Upcoming Anniversaries",
            icon = Icons.Rounded.Favorite,
            iconTint = SoftOrangeAccent,
          )
        }
        items(uiState.upcomingAnniversaries, key = { "anniv_${it.reminder.id}" }) { item ->
          ReminderListCard(
            item = item,
            onClick = { onReminderClick(item.reminder.id) },
            onToggleNotifications = { onToggleNotifications(item.reminder.id, it) },
            onToggleCompleted = { onToggleCompleted(item.reminder.id, it) },
          )
        }
      }

      // Events Happening This Month
      if (uiState.thisMonthEvents.isNotEmpty()) {
        item {
          SectionHeader(
            title = "Happening This Month",
            icon = Icons.Rounded.CalendarMonth,
            iconTint = SkyBlueAccent,
            actionLabel = "Calendar",
            onActionClick = onOpenCalendar,
          )
        }
        items(uiState.thisMonthEvents.take(5), key = { "month_${it.reminder.id}" }) { item ->
          ReminderListCard(
            item = item,
            onClick = { onReminderClick(item.reminder.id) },
            onToggleNotifications = { onToggleNotifications(item.reminder.id, it) },
            onToggleCompleted = { onToggleCompleted(item.reminder.id, it) },
          )
        }
      }

      // Recently Added Reminders
      if (uiState.recentlyAdded.isNotEmpty()) {
        item {
          SectionHeader(
            title = "Recently Added",
            icon = Icons.Rounded.History,
            iconTint = MaterialTheme.colorScheme.secondary,
            actionLabel = "Manage all",
            onActionClick = onSeeAllReminders,
          )
        }
        items(uiState.recentlyAdded, key = { "recent_${it.reminder.id}" }) { item ->
          ReminderListCard(
            item = item,
            onClick = { onReminderClick(item.reminder.id) },
            onToggleNotifications = { onToggleNotifications(item.reminder.id, it) },
            onToggleCompleted = { onToggleCompleted(item.reminder.id, it) },
          )
        }
      }
    }
  }
}

@Composable
private fun HeroDashboardCard(
  greeting: String,
  formattedDate: String,
  totalActive: Int,
  todayCount: Int,
  monthCount: Int,
  onQuickAddClick: () -> Unit,
  onCalendarClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(26.dp),
    shadowElevation = 4.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(26.dp)),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_hero_celebrate),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(
            Brush.horizontalGradient(
              listOf(
                Color(0xE03B1182),
                Color(0x994C1D95),
              )
            )
          ),
      )

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = formattedDate,
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFFDDD6FE),
          )
          Text(
            text = greeting,
            style = MaterialTheme.typography.displayMedium,
            color = Color.White,
          )
          Text(
            text = if (todayCount > 0) {
              "You have $todayCount celebration${if (todayCount == 1) "" else "s"} happening today!"
            } else {
              "Keep every milestone, bill, and celebration in sight."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFEDE9FE),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DashboardStatPill(label = "Active", value = "$totalActive", modifier = Modifier.weight(1f))
          DashboardStatPill(label = "Today", value = "$todayCount", modifier = Modifier.weight(1f))
          DashboardStatPill(label = "This Month", value = "$monthCount", modifier = Modifier.weight(1f))
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onQuickAddClick,
            colors = ButtonDefaults.buttonColors(
              containerColor = Color.White,
              contentColor = DeepPurple,
            ),
            modifier = Modifier.testTag("quick_add_reminder_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Quick Add")
          }
          FilledTonalButton(
            onClick = onCalendarClick,
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = Color.White.copy(alpha = 0.2f),
              contentColor = Color.White,
            ),
            modifier = Modifier.testTag("hero_calendar_button"),
          ) {
            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Calendar")
          }
        }
      }
    }
  }
}

@Composable
private fun DashboardStatPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color.White.copy(alpha = 0.16f),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = Color.White,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color(0xFFEDE9FE),
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun TodaySpotlightCard(
  item: ReminderDisplayItem,
  onClick: () -> Unit,
) {
  val accentColor = CategoryIconMapper.colorForHex(item.category?.colorHex)
  val milestone = when {
    item.turningAge != null && item.turningAge > 0 -> "Turning ${item.turningAge} today!"
    item.yearsCompleted != null && item.yearsCompleted > 0 ->
      "Celebrating ${ReminderDateCalculator.ordinalSuffix(item.yearsCompleted)} anniversary!"
    else -> "Happening Today"
  }

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(22.dp),
    color = accentColor.copy(alpha = 0.12f),
    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      ProfileOrCategoryAvatar(
        photoPath = item.reminder.photoPath,
        category = item.category,
        size = 56.dp,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = milestone.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = accentColor,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = item.reminder.title,
          style = MaterialTheme.typography.titleLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        item.reminder.personName?.takeIf { it.isNotBlank() }?.let { person ->
          Text(
            text = person,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = "View details",
        tint = accentColor,
      )
    }
  }
}

@Composable
private fun SectionHeader(
  title: String,
  icon: ImageVector,
  iconTint: Color,
  actionLabel: String? = null,
  onActionClick: (() -> Unit)? = null,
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
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
      )
    }
    if (actionLabel != null && onActionClick != null) {
      TextButton(onClick = onActionClick) {
        Text(actionLabel)
      }
    }
  }
}
