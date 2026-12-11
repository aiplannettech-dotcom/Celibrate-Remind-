package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.NotificationScheduleDao
import com.example.data.local.NotificationScheduleEntity
import com.example.data.local.ReminderDao
import com.example.data.local.ReminderWithDetails
import com.example.domain.date.ReminderDateCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ReminderScheduler(
  private val context: Context,
  private val reminderDao: ReminderDao,
  private val scheduleDao: NotificationScheduleDao,
) {

  companion object {
    const val EXTRA_REMINDER_ID = "reminder_id"
    const val EXTRA_OFFSET_DAYS = "offset_days"
    const val EXTRA_TRIGGER_MILLIS = "trigger_millis"
    private val ALL_OFFSETS = listOf(0, 1, 3, 7)

    fun requestCodeFor(reminderId: Long, offsetDays: Int): Int {
      return ((reminderId % 100_000_000L).toInt() * 10) + offsetDays
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
      return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        alarmManager.canScheduleExactAlarms()
      } else {
        true
      }
    }
  }

  suspend fun rescheduleReminder(reminderId: Long) = withContext(Dispatchers.IO) {
    val details = reminderDao.getByIdWithDetails(reminderId)
    if (details == null) {
      cancelReminderAlarms(reminderId)
      scheduleDao.deleteForReminder(reminderId)
      return@withContext
    }
    rescheduleWithDetails(details)
  }

  suspend fun cancelForReminder(reminderId: Long) = withContext(Dispatchers.IO) {
    cancelReminderAlarms(reminderId)
    scheduleDao.deleteForReminder(reminderId)
  }

  suspend fun rescheduleAll() = withContext(Dispatchers.IO) {
    val all = reminderDao.getAllWithDetailsOnce()
    all.forEach { details ->
      rescheduleWithDetails(details)
    }
  }

  private suspend fun rescheduleWithDetails(details: ReminderWithDetails) {
    val reminder = details.reminder
    cancelReminderAlarms(reminder.id)
    scheduleDao.deleteForReminder(reminder.id)

    if (reminder.isCompleted || !reminder.notificationsEnabled) {
      return
    }

    val nowMillis = System.currentTimeMillis()
    val today = ReminderDateCalculator.today(nowMillis)
    val display = ReminderDateCalculator.toDisplayItem(details, today)
    val nextDate = display.nextOccurrence

    val enabledOffsets = buildList {
      if (reminder.notifyOnDay) add(0)
      if (reminder.notifyOneDayBefore) add(1)
      if (reminder.notifyThreeDaysBefore) add(3)
      if (reminder.notifySevenDaysBefore) add(7)
    }

    if (enabledOffsets.isEmpty()) return

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val entitiesToSave = mutableListOf<NotificationScheduleEntity>()

    for (offset in enabledOffsets) {
      val targetDate = ReminderDateCalculator.addDays(nextDate, -offset)
      val triggerMillis = ReminderDateCalculator.toLocalTriggerMillis(
        date = targetDate,
        hour = reminder.customNotifyHour,
        minute = reminder.customNotifyMinute,
      )
      if (triggerMillis <= nowMillis + 2_000L) {
        continue
      }

      val requestCode = requestCodeFor(reminder.id, offset)
      val (title, body) = buildNotificationCopy(display, offset)

      val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
        putExtra(EXTRA_REMINDER_ID, reminder.id)
        putExtra(EXTRA_OFFSET_DAYS, offset)
        putExtra(EXTRA_TRIGGER_MILLIS, triggerMillis)
      }
      val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      scheduleAlarm(alarmManager, triggerMillis, pendingIntent)

      entitiesToSave.add(
        NotificationScheduleEntity(
          reminderId = reminder.id,
          offsetDays = offset,
          scheduledAtMillis = triggerMillis,
          requestCode = requestCode,
          isFired = false,
          titleSnapshot = title,
          bodySnapshot = body,
        )
      )
    }

    if (entitiesToSave.isNotEmpty()) {
      scheduleDao.insertAll(entitiesToSave)
    }
  }

  private fun scheduleAlarm(
    alarmManager: AlarmManager,
    triggerMillis: Long,
    pendingIntent: PendingIntent,
  ) {
    if (canScheduleExactAlarms(context)) {
      alarmManager.setExactAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        triggerMillis,
        pendingIntent,
      )
    } else {
      alarmManager.setAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        triggerMillis,
        pendingIntent,
      )
    }
  }

  private fun cancelReminderAlarms(reminderId: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    ALL_OFFSETS.forEach { offset ->
      val requestCode = requestCodeFor(reminderId, offset)
      val intent = Intent(context, ReminderAlarmReceiver::class.java)
      val existing = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
      if (existing != null) {
        alarmManager.cancel(existing)
        existing.cancel()
      }
    }
  }

  fun buildNotificationCopy(
    display: com.example.domain.model.ReminderDisplayItem,
    offsetDays: Int,
  ): Pair<String, String> {
    val r = display.reminder
    val catName = display.category?.name ?: "Reminder"
    val personSuffix = r.personName?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
    val timingPrefix = when (offsetDays) {
      0 -> "Today"
      1 -> "Tomorrow"
      else -> "In $offsetDays days"
    }
    val milestone = when {
      display.turningAge != null && display.turningAge > 0 ->
        " (Turning ${display.turningAge})"
      display.yearsCompleted != null && display.yearsCompleted > 0 ->
        " (${ReminderDateCalculator.ordinalSuffix(display.yearsCompleted)} anniversary)"
      else -> ""
    }
    val title = "$timingPrefix: ${r.title}$milestone"
    val body = buildString {
      append(catName)
      append(personSuffix)
      if (r.eventHour != null && r.eventMinute != null) {
        append(" at ${ReminderDateCalculator.formatTime(r.eventHour, r.eventMinute)}")
      }
      r.description?.takeIf { it.isNotBlank() }?.let {
        append(" — $it")
      }
    }
    return title to body
  }
}
