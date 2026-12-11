package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.domain.model.ReminderPriority
import com.example.domain.model.RepeatFrequency
import com.example.domain.model.ThemeMode
import com.example.domain.model.WeekStartDay

@Entity(tableName = "reminder_categories")
data class ReminderCategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val iconKey: String,
  val colorHex: Long,
  val isBuiltIn: Boolean = false,
  val isBirthday: Boolean = false,
  val isAnniversary: Boolean = false,
  val sortOrder: Int = 0,
)

@Entity(
  tableName = "reminders",
  foreignKeys = [
    ForeignKey(
      entity = ReminderCategoryEntity::class,
      parentColumns = ["id"],
      childColumns = ["categoryId"],
      onDelete = ForeignKey.SET_NULL,
    )
  ],
  indices = [Index("categoryId")],
)
data class ReminderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val personName: String? = null,
  val categoryId: Long? = null,
  val eventYear: Int,
  val eventMonth: Int,
  val eventDay: Int,
  val hasKnownYear: Boolean = true,
  val eventHour: Int? = null,
  val eventMinute: Int? = null,
  val description: String? = null,
  val photoPath: String? = null,
  val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
  val priority: ReminderPriority = ReminderPriority.MEDIUM,
  val notificationsEnabled: Boolean = true,
  val notifyOnDay: Boolean = true,
  val notifyOneDayBefore: Boolean = true,
  val notifyThreeDaysBefore: Boolean = false,
  val notifySevenDaysBefore: Boolean = false,
  val customNotifyHour: Int = 9,
  val customNotifyMinute: Int = 0,
  val isCompleted: Boolean = false,
  val isDemoSample: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "notification_schedules",
  foreignKeys = [
    ForeignKey(
      entity = ReminderEntity::class,
      parentColumns = ["id"],
      childColumns = ["reminderId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("reminderId"), Index(value = ["reminderId", "offsetDays"], unique = true)],
)
data class NotificationScheduleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val reminderId: Long,
  val offsetDays: Int, // 0, 1, 3, 7
  val scheduledAtMillis: Long,
  val requestCode: Int,
  val isFired: Boolean = false,
  val titleSnapshot: String,
  val bodySnapshot: String,
)

@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
  @PrimaryKey val id: Int = 1,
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

data class ReminderWithDetails(
  @Embedded val reminder: ReminderEntity,
  @Relation(
    parentColumn = "categoryId",
    entityColumn = "id",
  )
  val category: ReminderCategoryEntity?,
  @Relation(
    parentColumn = "id",
    entityColumn = "reminderId",
  )
  val schedules: List<NotificationScheduleEntity>,
)
