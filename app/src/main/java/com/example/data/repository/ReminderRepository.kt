package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.BackupManager
import com.example.data.local.CategoryDao
import com.example.data.local.DefaultCategories
import com.example.data.local.NotificationScheduleDao
import com.example.data.local.PhotoStorageHelper
import com.example.data.local.ReminderCategoryEntity
import com.example.data.local.ReminderDao
import com.example.data.local.ReminderEntity
import com.example.data.local.ReminderWithDetails
import com.example.data.local.UserPreferencesDao
import com.example.data.preferences.UserPreferencesDataStore
import com.example.data.preferences.toEntity
import com.example.domain.date.ReminderDateCalculator
import com.example.domain.model.UserPreferencesState
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ReminderRepository(
  private val context: Context,
  private val categoryDao: CategoryDao,
  private val reminderDao: ReminderDao,
  private val scheduleDao: NotificationScheduleDao,
  private val preferencesDao: UserPreferencesDao,
  private val preferencesDataStore: UserPreferencesDataStore,
  private val scheduler: ReminderScheduler,
) {
  private val initMutex = Mutex()
  @Volatile private var initialized = false

  val categoriesFlow: Flow<List<ReminderCategoryEntity>> = categoryDao.observeAll()
  val remindersFlow: Flow<List<ReminderWithDetails>> = reminderDao.observeAllWithDetails()
  val preferencesFlow: Flow<UserPreferencesState> = preferencesDataStore.preferencesFlow

  suspend fun ensureSeeded() {
    if (initialized) return
    initMutex.withLock {
      if (initialized) return
      if (categoryDao.count() == 0) {
        categoryDao.insertAll(DefaultCategories.builtInCategories())
      }
      if (preferencesDao.getOnce() == null) {
        val current = preferencesDataStore.getCurrent()
        preferencesDao.upsert(current.toEntity())
      }
      initialized = true
    }
  }

  fun observeReminder(id: Long): Flow<ReminderWithDetails?> = reminderDao.observeByIdWithDetails(id)

  suspend fun getReminderOnce(id: Long): ReminderWithDetails? {
    ensureSeeded()
    return reminderDao.getByIdWithDetails(id)
  }

  suspend fun saveReminder(reminder: ReminderEntity): Long {
    ensureSeeded()
    val now = System.currentTimeMillis()
    val toSave = if (reminder.id == 0L) {
      reminder.copy(createdAt = now, updatedAt = now)
    } else {
      reminder.copy(updatedAt = now)
    }
    val id = if (toSave.id == 0L) {
      reminderDao.insert(toSave)
    } else {
      reminderDao.update(toSave)
      toSave.id
    }
    scheduler.rescheduleReminder(id)
    return id
  }

  suspend fun deleteReminder(reminderId: Long) {
    ensureSeeded()
    val existing = reminderDao.getByIdWithDetails(reminderId)?.reminder
    scheduler.cancelForReminder(reminderId)
    reminderDao.deleteById(reminderId)
    PhotoStorageHelper.deletePhotoIfExists(existing?.photoPath)
  }

  suspend fun toggleNotifications(reminderId: Long, enabled: Boolean) {
    ensureSeeded()
    val existing = reminderDao.getByIdWithDetails(reminderId)?.reminder ?: return
    reminderDao.update(existing.copy(notificationsEnabled = enabled, updatedAt = System.currentTimeMillis()))
    scheduler.rescheduleReminder(reminderId)
  }

  suspend fun toggleCompleted(reminderId: Long, completed: Boolean) {
    ensureSeeded()
    val existing = reminderDao.getByIdWithDetails(reminderId)?.reminder ?: return
    reminderDao.update(existing.copy(isCompleted = completed, updatedAt = System.currentTimeMillis()))
    scheduler.rescheduleReminder(reminderId)
  }

  suspend fun createCategory(
    name: String,
    iconKey: String,
    colorHex: Long,
    isBirthday: Boolean = false,
    isAnniversary: Boolean = false,
  ): Long {
    ensureSeeded()
    val maxOrder = categoryDao.getAllOnce().maxOfOrNull { it.sortOrder } ?: 11
    return categoryDao.insert(
      ReminderCategoryEntity(
        name = name.trim(),
        iconKey = iconKey,
        colorHex = colorHex,
        isBuiltIn = false,
        isBirthday = isBirthday,
        isAnniversary = isAnniversary,
        sortOrder = maxOrder + 1,
      )
    )
  }

  suspend fun deleteCustomCategory(categoryId: Long) {
    ensureSeeded()
    categoryDao.deleteCustomCategory(categoryId)
  }

  suspend fun updatePreferences(transform: (UserPreferencesState) -> UserPreferencesState) {
    ensureSeeded()
    val updated = preferencesDataStore.update(transform)
    preferencesDao.upsert(updated.toEntity())
  }

  suspend fun setDemoMode(enabled: Boolean) {
    ensureSeeded()
    updatePreferences { it.copy(demoModeEnabled = enabled) }
    if (enabled) {
      val existingDemo = reminderDao.getAllWithDetailsOnce().any { it.reminder.isDemoSample }
      if (!existingDemo) {
        val categories = categoryDao.getAllOnce()
        val demoItems = DefaultCategories.buildDemoReminders(categories, ReminderDateCalculator.today())
        demoItems.forEach { item ->
          val id = reminderDao.insert(item)
          scheduler.rescheduleReminder(id)
        }
      }
    } else {
      val demoIds = reminderDao.getAllWithDetailsOnce()
        .filter { it.reminder.isDemoSample }
        .map { it.reminder.id }
      demoIds.forEach { scheduler.cancelForReminder(it) }
      reminderDao.deleteDemoReminders()
    }
  }

  suspend fun clearAllReminders() {
    ensureSeeded()
    val all = reminderDao.getAllWithDetailsOnce()
    all.forEach {
      scheduler.cancelForReminder(it.reminder.id)
      PhotoStorageHelper.deletePhotoIfExists(it.reminder.photoPath)
    }
    scheduleDao.deleteAll()
    reminderDao.deleteAll()
    updatePreferences { it.copy(demoModeEnabled = false) }
  }

  suspend fun importPhotoFromUri(uri: Uri): String? {
    return PhotoStorageHelper.copyUriToInternalStorage(context, uri)
  }

  suspend fun exportBackupJson(): String {
    ensureSeeded()
    val categories = categoryDao.getAllOnce()
    val reminders = reminderDao.getAllWithDetailsOnce()
    return BackupManager.exportToJson(categories, reminders)
  }

  suspend fun restoreBackupJson(json: String): Int {
    ensureSeeded()
    val payload = BackupManager.parseBackupJson(json)
    payload.customCategories.forEach { cat ->
      if (categoryDao.getByName(cat.name) == null) {
        categoryDao.insert(cat)
      }
    }
    val allCategories = categoryDao.getAllOnce()
    val fallbackId = allCategories.firstOrNull { it.name == DefaultCategories.CUSTOM }?.id
      ?: allCategories.firstOrNull()?.id
    var restoredCount = 0
    payload.reminders.forEach { (rem, catName) ->
      val catId = allCategories.firstOrNull { it.name == catName }?.id ?: fallbackId
      val newId = reminderDao.insert(rem.copy(id = 0L, categoryId = catId))
      scheduler.rescheduleReminder(newId)
      restoredCount++
    }
    return restoredCount
  }

  suspend fun sendTestNotification(reminderId: Long = -1L) {
    val prefs = preferencesDataStore.getCurrent()
    if (reminderId > 0L) {
      val details = reminderDao.getByIdWithDetails(reminderId)
      if (details != null) {
        val display = ReminderDateCalculator.toDisplayItem(details, ReminderDateCalculator.today())
        val (title, body) = scheduler.buildNotificationCopy(display, 0)
        NotificationHelper.postReminderNotification(
          context = context,
          notificationId = 900_000 + (reminderId % 10_000).toInt(),
          reminderId = reminderId,
          title = title,
          body = body,
          prefs = prefs,
        )
        return
      }
    }
    NotificationHelper.postReminderNotification(
      context = context,
      notificationId = 999_001,
      reminderId = -1L,
      title = "Celebrate & Remind",
      body = "Notifications are working! Your upcoming birthdays, anniversaries, and tasks will alert you right on time.",
      prefs = prefs,
    )
  }
}
