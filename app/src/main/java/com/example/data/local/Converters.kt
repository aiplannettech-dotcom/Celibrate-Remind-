package com.example.data.local

import androidx.room.TypeConverter
import com.example.domain.model.ReminderPriority
import com.example.domain.model.RepeatFrequency
import com.example.domain.model.ThemeMode
import com.example.domain.model.WeekStartDay

class Converters {
  @TypeConverter
  fun fromRepeatFrequency(value: RepeatFrequency): String = value.name

  @TypeConverter
  fun toRepeatFrequency(value: String): RepeatFrequency =
    runCatching { RepeatFrequency.valueOf(value) }.getOrDefault(RepeatFrequency.NONE)

  @TypeConverter
  fun fromReminderPriority(value: ReminderPriority): String = value.name

  @TypeConverter
  fun toReminderPriority(value: String): ReminderPriority =
    runCatching { ReminderPriority.valueOf(value) }.getOrDefault(ReminderPriority.MEDIUM)

  @TypeConverter
  fun fromThemeMode(value: ThemeMode): String = value.name

  @TypeConverter
  fun toThemeMode(value: String): ThemeMode =
    runCatching { ThemeMode.valueOf(value) }.getOrDefault(ThemeMode.SYSTEM)

  @TypeConverter
  fun fromWeekStartDay(value: WeekStartDay): String = value.name

  @TypeConverter
  fun toWeekStartDay(value: String): WeekStartDay =
    runCatching { WeekStartDay.valueOf(value) }.getOrDefault(WeekStartDay.MONDAY)
}
