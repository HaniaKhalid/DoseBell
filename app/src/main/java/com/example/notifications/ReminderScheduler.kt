package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.MedicationEntity
import com.example.data.repository.DoseBellRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class ReminderScheduler(private val context: Context) {

  private val alarmManager: AlarmManager?
    get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

  fun rescheduleAll(medications: List<MedicationEntity>) {
    for (med in medications) {
      cancelMedicationAlarms(med.id)
      if (med.active) {
        for ((index, timeStr) in med.scheduleTimes().withIndex()) {
          scheduleNextOccurrence(med, timeStr, index)
        }
      }
    }
  }

  fun scheduleNextOccurrence(med: MedicationEntity, timeStr: String, slotIndex: Int) {
    val parsedTime = runCatching { LocalTime.parse(timeStr) }.getOrNull() ?: return
    val now = LocalDateTime.now()
    val today = now.toLocalDate()

    var targetDate: LocalDate? = null
    for (offset in 0L..14L) {
      val candidateDate = today.plusDays(offset)
      if (!DoseBellRepository.isMedicationScheduledOnDate(med, candidateDate)) continue
      val candidateDateTime = LocalDateTime.of(candidateDate, parsedTime)
      if (candidateDateTime.isAfter(now.plusSeconds(15))) {
        targetDate = candidateDate
        break
      }
    }
    if (targetDate == null) return

    val triggerMillis = LocalDateTime.of(targetDate, parsedTime)
      .atZone(ZoneId.systemDefault())
      .toInstant()
      .toEpochMilli()

    val requestCode = requestCodeFor(med.id, slotIndex)
    val intent = Intent(context, DoseBellReminderReceiver::class.java).apply {
      action = DoseBellReminderReceiver.ACTION_TRIGGER_REMINDER
      putExtra(DoseBellReminderReceiver.EXTRA_MED_ID, med.id)
      putExtra(DoseBellReminderReceiver.EXTRA_MED_NAME, med.name)
      putExtra(DoseBellReminderReceiver.EXTRA_DOSAGE, med.dosage)
      putExtra(DoseBellReminderReceiver.EXTRA_INSTRUCTIONS, med.instructions)
      putExtra(DoseBellReminderReceiver.EXTRA_SCHEDULED_TIME, timeStr)
      putExtra(DoseBellReminderReceiver.EXTRA_EPOCH_DAY, targetDate.toEpochDay())
      putExtra(DoseBellReminderReceiver.EXTRA_SLOT_INDEX, slotIndex)
    }

    val pendingIntent = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    scheduleExactOrFallback(triggerMillis, pendingIntent)
  }

  fun scheduleSnooze(
    medId: String,
    medName: String,
    dosage: String,
    instructions: String,
    scheduledTime: String,
    epochDay: Long,
    minutes: Long = 10L,
  ) {
    val triggerMillis = System.currentTimeMillis() + minutes * 60_000L
    val requestCode = ("snooze_${medId}_$scheduledTime").hashCode()
    val intent = Intent(context, DoseBellReminderReceiver::class.java).apply {
      action = DoseBellReminderReceiver.ACTION_TRIGGER_REMINDER
      putExtra(DoseBellReminderReceiver.EXTRA_MED_ID, medId)
      putExtra(DoseBellReminderReceiver.EXTRA_MED_NAME, medName)
      putExtra(DoseBellReminderReceiver.EXTRA_DOSAGE, dosage)
      putExtra(DoseBellReminderReceiver.EXTRA_INSTRUCTIONS, instructions)
      putExtra(DoseBellReminderReceiver.EXTRA_SCHEDULED_TIME, scheduledTime)
      putExtra(DoseBellReminderReceiver.EXTRA_EPOCH_DAY, epochDay)
      putExtra(DoseBellReminderReceiver.EXTRA_SLOT_INDEX, -1)
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    scheduleExactOrFallback(triggerMillis, pendingIntent)
  }

  fun cancelMedicationAlarms(medicationId: String) {
    val am = alarmManager ?: return
    for (slotIndex in 0 until 12) {
      val intent = Intent(context, DoseBellReminderReceiver::class.java).apply {
        action = DoseBellReminderReceiver.ACTION_TRIGGER_REMINDER
      }
      val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCodeFor(medicationId, slotIndex),
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
      )
      if (pendingIntent != null) {
        am.cancel(pendingIntent)
        pendingIntent.cancel()
      }
    }
  }

  private fun scheduleExactOrFallback(triggerMillis: Long, pendingIntent: PendingIntent) {
    val am = alarmManager ?: return
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (am.canScheduleExactAlarms()) {
          am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        } else {
          am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        }
      } else {
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
      }
    } catch (_: SecurityException) {
      am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
    }
  }

  companion object {
    fun requestCodeFor(medId: String, slotIndex: Int): Int =
      ("${medId}_slot_$slotIndex").hashCode()
  }
}
