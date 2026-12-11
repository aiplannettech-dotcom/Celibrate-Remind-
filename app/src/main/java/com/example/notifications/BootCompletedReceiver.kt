package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.CelebrateRemindApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val supportedActions = setOf(
      Intent.ACTION_BOOT_COMPLETED,
      Intent.ACTION_MY_PACKAGE_REPLACED,
      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_TIMEZONE_CHANGED,
    )
    if (action !in supportedActions) return

    val pendingResult = goAsync()
    val app = context.applicationContext as CelebrateRemindApp
    CoroutineScope(Dispatchers.IO).launch {
      try {
        NotificationHelper.ensureChannels(context)
        app.scheduler.rescheduleAll()
      } finally {
        pendingResult.finish()
      }
    }
  }
}
