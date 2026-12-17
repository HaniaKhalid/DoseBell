package com.example

import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.data.local.MedicationEntity
import com.example.data.prefs.ReminderSound
import com.example.data.repository.DoseBellRepository
import com.example.i18n.Translations
import com.example.notifications.NotificationChannels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExampleUnitTest {
  @Test
  fun multilingual_and_rtl_support_is_correct() {
    assertTrue(Translations.isRtl("ur"))
    assertTrue(Translations.isRtl("ar"))
    assertFalse(Translations.isRtl("en"))
    assertFalse(Translations.isRtl("es"))

    listOf("en", "ur", "ar", "es").forEach { code ->
      val strings = Translations.forLanguage(code)
      assertEquals("DoseBell", strings.appName)
      assertEquals(7, strings.dayShortNames.size)
      assertTrue(strings.voicePhraseTemplate("Metformin", "500 mg").contains("Metformin"))
    }
  }

  @Test
  fun deterministic_dose_log_id_prevents_duplicate_confirmations() {
    val day = LocalDate.of(2026, 12, 16).toEpochDay()
    val id1 = DoseLogEntity.deterministicId("med_1", day, "08:00")
    val id2 = DoseLogEntity.deterministicId("med_1", day, "08:00")
    val id3 = DoseLogEntity.deterministicId("med_1", day, "20:00")

    assertEquals(id1, id2)
    assertNotEquals(id1, id3)
    assertEquals(DoseStatus.PENDING, DoseStatus.fromRaw("UNKNOWN_STATUS"))
    assertEquals(DoseStatus.TAKEN, DoseStatus.fromRaw("TAKEN"))
  }

  @Test
  fun recurring_schedule_date_boundaries_are_enforced() {
    val start = LocalDate.of(2026, 12, 16) // Wednesday (3)
    val end = start.plusDays(3) // Saturday (6)
    val med = MedicationEntity(
      id = "med_1",
      userId = "local_guest",
      name = "Metformin",
      dosage = "500 mg",
      instructions = "",
      scheduleTimesCsv = "08:00,20:00",
      daysOfWeekCsv = "1,3,5", // Mon, Wed, Fri
      startDateEpochDay = start.toEpochDay(),
      endDateEpochDay = end.toEpochDay(),
      imageKey = "pill_blue",
      active = true,
      syncedToCloud = false,
      updatedAtMillis = 0L,
    )

    assertTrue(DoseBellRepository.isMedicationScheduledOnDate(med, start)) // Wed
    assertFalse(DoseBellRepository.isMedicationScheduledOnDate(med, start.plusDays(1))) // Thu
    assertTrue(DoseBellRepository.isMedicationScheduledOnDate(med, start.plusDays(2))) // Fri
    assertFalse(DoseBellRepository.isMedicationScheduledOnDate(med, start.plusDays(5))) // Mon (past endDate)
    assertFalse(DoseBellRepository.isMedicationScheduledOnDate(med.copy(active = false), start))
  }

  @Test
  fun notification_channel_ids_reflect_sound_and_vibration() {
    assertEquals(
      "dosebell_reminders_gentle_chime_vib",
      NotificationChannels.channelIdFor(ReminderSound.GENTLE_CHIME, true)
    )
    assertEquals(
      "dosebell_reminders_silent_vibrate_novib",
      NotificationChannels.channelIdFor(ReminderSound.SILENT_VIBRATE, false)
    )
  }
}
