package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.CelebrateRemindApp
import com.example.domain.date.ReminderDateCalculator
import com.example.domain.model.RepeatFrequency
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
    val offsetDays = intent.getIntExtra(ReminderScheduler.EXTRA_OFFSET_DAYS, 0)
    val triggerMillis = intent.getLongExtra(ReminderScheduler.EXTRA_TRIGGER_MILLIS, 0L)
    if (reminderId <= 0L) return

    val pendingResult = goAsync()
    val app = context.applicationContext as CelebrateRemindApp
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val db = app.database
        val details = db.reminderDao().getByIdWithDetails(reminderId) ?: return@launch
        val reminder = details.reminder
        if (reminder.isCompleted || !reminder.notificationsEnabled) return@launch

        val schedule = db.notificationScheduleDao().getByReminderAndOffset(reminderId, offsetDays)
        // Deduplication check: skip if already marked fired for this exact scheduled timestamp
        if (schedule != null && schedule.isFired && schedule.scheduledAtMillis == triggerMillis) {
          return@launch
        }

        val prefs = app.preferencesDataStore.getCurrent()
        val display = ReminderDateCalculator.toDisplayItem(
          details,
          ReminderDateCalculator.today(),
        )
        val (title, body) = app.scheduler.buildNotificationCopy(display, offsetDays)
        val notificationId = ReminderScheduler.requestCodeFor(reminderId, offsetDays)

        NotificationHelper.postReminderNotification(
          context = context,
          notificationId = notificationId,
          reminderId = reminderId,
          title = title,
          body = body,
          prefs = prefs,
        )

        db.notificationScheduleDao().markFired(reminderId, offsetDays)

        val isAnnual = details.category?.isBirthday == true || details.category?.isAnniversary == true
        val isRecurring = reminder.repeatFrequency != RepeatFrequency.NONE || isAnnual
        if (offsetDays == 0 && isRecurring) {
          app.scheduler.rescheduleReminder(reminderId)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
