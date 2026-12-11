package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.date.ReminderDateCalculator
import com.example.domain.model.ReminderDisplayItem
import com.example.domain.model.SimpleDate
import com.example.ui.components.CategoryIconMapper
import com.example.ui.components.EmptyRemindersState
import com.example.ui.components.ReminderListCard
import com.example.ui.viewmodel.MainUiState

@Composable
fun CalendarScreen(
  uiState: MainUiState,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onJumpToday: () -> Unit,
  onSelectDate: (SimpleDate) -> Unit,
  onAddForDate: (SimpleDate) -> Unit,
  onReminderClick: (Long) -> Unit,
  onToggleNotifications: (Long, Boolean) -> Unit,
  onToggleCompleted: (Long, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val year = uiState.calendarYear
  val month = uiState.calendarMonth
  val weekStart = uiState.preferences.firstDayOfWeek

  val gridDates = remember(year, month, weekStart) {
    ReminderDateCalculator.buildMonthGrid(year, month, weekStart)
  }
  val headers = remember(weekStart) {
    ReminderDateCalculator.weekdayHeaders(weekStart)
  }

  val eventsByDate = remember(uiState.allItems, year, month) {
    val map = mutableMapOf<SimpleDate, MutableList<ReminderDisplayItem>>()
    uiState.allItems.forEach { item ->
      val dates = ReminderDateCalculator.occurrencesInMonth(
        reminder = item.reminder,
        category = item.category,
        year = year,
        month = month,
      )
      dates.forEach { d ->
        map.getOrPut(d) { mutableListOf() }.add(item)
      }
    }
    map
  }

  val selectedDateEvents = eventsByDate[uiState.selectedCalendarDate].orEmpty()
  val monthCelebrations = remember(eventsByDate) {
    eventsByDate.entries
      .sortedBy { it.key }
      .flatMap { entry -> entry.value.map { entry.key to it } }
      .filter { (_, item) -> item.category?.isBirthday == true || item.category?.isAnniversary == true }
      .distinctBy { it.second.reminder.id }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isWide = maxWidth >= 720.dp
    if (isWide) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        Column(modifier = Modifier.weight(1.1f)) {
          CalendarCard(
            year = year,
            month = month,
            today = uiState.today,
            selectedDate = uiState.selectedCalendarDate,
            headers = headers,
            gridDates = gridDates,
            eventsByDate = eventsByDate,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
            onJumpToday = onJumpToday,
            onSelectDate = onSelectDate,
          )
        }
        LazyColumn(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          contentPadding = PaddingValues(bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            SelectedDayHeader(
              selectedDate = uiState.selectedCalendarDate,
              eventCount = selectedDateEvents.size,
              onAddForDate = { onAddForDate(uiState.selectedCalendarDate) },
            )
          }
          if (selectedDateEvents.isEmpty()) {
            item {
              EmptyRemindersState(
                title = "No events on ${ReminderDateCalculator.formatShortDate(uiState.selectedCalendarDate)}",
                subtitle = "Tap Add Reminder to schedule something special on this date.",
                onAddClick = { onAddForDate(uiState.selectedCalendarDate) },
              )
            }
          } else {
            items(selectedDateEvents, key = { "sel_${it.reminder.id}" }) { item ->
              ReminderListCard(
                item = item,
                onClick = { onReminderClick(item.reminder.id) },
                onToggleNotifications = { onToggleNotifications(item.reminder.id, it) },
                onToggleCompleted = { onToggleCompleted(item.reminder.id, it) },
              )
            }
          }
          if (monthCelebrations.isNotEmpty()) {
            item {
              Spacer(Modifier.height(6.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  Icons.Rounded.Celebration,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Celebrations in ${ReminderDateCalculator.formatMonthYear(year, month)}",
                  style = MaterialTheme.typography.titleMedium,
                )
              }
            }
            items(monthCelebrations, key = { "mc_${it.second.reminder.id}" }) { (_, item) ->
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
    } else {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
      ) {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item {
            CalendarCard(
              year = year,
              month = month,
              today = uiState.today,
              selectedDate = uiState.selectedCalendarDate,
              headers = headers,
              gridDates = gridDates,
              eventsByDate = eventsByDate,
              onPreviousMonth = onPreviousMonth,
              onNextMonth = onNextMonth,
              onJumpToday = onJumpToday,
              onSelectDate = onSelectDate,
            )
          }

          item {
            SelectedDayHeader(
              selectedDate = uiState.selectedCalendarDate,
              eventCount = selectedDateEvents.size,
              onAddForDate = { onAddForDate(uiState.selectedCalendarDate) },
            )
          }

          if (selectedDateEvents.isEmpty()) {
            item {
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(16.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Free day",
                      style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                      text = "No events scheduled for ${ReminderDateCalculator.formatShortDate(uiState.selectedCalendarDate)}.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  TextButton(onClick = { onAddForDate(uiState.selectedCalendarDate) }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                  }
                }
              }
            }
          } else {
            items(selectedDateEvents, key = { "day_${it.reminder.id}" }) { item ->
              ReminderListCard(
                item = item,
                onClick = { onReminderClick(item.reminder.id) },
                onToggleNotifications = { onToggleNotifications(item.reminder.id, it) },
                onToggleCompleted = { onToggleCompleted(item.reminder.id, it) },
              )
            }
          }

          if (monthCelebrations.isNotEmpty()) {
            item {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp),
              ) {
                Icon(
                  Icons.Rounded.Celebration,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Upcoming Celebrations This Month",
                  style = MaterialTheme.typography.titleMedium,
                )
              }
            }
            items(monthCelebrations, key = { "mcel_${it.second.reminder.id}" }) { (_, item) ->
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
  }
}

@Composable
private fun CalendarCard(
  year: Int,
  month: Int,
  today: SimpleDate,
  selectedDate: SimpleDate,
  headers: List<String>,
  gridDates: List<SimpleDate>,
  eventsByDate: Map<SimpleDate, List<ReminderDisplayItem>>,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onJumpToday: () -> Unit,
  onSelectDate: (SimpleDate) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onPreviousMonth,
          modifier = Modifier
            .size(48.dp)
            .testTag("calendar_prev_month"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = ReminderDateCalculator.formatMonthYear(year, month),
            style = MaterialTheme.typography.titleLarge,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onJumpToday,
            modifier = Modifier
              .size(48.dp)
              .testTag("calendar_today_button"),
          ) {
            Icon(Icons.Rounded.Today, contentDescription = "Jump to today")
          }
          IconButton(
            onClick = onNextMonth,
            modifier = Modifier
              .size(48.dp)
              .testTag("calendar_next_month"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
          }
        }
      }

      // Weekday headers
      Row(modifier = Modifier.fillMaxWidth()) {
        headers.forEach { dayName ->
          Text(
            text = dayName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Weeks
      val weeks = gridDates.chunked(7)
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        weeks.forEach { week ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            week.forEach { date ->
              val inCurrentMonth = date.year == year && date.month == month
              val isToday = date == today
              val isSelected = date == selectedDate
              val dayEvents = eventsByDate[date].orEmpty()

              val bgColor = when {
                isSelected -> MaterialTheme.colorScheme.primary
                isToday -> MaterialTheme.colorScheme.primaryContainer
                else -> Color.Transparent
              }
              val textColor = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary
                isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                inCurrentMonth -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
              }

              Box(
                modifier = Modifier
                  .weight(1f)
                  .aspectRatio(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .background(bgColor)
                  .then(
                    if (isToday && !isSelected) {
                      Modifier.border(
                        1.5.dp,
                        MaterialTheme.colorScheme.primary,
                        RoundedCornerShape(14.dp),
                      )
                    } else {
                      Modifier
                    }
                  )
                  .clickable { onSelectDate(date) },
                contentAlignment = Alignment.Center,
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                ) {
                  Text(
                    text = "${date.day}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                  )
                  if (dayEvents.isNotEmpty()) {
                    Spacer(Modifier.height(3.dp))
                    Row(
                      horizontalArrangement = Arrangement.spacedBy(2.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      dayEvents.take(3).forEach { ev ->
                        val dotColor = if (isSelected) {
                          Color.White
                        } else {
                          CategoryIconMapper.colorForHex(ev.category?.colorHex)
                        }
                        Box(
                          modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SelectedDayHeader(
  selectedDate: SimpleDate,
  eventCount: Int,
  onAddForDate: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column {
      Text(
        text = ReminderDateCalculator.formatFullDate(selectedDate),
        style = MaterialTheme.typography.titleLarge,
      )
      Text(
        text = if (eventCount == 0) "No events scheduled" else "$eventCount event${if (eventCount == 1) "" else "s"}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    FilledTonalButton(
      onClick = onAddForDate,
      modifier = Modifier.testTag("calendar_add_on_date_button"),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(4.dp))
      Text("Add")
    }
  }
}
