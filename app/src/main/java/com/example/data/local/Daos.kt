package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
  @Query("SELECT * FROM reminder_categories ORDER BY sortOrder ASC, id ASC")
  fun observeAll(): Flow<List<ReminderCategoryEntity>>

  @Query("SELECT * FROM reminder_categories ORDER BY sortOrder ASC, id ASC")
  suspend fun getAllOnce(): List<ReminderCategoryEntity>

  @Query("SELECT * FROM reminder_categories WHERE id = :id")
  suspend fun getById(id: Long): ReminderCategoryEntity?

  @Query("SELECT * FROM reminder_categories WHERE name = :name LIMIT 1")
  suspend fun getByName(name: String): ReminderCategoryEntity?

  @Query("SELECT COUNT(*) FROM reminder_categories")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(category: ReminderCategoryEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAll(categories: List<ReminderCategoryEntity>): List<Long>

  @Update
  suspend fun update(category: ReminderCategoryEntity)

  @Query("DELETE FROM reminder_categories WHERE id = :id AND isBuiltIn = 0")
  suspend fun deleteCustomCategory(id: Long)
}

@Dao
interface ReminderDao {
  @Transaction
  @Query("SELECT * FROM reminders ORDER BY updatedAt DESC")
  fun observeAllWithDetails(): Flow<List<ReminderWithDetails>>

  @Transaction
  @Query("SELECT * FROM reminders WHERE id = :id")
  fun observeByIdWithDetails(id: Long): Flow<ReminderWithDetails?>

  @Transaction
  @Query("SELECT * FROM reminders WHERE id = :id")
  suspend fun getByIdWithDetails(id: Long): ReminderWithDetails?

  @Transaction
  @Query("SELECT * FROM reminders")
  suspend fun getAllWithDetailsOnce(): List<ReminderWithDetails>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(reminder: ReminderEntity): Long

  @Update
  suspend fun update(reminder: ReminderEntity)

  @Query("DELETE FROM reminders WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM reminders WHERE isDemoSample = 1")
  suspend fun deleteDemoReminders()

  @Query("DELETE FROM reminders")
  suspend fun deleteAll()
}

@Dao
interface NotificationScheduleDao {
  @Query("SELECT * FROM notification_schedules WHERE reminderId = :reminderId ORDER BY offsetDays ASC")
  suspend fun getForReminder(reminderId: Long): List<NotificationScheduleEntity>

  @Query("SELECT * FROM notification_schedules")
  suspend fun getAllOnce(): List<NotificationScheduleEntity>

  @Query("SELECT * FROM notification_schedules WHERE reminderId = :reminderId AND offsetDays = :offsetDays LIMIT 1")
  suspend fun getByReminderAndOffset(reminderId: Long, offsetDays: Int): NotificationScheduleEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(schedules: List<NotificationScheduleEntity>)

  @Query("UPDATE notification_schedules SET isFired = 1 WHERE reminderId = :reminderId AND offsetDays = :offsetDays")
  suspend fun markFired(reminderId: Long, offsetDays: Int)

  @Query("DELETE FROM notification_schedules WHERE reminderId = :reminderId")
  suspend fun deleteForReminder(reminderId: Long)

  @Query("DELETE FROM notification_schedules")
  suspend fun deleteAll()
}

@Dao
interface UserPreferencesDao {
  @Query("SELECT * FROM user_preferences WHERE id = 1")
  fun observe(): Flow<UserPreferencesEntity?>

  @Query("SELECT * FROM user_preferences WHERE id = 1")
  suspend fun getOnce(): UserPreferencesEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(prefs: UserPreferencesEntity)
}
