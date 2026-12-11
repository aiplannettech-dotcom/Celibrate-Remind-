package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
  entities = [
    ReminderCategoryEntity::class,
    ReminderEntity::class,
    NotificationScheduleEntity::class,
    UserPreferencesEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class CelebrateDatabase : RoomDatabase() {
  abstract fun categoryDao(): CategoryDao
  abstract fun reminderDao(): ReminderDao
  abstract fun notificationScheduleDao(): NotificationScheduleDao
  abstract fun userPreferencesDao(): UserPreferencesDao

  companion object {
    @Volatile
    private var INSTANCE: CelebrateDatabase? = null

    fun getInstance(context: Context): CelebrateDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          CelebrateDatabase::class.java,
          "celebrate_remind.db",
        ).build()
        INSTANCE = instance
        instance
      }
    }
  }
}
