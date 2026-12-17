package com.example.data.repository

import com.example.data.local.DoseLogDao
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.data.local.MedicationDao
import com.example.data.local.MedicationEntity
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.remote.CaregiverLinkStatus
import com.example.data.remote.CloudSyncRepository
import com.example.notifications.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

sealed interface DoseActionOutcome {
  data object Recorded : DoseActionOutcome
  data object AlreadyConfirmed : DoseActionOutcome
}

class DoseBellRepository(
  private val medicationDao: MedicationDao,
  private val doseLogDao: DoseLogDao,
  private val cloudSyncRepository: CloudSyncRepository,
  private val reminderScheduler: ReminderScheduler,
  private val preferencesRepository: UserPreferencesRepository,
) {
  fun observeMedications(): Flow<List<MedicationEntity>> = medicationDao.observeAll()

  fun observeMedication(id: String): Flow<MedicationEntity?> = medicationDao.observeById(id)

  fun observeAllDoseLogs(): Flow<List<DoseLogEntity>> = doseLogDao.observeAll()

  fun observeDoseLogsForDay(epochDay: Long): Flow<List<DoseLogEntity>> = doseLogDao.observeForDay(epochDay)

  fun observeDoseLogsBetween(startDay: Long, endDay: Long): Flow<List<DoseLogEntity>> =
    doseLogDao.observeBetweenDays(startDay, endDay)

  suspend fun seedDemoMedicationsIfEmpty() {
    val prefs = preferencesRepository.preferencesFlow.first()
    if (prefs.sampleDataSeeded) return
    val existing = medicationDao.getAllOnce()
    if (existing.isNotEmpty()) {
      preferencesRepository.markSampleDataSeeded()
      return
    }
    val today = LocalDate.now().toEpochDay()
    val nowMillis = System.currentTimeMillis()
    val uid = Firebase.auth.currentUser?.uid ?: "local_guest"

    val demoMeds = listOf(
      MedicationEntity(
        id = "demo_metformin",
        userId = uid,
        name = "Metformin",
        dosage = "500 mg tablet (as prescribed)",
        instructions = "Take with breakfast and dinner with a full glass of water.",
        scheduleTimesCsv = "08:00,20:00",
        daysOfWeekCsv = "1,2,3,4,5,6,7",
        startDateEpochDay = today - 7,
        endDateEpochDay = -1L,
        imageKey = "pill_blue",
        active = true,
        syncedToCloud = false,
        updatedAtMillis = nowMillis,
      ),
      MedicationEntity(
        id = "demo_amlodipine",
        userId = uid,
        name = "Amlodipine",
        dosage = "5 mg once daily (as prescribed)",
        instructions = "Take in the morning at the same time each day.",
        scheduleTimesCsv = "09:00",
        daysOfWeekCsv = "1,2,3,4,5,6,7",
        startDateEpochDay = today - 14,
        endDateEpochDay = -1L,
        imageKey = "capsule_lavender",
        active = true,
        syncedToCloud = false,
        updatedAtMillis = nowMillis,
      ),
      MedicationEntity(
        id = "demo_vitamin_d",
        userId = uid,
        name = "Vitamin D3",
        dosage = "1000 IU softgel (as prescribed)",
        instructions = "Take after your midday meal.",
        scheduleTimesCsv = "13:00",
        daysOfWeekCsv = "1,3,5,7",
        startDateEpochDay = today - 10,
        endDateEpochDay = -1L,
        imageKey = "softgel_mint",
        active = true,
        syncedToCloud = false,
        updatedAtMillis = nowMillis,
      ),
    )

    medicationDao.upsertAll(demoMeds)

    // Pre-populate realistic recent history logs for yesterday & 2 days ago
    val yesterday = today - 1
    val twoDaysAgo = today - 2
    val sampleLogs = listOf(
      DoseLogEntity(
        id = DoseLogEntity.deterministicId("demo_metformin", twoDaysAgo, "08:00"),
        userId = uid,
        medicationId = "demo_metformin",
        medicationName = "Metformin",
        dosage = "500 mg tablet (as prescribed)",
        scheduledDateEpochDay = twoDaysAgo,
        scheduledTime = "08:00",
        status = DoseStatus.TAKEN.name,
        actionAtMillis = nowMillis - 172_800_000L,
        syncedToCloud = false,
        updatedAtMillis = nowMillis,
      ),
      DoseLogEntity(
        id = DoseLogEntity.deterministicId("demo_metformin", twoDaysAgo, "20:00"),
        userId = uid,
        medicationId = "demo_metformin",
        medicationName = "Metformin",
        dosage = "500 mg tablet (as prescribed)",
        scheduledDateEpochDay = twoDaysAgo,
        scheduledTime = "20:00",
        status = DoseStatus.SKIPPED.name,
        actionAtMillis = nowMillis - 130_000_000L,
        syncedToCloud = false,
        updatedAtMillis = nowMillis,
      ),
      DoseLogEntity(
        id = DoseLogEntity.deterministicId("demo_amlodipine", yesterday, "09:00"),
        userId = uid,
        medicationId = "demo_amlodipine",
        medicationName = "Amlodipine",
        dosage = "5 mg once daily (as prescribed)",
        scheduledDateEpochDay = yesterday,
        scheduledTime = "09:00",
        status = DoseStatus.TAKEN.name,
        actionAtMillis = nowMillis - 86_400_000L,
        syncedToCloud = false,
        updatedAtMillis = nowMillis,
      ),
      DoseLogEntity(
        id = DoseLogEntity.deterministicId("demo_metformin", yesterday, "20:00"),
        userId = uid,
        medicationId = "demo_metformin",
        medicationName = "Metformin",
        dosage = "500 mg tablet (as prescribed)",
        scheduledDateEpochDay = yesterday,
        scheduledTime = "20:00",
        status = DoseStatus.MISSED.name,
        actionAtMillis = 0L,
        syncedToCloud = false,
        updatedAtMillis = nowMillis,
      ),
    )
    doseLogDao.upsertAll(sampleLogs)
    preferencesRepository.markSampleDataSeeded()
    rescheduleAllActiveReminders()
  }

  suspend fun saveMedication(
    id: String?,
    name: String,
    dosage: String,
    instructions: String,
    scheduleTimes: List<String>,
    daysOfWeek: List<Int>,
    startDateEpochDay: Long,
    endDateEpochDay: Long,
    imageKey: String,
    active: Boolean,
  ): MedicationEntity {
    val medId = id?.takeIf { it.isNotBlank() }
      ?: ("med_" + UUID.randomUUID().toString().replace("-", "").take(12))
    val uid = Firebase.auth.currentUser?.uid ?: "local_guest"
    val now = System.currentTimeMillis()
    val sortedTimes = scheduleTimes.distinct().sorted()
    val sortedDays = daysOfWeek.distinct().sorted()
    val entity = MedicationEntity(
      id = medId,
      userId = uid,
      name = name.trim(),
      dosage = dosage.trim(),
      instructions = instructions.trim(),
      scheduleTimesCsv = sortedTimes.joinToString(","),
      daysOfWeekCsv = sortedDays.joinToString(","),
      startDateEpochDay = startDateEpochDay,
      endDateEpochDay = endDateEpochDay,
      imageKey = imageKey,
      active = active,
      syncedToCloud = false,
      updatedAtMillis = now,
    )
    medicationDao.upsert(entity)
    rescheduleAllActiveReminders()
    trySyncMedicationIfEnabled(entity)
    return entity
  }

  suspend fun toggleMedicationActive(medicationId: String, active: Boolean) {
    val existing = medicationDao.getByIdOnce(medicationId) ?: return
    val updated = existing.copy(
      active = active,
      syncedToCloud = false,
      updatedAtMillis = System.currentTimeMillis(),
    )
    medicationDao.upsert(updated)
    rescheduleAllActiveReminders()
    trySyncMedicationIfEnabled(updated)
  }

  suspend fun deleteMedication(medicationId: String) {
    reminderScheduler.cancelMedicationAlarms(medicationId)
    medicationDao.deleteById(medicationId)
    doseLogDao.deleteByMedicationId(medicationId)
    val prefs = preferencesRepository.preferencesFlow.first()
    if (prefs.cloudBackupEnabled && Firebase.auth.currentUser != null) {
      cloudSyncRepository.deleteMedicationFromCloud(medicationId)
    }
  }

  suspend fun acknowledgeDose(
    medication: MedicationEntity,
    epochDay: Long,
    scheduledTime: String,
    newStatus: DoseStatus,
  ): DoseActionOutcome {
    val logId = DoseLogEntity.deterministicId(medication.id, epochDay, scheduledTime)
    val existing = doseLogDao.getByIdOnce(logId)
    // Prevent accidental duplicate confirmation if already marked TAKEN
    if (existing != null && existing.doseStatus() == DoseStatus.TAKEN && newStatus == DoseStatus.TAKEN) {
      return DoseActionOutcome.AlreadyConfirmed
    }
    val uid = Firebase.auth.currentUser?.uid ?: "local_guest"
    val now = System.currentTimeMillis()
    val log = DoseLogEntity(
      id = logId,
      userId = uid,
      medicationId = medication.id,
      medicationName = medication.name,
      dosage = medication.dosage,
      scheduledDateEpochDay = epochDay,
      scheduledTime = scheduledTime,
      status = newStatus.name,
      actionAtMillis = if (newStatus == DoseStatus.TAKEN || newStatus == DoseStatus.SKIPPED) now else 0L,
      syncedToCloud = false,
      updatedAtMillis = now,
    )
    doseLogDao.upsert(log)
    trySyncDoseLogIfEnabled(log)
    return DoseActionOutcome.Recorded
  }

  suspend fun markPastUnconfirmedDosesMissed() {
    val today = LocalDate.now()
    val todayEpoch = today.toEpochDay()
    val nowTime = LocalTime.now()
    val meds = medicationDao.getActiveOnce()
    val existingLogs = doseLogDao.getAllOnce().associateBy { it.id }
    val uid = Firebase.auth.currentUser?.uid ?: "local_guest"
    val toInsert = mutableListOf<DoseLogEntity>()

    // Check today's scheduled times that are more than 60 minutes past due
    for (med in meds) {
      if (!isMedicationScheduledOnDate(med, today)) continue
      for (timeStr in med.scheduleTimes()) {
        val scheduled = runCatching { LocalTime.parse(timeStr) }.getOrNull() ?: continue
        if (scheduled.plusMinutes(60).isBefore(nowTime)) {
          val logId = DoseLogEntity.deterministicId(med.id, todayEpoch, timeStr)
          if (!existingLogs.containsKey(logId)) {
            toInsert.add(
              DoseLogEntity(
                id = logId,
                userId = uid,
                medicationId = med.id,
                medicationName = med.name,
                dosage = med.dosage,
                scheduledDateEpochDay = todayEpoch,
                scheduledTime = timeStr,
                status = DoseStatus.MISSED.name,
                actionAtMillis = 0L,
                syncedToCloud = false,
                updatedAtMillis = System.currentTimeMillis(),
              )
            )
          }
        }
      }
    }
    if (toInsert.isNotEmpty()) {
      doseLogDao.upsertAll(toInsert)
    }
  }

  suspend fun rescheduleAllActiveReminders() {
    val meds = medicationDao.getActiveOnce()
    reminderScheduler.rescheduleAll(meds)
  }

  suspend fun syncWithCloudIfSignedIn(prefs: UserPreferences): Result<Int> {
    val user = Firebase.auth.currentUser
      ?: return Result.failure(IllegalStateException("Sign in with Google to sync with cloud"))
    val uid = user.uid
    if (!prefs.cloudBackupEnabled) return Result.success(0)

    medicationDao.reassignOwner(uid)
    doseLogDao.reassignOwner(uid)

    cloudSyncRepository.upsertUserProfile(prefs)

    val linksResult = runCatching {
      cloudSyncRepository.observeCaregiverLinksAsPatient(uid).first()
    }.getOrDefault(emptyList())

    val activeLinks = linksResult.filter { it.linkStatus() == CaregiverLinkStatus.ACTIVE }
    val viewerUids = activeLinks.filter { it.canViewSchedule || it.canReceiveMissedAlerts }.map { it.caregiverUid }.distinct()
    val editorUids = activeLinks.filter { it.canManageReminders }.map { it.caregiverUid }.distinct()

    var syncedCount = 0
    val localMeds = medicationDao.getAllOnce()
    for (med in localMeds) {
      val res = cloudSyncRepository.syncMedicationToCloud(med, viewerUids, editorUids)
      if (res.isSuccess) {
        medicationDao.upsert(med.copy(userId = uid, syncedToCloud = true))
        syncedCount++
      }
    }

    val localLogs = doseLogDao.getAllOnce()
    for (log in localLogs) {
      val res = cloudSyncRepository.syncDoseLogToCloud(log, viewerUids)
      if (res.isSuccess) {
        doseLogDao.upsert(log.copy(userId = uid, syncedToCloud = true))
        syncedCount++
      }
    }

    // Pull remote medications created by a caregiver or another device
    val remoteMeds = cloudSyncRepository.fetchOwnMedicationsOnce().getOrDefault(emptyList())
    val localMap = medicationDao.getAllOnce().associateBy { it.id }
    val mergedRemote = remoteMeds.mapNotNull { doc ->
      val remoteUpdated = doc.updatedAt?.toDate()?.time ?: 0L
      val local = localMap[doc.id]
      if (local == null || remoteUpdated > local.updatedAtMillis) {
        MedicationEntity(
          id = doc.id,
          userId = doc.userId,
          name = doc.name,
          dosage = doc.dosage,
          instructions = doc.instructions,
          scheduleTimesCsv = doc.scheduleTimes.joinToString(","),
          daysOfWeekCsv = doc.daysOfWeek.joinToString(","),
          startDateEpochDay = doc.startDateEpochDay,
          endDateEpochDay = doc.endDateEpochDay,
          imageKey = if (local?.imageKey?.startsWith("file:") == true) local.imageKey else doc.imageKey,
          active = doc.active,
          syncedToCloud = true,
          updatedAtMillis = remoteUpdated.coerceAtLeast(System.currentTimeMillis()),
        )
      } else null
    }
    if (mergedRemote.isNotEmpty()) {
      medicationDao.upsertAll(mergedRemote)
      rescheduleAllActiveReminders()
    }

    return Result.success(syncedCount)
  }

  private suspend fun trySyncMedicationIfEnabled(med: MedicationEntity) {
    val prefs = preferencesRepository.preferencesFlow.first()
    val uid = Firebase.auth.currentUser?.uid ?: return
    if (!prefs.cloudBackupEnabled) return
    val links = runCatching {
      cloudSyncRepository.observeCaregiverLinksAsPatient(uid).first()
    }.getOrDefault(emptyList()).filter { it.linkStatus() == CaregiverLinkStatus.ACTIVE }
    val viewers = links.filter { it.canViewSchedule || it.canReceiveMissedAlerts }.map { it.caregiverUid }.distinct()
    val editors = links.filter { it.canManageReminders }.map { it.caregiverUid }.distinct()
    val res = cloudSyncRepository.syncMedicationToCloud(med, viewers, editors)
    if (res.isSuccess) {
      medicationDao.upsert(med.copy(syncedToCloud = true))
    }
  }

  private suspend fun trySyncDoseLogIfEnabled(log: DoseLogEntity) {
    val prefs = preferencesRepository.preferencesFlow.first()
    val uid = Firebase.auth.currentUser?.uid ?: return
    if (!prefs.cloudBackupEnabled) return
    val links = runCatching {
      cloudSyncRepository.observeCaregiverLinksAsPatient(uid).first()
    }.getOrDefault(emptyList()).filter { it.linkStatus() == CaregiverLinkStatus.ACTIVE }
    val viewers = links.filter { it.canViewSchedule || it.canReceiveMissedAlerts }.map { it.caregiverUid }.distinct()
    val res = cloudSyncRepository.syncDoseLogToCloud(log, viewers)
    if (res.isSuccess) {
      doseLogDao.upsert(log.copy(syncedToCloud = true))
    }
  }

  suspend fun clearAllLocalData() {
    val meds = medicationDao.getAllOnce()
    meds.forEach { reminderScheduler.cancelMedicationAlarms(it.id) }
    medicationDao.deleteAll()
    doseLogDao.deleteAll()
  }

  companion object {
    fun isMedicationScheduledOnDate(med: MedicationEntity, date: LocalDate): Boolean {
      if (!med.active) return false
      val epoch = date.toEpochDay()
      if (epoch < med.startDateEpochDay) return false
      if (med.endDateEpochDay >= 0L && epoch > med.endDateEpochDay) return false
      return date.dayOfWeek.value in med.daysOfWeek()
    }
  }
}
