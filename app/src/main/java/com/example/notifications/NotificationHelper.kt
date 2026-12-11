package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.UserPreferencesState

object NotificationHelper {

  const val EXTRA_REMINDER_ID = "extra_reminder_id"

  private const val CH_SOUND_VIB = "celebrate_ch_sound_vib"
  private const val CH_SOUND_NOVIB = "celebrate_ch_sound_novib"
  private const val CH_NOSOUND_VIB = "celebrate_ch_nosound_vib"
  private const val CH_SILENT = "celebrate_ch_silent"

  fun channelIdFor(prefs: UserPreferencesState): String {
    return when {
      prefs.soundEnabled && prefs.vibrationEnabled -> CH_SOUND_VIB
      prefs.soundEnabled && !prefs.vibrationEnabled -> CH_SOUND_NOVIB
      !prefs.soundEnabled && prefs.vibrationEnabled -> CH_NOSOUND_VIB
      else -> CH_SILENT
    }
  }

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val name = context.getString(R.string.notification_channel_celebration_name)
    val desc = context.getString(R.string.notification_channel_celebration_desc)
    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    val audioAttrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_NOTIFICATION)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()

    val channels = listOf(
      NotificationChannel(CH_SOUND_VIB, name, NotificationManager.IMPORTANCE_HIGH).apply {
        description = desc
        enableVibration(true)
        vibrationPattern = longArrayOf(0, 220, 120, 220)
        setSound(defaultSoundUri, audioAttrs)
      },
      NotificationChannel(CH_SOUND_NOVIB, "$name (No Vibration)", NotificationManager.IMPORTANCE_HIGH).apply {
        description = desc
        enableVibration(false)
        setSound(defaultSoundUri, audioAttrs)
      },
      NotificationChannel(CH_NOSOUND_VIB, "$name (Vibrate Only)", NotificationManager.IMPORTANCE_HIGH).apply {
        description = desc
        enableVibration(true)
        vibrationPattern = longArrayOf(0, 220, 120, 220)
        setSound(null, null)
      },
      NotificationChannel(
        CH_SILENT,
        context.getString(R.string.notification_channel_silent_name),
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = context.getString(R.string.notification_channel_silent_desc)
        enableVibration(false)
        setSound(null, null)
      },
    )
    manager.createNotificationChannels(channels)
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun postReminderNotification(
    context: Context,
    notificationId: Int,
    reminderId: Long,
    title: String,
    body: String,
    prefs: UserPreferencesState,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannels(context)

    val tapIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      if (reminderId > 0L) {
        putExtra(EXTRA_REMINDER_ID, reminderId)
      }
    }
    val contentIntent = PendingIntent.getActivity(
      context,
      notificationId,
      tapIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val builder = NotificationCompat.Builder(context, channelIdFor(prefs))
      .setSmallIcon(R.drawable.ic_notification_bell)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(contentIntent)

    if (!prefs.soundEnabled) {
      builder.setSilent(true)
    }

    runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }
  }
}
