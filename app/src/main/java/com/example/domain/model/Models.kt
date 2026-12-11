package com.example.domain.model

import com.example.data.local.NotificationScheduleEntity
import com.example.data.local.ReminderCategoryEntity
import com.example.data.local.ReminderEntity

enum class RepeatFrequency(val label: String) {
  NONE("Does not repeat"),
  DAILY("Daily"),
  WEEKLY("Weekly"),
  MONTHLY("Monthly"),
  YEARLY("Yearly"),
}

enum class ReminderPriority(val label: String, val weight: Int) {
  LOW("Low", 1),
  MEDIUM("Medium", 2),
  HIGH("High", 3),
}

enum class ThemeMode(val label: String) {
  SYSTEM("System default"),
  LIGHT("Light"),
  DARK("Dark"),
}

enum class WeekStartDay(val label: String, val calendarDayOfWeek: Int) {
  SUNDAY("Sunday", java.util.Calendar.SUNDAY),
  MONDAY("Monday", java.util.Calendar.MONDAY),
  SATURDAY("Saturday", java.util.Calendar.SATURDAY),
}

enum class SortOption(val label: String) {
  NEAREST_DATE("Nearest date"),
  TITLE_ASC("Title (A-Z)"),
  PRIORITY_DESC("Priority (High-Low)"),
  RECENTLY_ADDED("Recently added"),
}

enum class StatusFilter(val label: String) {
  UPCOMING("Upcoming"),
  COMPLETED("Completed"),
  ALL("All"),
}

data class SimpleDate(
  val year: Int,
  val month: Int, // 1..12
  val day: Int,   // 1..31
) : Comparable<SimpleDate> {
  override fun compareTo(other: SimpleDate): Int {
    if (year != other.year) return year.compareTo(other.year)
    if (month != other.month) return month.compareTo(other.month)
    return day.compareTo(other.day)
  }
}

data class ReminderDisplayItem(
  val reminder: ReminderEntity,
  val category: ReminderCategoryEntity?,
  val schedules: List<NotificationScheduleEntity>,
  val nextOccurrence: SimpleDate,
  val daysRemaining: Int,
  val turningAge: Int?,
  val yearsCompleted: Int?,
  val isToday: Boolean,
  val isThisMonth: Boolean,
  val isPastOneTime: Boolean,
)

data class UserPreferencesState(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val defaultNotifyHour: Int = 9,
  val defaultNotifyMinute: Int = 0,
  val defaultNotifyOnDay: Boolean = true,
  val defaultNotifyOneDayBefore: Boolean = true,
  val defaultNotifyThreeDaysBefore: Boolean = false,
  val defaultNotifySevenDaysBefore: Boolean = false,
  val soundEnabled: Boolean = true,
  val vibrationEnabled: Boolean = true,
  val firstDayOfWeek: WeekStartDay = WeekStartDay.MONDAY,
  val demoModeEnabled: Boolean = false,
)
