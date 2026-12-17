package com.example.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.DoseBellApp
import com.example.MainActivity
import com.example.R
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DoseBellReminderReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val app = context.applicationContext as? DoseBellApp ?: return
    val action = intent.action ?: return
    val medId = intent.getStringExtra(EXTRA_MED_ID) ?: return
    val scheduledTime = intent.getStringExtra(EXTRA_SCHEDULED_TIME) ?: return
    val epochDay = intent.getLongExtra(EXTRA_EPOCH_DAY, 0L)
    val notifId = ("${medId}_${epochDay}_$scheduledTime").hashCode()

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        when (action) {
          ACTION_TRIGGER_REMINDER -> {
            val med = app.database.medicationDao().getByIdOnce(medId)
            val medName = med?.name ?: intent.getStringExtra(EXTRA_MED_NAME) ?: "Medication"
            val dosage = med?.dosage ?: intent.getStringExtra(EXTRA_DOSAGE) ?: ""
            val instructions = med?.instructions ?: intent.getStringExtra(EXTRA_INSTRUCTIONS) ?: ""

            val slotIndex = intent.getIntExtra(EXTRA_SLOT_INDEX, -1)
            if (med != null && med.active && slotIndex >= 0) {
              app.reminderScheduler.scheduleNextOccurrence(med, scheduledTime, slotIndex)
            }

            val logId = DoseLogEntity.deterministicId(medId, epochDay, scheduledTime)
            val existingLog = app.database.doseLogDao().getByIdOnce(logId)
            if (existingLog?.doseStatus() == DoseStatus.TAKEN || existingLog?.doseStatus() == DoseStatus.SKIPPED) {
              return@launch
            }

            val prefs = app.preferencesRepository.preferencesFlow.first()
            NotificationChannels.ensureChannels(context)
            val channelId = NotificationChannels.channelIdFor(prefs.reminderSound, prefs.vibrationEnabled)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
              ) == PackageManager.PERMISSION_GRANTED
              if (!granted) return@launch
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
              flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
              putExtra(MainActivity.EXTRA_FROM_NOTIFICATION, true)
              putExtra(MainActivity.EXTRA_MED_ID, medId)
              putExtra(MainActivity.EXTRA_SCHEDULED_TIME, scheduledTime)
              putExtra(MainActivity.EXTRA_EPOCH_DAY, epochDay)
            }
            val openPending = PendingIntent.getActivity(
              context,
              notifId,
              openIntent,
              PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val takenIntent = Intent(context, DoseBellReminderReceiver::class.java).apply {
              this.action = ACTION_MARK_TAKEN
              putExtra(EXTRA_MED_ID, medId)
              putExtra(EXTRA_SCHEDULED_TIME, scheduledTime)
              putExtra(EXTRA_EPOCH_DAY, epochDay)
            }
            val takenPending = PendingIntent.getBroadcast(
              context,
              notifId + 1,
              takenIntent,
              PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val skipIntent = Intent(context, DoseBellReminderReceiver::class.java).apply {
              this.action = ACTION_SKIP_DOSE
              putExtra(EXTRA_MED_ID, medId)
              putExtra(EXTRA_SCHEDULED_TIME, scheduledTime)
              putExtra(EXTRA_EPOCH_DAY, epochDay)
            }
            val skipPending = PendingIntent.getBroadcast(
              context,
              notifId + 2,
              skipIntent,
              PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val contentText = buildString {
              append(dosage)
              append(" • ")
              append(scheduledTime)
              if (instructions.isNotBlank()) {
                append("\n")
                append(instructions)
              }
            }

            val notification = NotificationCompat.Builder(context, channelId)
              .setSmallIcon(R.mipmap.ic_launcher)
              .setContentTitle("DoseBell: $medName")
              .setContentText("$dosage • $scheduledTime")
              .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
              .setPriority(NotificationCompat.PRIORITY_HIGH)
              .setCategory(NotificationCompat.CATEGORY_REMINDER)
              .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
              .setAutoCancel(true)
              .setContentIntent(openPending)
              .setFullScreenIntent(openPending, true)
              .addAction(0, "I Took It", takenPending)
              .addAction(0, "Skip", skipPending)
              .build()

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(notifId, notification)
          }

          ACTION_MARK_TAKEN, ACTION_SKIP_DOSE -> {
            val med = app.database.medicationDao().getByIdOnce(medId)
            if (med != null) {
              val targetStatus = if (action == ACTION_MARK_TAKEN) DoseStatus.TAKEN else DoseStatus.SKIPPED
              app.repository.acknowledgeDose(med, epochDay, scheduledTime, targetStatus)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notifId)
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val ACTION_TRIGGER_REMINDER = "com.example.dosebell.ACTION_TRIGGER_REMINDER"
    const val ACTION_MARK_TAKEN = "com.example.dosebell.ACTION_MARK_TAKEN"
    const val ACTION_SKIP_DOSE = "com.example.dosebell.ACTION_SKIP_DOSE"

    const val EXTRA_MED_ID = "extra_med_id"
    const val EXTRA_MED_NAME = "extra_med_name"
    const val EXTRA_DOSAGE = "extra_dosage"
    const val EXTRA_INSTRUCTIONS = "extra_instructions"
    const val EXTRA_SCHEDULED_TIME = "extra_scheduled_time"
    const val EXTRA_EPOCH_DAY = "extra_epoch_day"
    const val EXTRA_SLOT_INDEX = "extra_slot_index"
  }
}
