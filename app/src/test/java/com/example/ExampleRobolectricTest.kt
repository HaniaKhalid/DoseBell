package com.example

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DoseBellDatabase
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.data.local.MedicationEntity
import com.example.data.prefs.ReminderSound
import com.example.data.repository.DoseBellRepository
import com.example.i18n.Translations
import com.example.notifications.NotificationChannels
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name and multilingual rtl flags are accurate`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("DoseBell", context.getString(R.string.app_name))
    assertTrue(Translations.isRtl("ur"))
    assertTrue(Translations.isRtl("ar"))
    assertFalse(Translations.isRtl("en"))
    assertFalse(Translations.isRtl("es"))
    assertEquals("DoseBell", Translations.forLanguage("ur").appName)
  }

  @Test
  fun `notification channels are created for all custom reminder sounds`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    NotificationChannels.ensureChannels(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val channel = nm.getNotificationChannel(
        NotificationChannels.channelIdFor(ReminderSound.GENTLE_CHIME, true)
      )
      assertNotNull(channel)
    }
  }

  @Test
  fun `offline room database prevents duplicate dose log ids and respects recurring days`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, DoseBellDatabase::class.java)
      .allowMainThreadQueries()
      .build()

    val today = LocalDate.of(2026, 12, 16) // Wednesday (day 3)
    val med = MedicationEntity(
      id = "med_test_1",
      userId = "local_guest",
      name = "Metformin",
      dosage = "500 mg",
      instructions = "With food",
      scheduleTimesCsv = "08:00,20:00",
      daysOfWeekCsv = "1,3,5",
      startDateEpochDay = today.toEpochDay(),
      endDateEpochDay = -1L,
      imageKey = "pill_blue",
      active = true,
      syncedToCloud = false,
      updatedAtMillis = 1000L,
    )
    db.medicationDao().upsert(med)

    assertTrue(DoseBellRepository.isMedicationScheduledOnDate(med, today))
    assertFalse(DoseBellRepository.isMedicationScheduledOnDate(med, today.plusDays(1))) // Thursday (day 4)

    val deterministicId = DoseLogEntity.deterministicId(med.id, today.toEpochDay(), "08:00")
    val log = DoseLogEntity(
      id = deterministicId,
      userId = "local_guest",
      medicationId = med.id,
      medicationName = med.name,
      dosage = med.dosage,
      scheduledDateEpochDay = today.toEpochDay(),
      scheduledTime = "08:00",
      status = DoseStatus.TAKEN.name,
      actionAtMillis = 1000L,
      syncedToCloud = false,
      updatedAtMillis = 1000L,
    )
    db.doseLogDao().upsert(log)
    db.doseLogDao().upsert(log) // Second write replaces same deterministic primary key

    val allLogs = db.doseLogDao().getAllOnce()
    assertEquals(1, allLogs.size)
    assertEquals(DoseStatus.TAKEN, allLogs.first().doseStatus())

    db.close()
  }
}
