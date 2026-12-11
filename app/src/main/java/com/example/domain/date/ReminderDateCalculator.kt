package com.example.domain.date

import com.example.data.local.ReminderCategoryEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.ReminderWithDetails
import com.example.domain.model.ReminderDisplayItem
import com.example.domain.model.RepeatFrequency
import com.example.domain.model.SimpleDate
import com.example.domain.model.WeekStartDay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

object ReminderDateCalculator {

  fun isLeapYear(year: Int): Boolean {
    return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
  }

  fun daysInMonth(year: Int, month: Int): Int {
    return when (month) {
      1, 3, 5, 7, 8, 10, 12 -> 31
      4, 6, 9, 11 -> 30
      2 -> if (isLeapYear(year)) 29 else 28
      else -> 30
    }
  }

  fun clampDay(year: Int, month: Int, day: Int): Int {
    val max = daysInMonth(year, month)
    return day.coerceIn(1, max)
  }

  fun today(nowMillis: Long = System.currentTimeMillis()): SimpleDate {
    val cal = Calendar.getInstance()
    cal.timeInMillis = nowMillis
    return SimpleDate(
      year = cal.get(Calendar.YEAR),
      month = cal.get(Calendar.MONTH) + 1,
      day = cal.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun currentHour(nowMillis: Long = System.currentTimeMillis()): Int {
    val cal = Calendar.getInstance()
    cal.timeInMillis = nowMillis
    return cal.get(Calendar.HOUR_OF_DAY)
  }

  fun greetingForHour(hour: Int): String {
    return when (hour) {
      in 5..11 -> "Good morning"
      in 12..16 -> "Good afternoon"
      in 17..21 -> "Good evening"
      else -> "Hello"
    }
  }

  fun toUtcEpochDays(date: SimpleDate): Long {
    val cal = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
      clear()
      set(date.year, date.month - 1, clampDay(date.year, date.month, date.day), 0, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    return Math.floorDiv(cal.timeInMillis, 86_400_000L)
  }

  fun fromUtcEpochDays(epochDays: Long): SimpleDate {
    val cal = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
      clear()
      timeInMillis = epochDays * 86_400_000L
    }
    return SimpleDate(
      year = cal.get(Calendar.YEAR),
      month = cal.get(Calendar.MONTH) + 1,
      day = cal.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun daysBetween(from: SimpleDate, to: SimpleDate): Int {
    return (toUtcEpochDays(to) - toUtcEpochDays(from)).toInt()
  }

  fun addDays(date: SimpleDate, days: Int): SimpleDate {
    return fromUtcEpochDays(toUtcEpochDays(date) + days)
  }

  fun toLocalTriggerMillis(date: SimpleDate, hour: Int, minute: Int): Long {
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, date.year)
      set(Calendar.MONTH, date.month - 1)
      set(Calendar.DAY_OF_MONTH, clampDay(date.year, date.month, date.day))
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
  }

  fun nextOccurrence(
    reminder: ReminderEntity,
    today: SimpleDate,
    isAnnualCategory: Boolean = false,
  ): SimpleDate {
    val baseDate = SimpleDate(
      year = reminder.eventYear,
      month = reminder.eventMonth,
      day = clampDay(reminder.eventYear, reminder.eventMonth, reminder.eventDay),
    )

    if (reminder.isCompleted) {
      return baseDate
    }

    val effectiveFrequency =
      if (isAnnualCategory && reminder.repeatFrequency == RepeatFrequency.NONE) {
        RepeatFrequency.YEARLY
      } else {
        reminder.repeatFrequency
      }

    return when (effectiveFrequency) {
      RepeatFrequency.NONE -> baseDate

      RepeatFrequency.DAILY -> {
        if (baseDate >= today) baseDate else today
      }

      RepeatFrequency.WEEKLY -> {
        if (baseDate >= today) {
          baseDate
        } else {
          val diff = daysBetween(baseDate, today)
          val weeksToAdd = (diff + 6) / 7
          addDays(baseDate, weeksToAdd * 7)
        }
      }

      RepeatFrequency.MONTHLY -> {
        var year = if (baseDate > today) baseDate.year else today.year
        var month = if (baseDate > today) baseDate.month else today.month
        var candidate = SimpleDate(year, month, clampDay(year, month, reminder.eventDay))
        if (candidate < today) {
          if (month == 12) {
            year += 1
            month = 1
          } else {
            month += 1
          }
          candidate = SimpleDate(year, month, clampDay(year, month, reminder.eventDay))
        }
        candidate
      }

      RepeatFrequency.YEARLY -> {
        val startYear = maxOf(today.year, baseDate.year)
        var candidate = SimpleDate(
          year = startYear,
          month = reminder.eventMonth,
          day = clampDay(startYear, reminder.eventMonth, reminder.eventDay),
        )
        if (candidate < today) {
          val nextYear = startYear + 1
          candidate = SimpleDate(
            year = nextYear,
            month = reminder.eventMonth,
            day = clampDay(nextYear, reminder.eventMonth, reminder.eventDay),
          )
        }
        candidate
      }
    }
  }

  fun toDisplayItem(
    details: ReminderWithDetails,
    today: SimpleDate,
  ): ReminderDisplayItem {
    val reminder = details.reminder
    val category = details.category
    val isAnnualCategory = category?.isBirthday == true || category?.isAnniversary == true
    val nextDate = nextOccurrence(reminder, today, isAnnualCategory = isAnnualCategory)
    val daysRem = daysBetween(today, nextDate)
    val isToday = !reminder.isCompleted && daysRem == 0
    val isThisMonth =
      !reminder.isCompleted && nextDate.year == today.year && nextDate.month == today.month
    val isPastOneTime =
      !reminder.isCompleted &&
        reminder.repeatFrequency == RepeatFrequency.NONE &&
        !isAnnualCategory &&
        daysRem < 0

    val milestoneYears =
      if (reminder.hasKnownYear && reminder.eventYear > 1900 && nextDate.year >= reminder.eventYear) {
        nextDate.year - reminder.eventYear
      } else {
        null
      }

    val turningAge = if (category?.isBirthday == true) milestoneYears else null
    val yearsCompleted = if (category?.isAnniversary == true) milestoneYears else null

    return ReminderDisplayItem(
      reminder = reminder,
      category = category,
      schedules = details.schedules,
      nextOccurrence = nextDate,
      daysRemaining = daysRem,
      turningAge = turningAge,
      yearsCompleted = yearsCompleted,
      isToday = isToday,
      isThisMonth = isThisMonth,
      isPastOneTime = isPastOneTime,
    )
  }

  fun occurrencesInMonth(
    reminder: ReminderEntity,
    category: ReminderCategoryEntity?,
    year: Int,
    month: Int,
  ): List<SimpleDate> {
    if (reminder.isCompleted) return emptyList()
    val isAnnual = category?.isBirthday == true || category?.isAnniversary == true
    val freq =
      if (isAnnual && reminder.repeatFrequency == RepeatFrequency.NONE) {
        RepeatFrequency.YEARLY
      } else {
        reminder.repeatFrequency
      }

    val monthStart = SimpleDate(year, month, 1)
    val monthEnd = SimpleDate(year, month, daysInMonth(year, month))
    val baseDate = SimpleDate(
      reminder.eventYear,
      reminder.eventMonth,
      clampDay(reminder.eventYear, reminder.eventMonth, reminder.eventDay),
    )

    return when (freq) {
      RepeatFrequency.NONE -> {
        if (baseDate.year == year && baseDate.month == month) listOf(baseDate) else emptyList()
      }
      RepeatFrequency.YEARLY -> {
        if (reminder.eventMonth == month && year >= reminder.eventYear - 100) {
          listOf(SimpleDate(year, month, clampDay(year, month, reminder.eventDay)))
        } else {
          emptyList()
        }
      }
      RepeatFrequency.MONTHLY -> {
        if (year > baseDate.year || (year == baseDate.year && month >= baseDate.month)) {
          listOf(SimpleDate(year, month, clampDay(year, month, reminder.eventDay)))
        } else {
          emptyList()
        }
      }
      RepeatFrequency.WEEKLY -> {
        val result = mutableListOf<SimpleDate>()
        var cursor = if (baseDate >= monthStart) {
          baseDate
        } else {
          val diff = daysBetween(baseDate, monthStart)
          addDays(baseDate, ((diff + 6) / 7) * 7)
        }
        while (cursor <= monthEnd) {
          if (cursor >= monthStart) result.add(cursor)
          cursor = addDays(cursor, 7)
        }
        result
      }
      RepeatFrequency.DAILY -> {
        val result = mutableListOf<SimpleDate>()
        var cursor = maxOf(baseDate, monthStart)
        while (cursor <= monthEnd) {
          result.add(cursor)
          cursor = addDays(cursor, 1)
        }
        result
      }
    }
  }

  fun buildMonthGrid(year: Int, month: Int, weekStartDay: WeekStartDay): List<SimpleDate> {
    val firstOfMonth = SimpleDate(year, month, 1)
    val cal = Calendar.getInstance().apply {
      set(year, month - 1, 1)
    }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun .. 7=Sat
    val offset = (firstDayOfWeek - weekStartDay.calendarDayOfWeek + 7) % 7
    val startDate = addDays(firstOfMonth, -offset)
    val totalDays = daysInMonth(year, month)
    val totalCells = if (offset + totalDays > 35) 42 else 35
    return List(totalCells) { index -> addDays(startDate, index) }
  }

  fun weekdayHeaders(weekStartDay: WeekStartDay): List<String> {
    val base = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val startIndex = when (weekStartDay) {
      WeekStartDay.SUNDAY -> 0
      WeekStartDay.MONDAY -> 1
      WeekStartDay.SATURDAY -> 6
    }
    return List(7) { i -> base[(startIndex + i) % 7] }
  }

  fun formatFullDate(date: SimpleDate, includeYear: Boolean = true): String {
    val cal = Calendar.getInstance().apply {
      set(date.year, date.month - 1, clampDay(date.year, date.month, date.day))
    }
    val pattern = if (includeYear) "EEE, MMM d, yyyy" else "MMMM d"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(cal.time)
  }

  fun formatShortDate(date: SimpleDate, includeYear: Boolean = true): String {
    val cal = Calendar.getInstance().apply {
      set(date.year, date.month - 1, clampDay(date.year, date.month, date.day))
    }
    val pattern = if (includeYear) "MMM d, yyyy" else "MMM d"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(cal.time)
  }

  fun formatMonthYear(year: Int, month: Int): String {
    val cal = Calendar.getInstance().apply {
      set(year, month - 1, 1)
    }
    return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
  }

  fun formatTime(hour: Int, minute: Int): String {
    val cal = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
    }
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
  }

  fun formatCountdownBadge(daysRemaining: Int, isCompleted: Boolean): String {
    return when {
      isCompleted -> "Completed"
      daysRemaining == 0 -> "Today!"
      daysRemaining == 1 -> "Tomorrow"
      daysRemaining > 1 -> "In $daysRemaining days"
      daysRemaining == -1 -> "Yesterday"
      else -> "${-daysRemaining}d ago"
    }
  }

  fun ordinalSuffix(number: Int): String {
    if (number in 11..13) return "${number}th"
    return when (number % 10) {
      1 -> "${number}st"
      2 -> "${number}nd"
      3 -> "${number}rd"
      else -> "${number}th"
    }
  }
}
