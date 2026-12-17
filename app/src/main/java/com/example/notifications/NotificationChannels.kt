package com.example.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.example.data.prefs.ReminderSound

object NotificationChannels {
  fun channelIdFor(sound: ReminderSound, vibrationEnabled: Boolean): String {
    val vibTag = if (vibrationEnabled) "vib" else "novib"
    return "dosebell_reminders_${sound.key}_$vibTag"
  }

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val audioAttrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()

    val specs = listOf(
      Triple(ReminderSound.GENTLE_CHIME, "Gentle Chime Reminders", RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)),
      Triple(ReminderSound.SOFT_BELL, "Soft Bell Reminders", RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)),
      Triple(ReminderSound.WARM_HARP, "Warm Alert Reminders", RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)),
      Triple(ReminderSound.SILENT_VIBRATE, "Silent Reminders", null),
    )

    for ((sound, label, soundUri) in specs) {
      for (vib in listOf(true, false)) {
        val id = channelIdFor(sound, vib)
        if (manager.getNotificationChannel(id) != null) continue
        val channel = NotificationChannel(
          id,
          "$label (${if (vib) "Vibrate" else "No Vibrate"})",
          NotificationManager.IMPORTANCE_HIGH
        ).apply {
          description = "Scheduled DoseBell medication reminders"
          lockscreenVisibility = Notification.VISIBILITY_PUBLIC
          enableLights(true)
          enableVibration(vib)
          if (vib) {
            vibrationPattern = longArrayOf(0L, 350L, 200L, 350L)
          }
          if (soundUri != null) {
            setSound(soundUri, audioAttrs)
          } else {
            setSound(null, null)
          }
        }
        manager.createNotificationChannel(channel)
      }
    }
  }
}
