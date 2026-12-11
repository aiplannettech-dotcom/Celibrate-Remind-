package com.example

import android.app.Application
import com.example.data.local.CelebrateDatabase
import com.example.data.preferences.UserPreferencesDataStore
import com.example.data.repository.ReminderRepository
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CelebrateRemindApp : Application() {

  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val database: CelebrateDatabase by lazy { CelebrateDatabase.getInstance(this) }
  val preferencesDataStore: UserPreferencesDataStore by lazy { UserPreferencesDataStore(this) }
  val scheduler: ReminderScheduler by lazy {
    ReminderScheduler(
      context = this,
      reminderDao = database.reminderDao(),
      scheduleDao = database.notificationScheduleDao(),
    )
  }
  val repository: ReminderRepository by lazy {
    ReminderRepository(
      context = this,
      categoryDao = database.categoryDao(),
      reminderDao = database.reminderDao(),
      scheduleDao = database.notificationScheduleDao(),
      preferencesDao = database.userPreferencesDao(),
      preferencesDataStore = preferencesDataStore,
      scheduler = scheduler,
    )
  }

  override fun onCreate() {
    super.onCreate()
    NotificationHelper.ensureChannels(this)
    appScope.launch {
      repository.ensureSeeded()
    }
  }
}
