package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.data.local.MedicationEntity
import com.example.data.prefs.ReminderSound
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.DoseActionOutcome
import com.example.data.repository.DoseBellRepository
import com.example.i18n.Translations
import com.example.notifications.ReminderScheduler
import com.example.voice.VoiceReminderHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class ScheduledDoseItem(
  val medication: MedicationEntity,
  val epochDay: Long,
  val scheduledTime: String,
  val status: DoseStatus,
  val actionAtMillis: Long = 0L,
)

data class DashboardSummary(
  val todayItems: List<ScheduledDoseItem> = emptyList(),
  val nextDose: ScheduledDoseItem? = null,
  val takenCount: Int = 0,
  val upcomingCount: Int = 0,
  val missedCount: Int = 0,
  val skippedCount: Int = 0,
  val totalTodayCount: Int = 0,
)

sealed interface UiFeedbackEvent {
  data class Message(val text: String) : UiFeedbackEvent
}

class DoseBellViewModel(
  private val repository: DoseBellRepository,
  private val preferencesRepository: UserPreferencesRepository,
  private val reminderScheduler: ReminderScheduler,
  private val voiceReminderHelper: VoiceReminderHelper,
) : ViewModel() {

  val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

  val medications: StateFlow<List<MedicationEntity>> = repository.observeMedications()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val allDoseLogs: StateFlow<List<DoseLogEntity>> = repository.observeAllDoseLogs()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  private val _isSyncing = MutableStateFlow(false)
  val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

  private val _feedback = MutableSharedFlow<UiFeedbackEvent>()
  val feedback: SharedFlow<UiFeedbackEvent> = _feedback.asSharedFlow()

  val dashboardSummary: StateFlow<DashboardSummary> = combine(
    medications,
    allDoseLogs,
  ) { meds, logs ->
    buildTodaySummary(meds, logs)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DashboardSummary())

  init {
    viewModelScope.launch {
      repository.seedDemoMedicationsIfEmpty()
      repository.markPastUnconfirmedDosesMissed()
    }
  }

  private fun buildTodaySummary(
    meds: List<MedicationEntity>,
    logs: List<DoseLogEntity>,
  ): DashboardSummary {
    val today = LocalDate.now()
    val todayEpoch = today.toEpochDay()
    val nowTime = LocalTime.now()
    val todayLogsById = logs
      .filter { it.scheduledDateEpochDay == todayEpoch }
      .associateBy { it.id }

    val items = mutableListOf<ScheduledDoseItem>()
    for (med in meds) {
      if (!DoseBellRepository.isMedicationScheduledOnDate(med, today)) continue
      for (timeStr in med.scheduleTimes()) {
        val logId = DoseLogEntity.deterministicId(med.id, todayEpoch, timeStr)
        val log = todayLogsById[logId]
        val parsed = runCatching { LocalTime.parse(timeStr) }.getOrNull()
        val inferredStatus = when {
          log != null -> log.doseStatus()
          parsed != null && parsed.plusMinutes(60).isBefore(nowTime) -> DoseStatus.MISSED
          else -> DoseStatus.PENDING
        }
        items.add(
          ScheduledDoseItem(
            medication = med,
            epochDay = todayEpoch,
            scheduledTime = timeStr,
            status = inferredStatus,
            actionAtMillis = log?.actionAtMillis ?: 0L,
          )
        )
      }
    }

    val sorted = items.sortedBy { it.scheduledTime }
    val nextDose = sorted.firstOrNull { it.status == DoseStatus.PENDING }
      ?: sorted.firstOrNull { it.status == DoseStatus.MISSED }

    return DashboardSummary(
      todayItems = sorted,
      nextDose = nextDose,
      takenCount = sorted.count { it.status == DoseStatus.TAKEN },
      upcomingCount = sorted.count { it.status == DoseStatus.PENDING },
      missedCount = sorted.count { it.status == DoseStatus.MISSED },
      skippedCount = sorted.count { it.status == DoseStatus.SKIPPED },
      totalTodayCount = sorted.size,
    )
  }

  fun acknowledgeDose(item: ScheduledDoseItem, status: DoseStatus) {
    viewModelScope.launch {
      val strings = Translations.forLanguage(preferences.value.languageCode)
      val outcome = repository.acknowledgeDose(
        medication = item.medication,
        epochDay = item.epochDay,
        scheduledTime = item.scheduledTime,
        newStatus = status,
      )
      val msg = when {
        outcome == DoseActionOutcome.AlreadyConfirmed -> strings.duplicateConfirmedMsg
        status == DoseStatus.TAKEN -> strings.doseRecordedMsg
        status == DoseStatus.SKIPPED -> strings.doseSkippedMsg
        else -> strings.doseRecordedMsg
      }
      _feedback.emit(UiFeedbackEvent.Message(msg))
    }
  }

  fun snoozeReminder(item: ScheduledDoseItem) {
    viewModelScope.launch {
      reminderScheduler.scheduleSnooze(
        medId = item.medication.id,
        medName = item.medication.name,
        dosage = item.medication.dosage,
        instructions = item.medication.instructions,
        scheduledTime = item.scheduledTime,
        epochDay = item.epochDay,
        minutes = 10L,
      )
      _feedback.emit(UiFeedbackEvent.Message(Translations.forLanguage(preferences.value.languageCode).snooze10MinBtn))
    }
  }

  fun speakReminder(medName: String, dosage: String) {
    val prefs = preferences.value
    val strings = Translations.forLanguage(prefs.languageCode)
    val phrase = strings.voicePhraseTemplate(medName, dosage)
    voiceReminderHelper.speak(
      message = phrase,
      languageCode = prefs.languageCode,
      speechRate = prefs.voiceSpeechRate,
      volume = prefs.voiceVolume,
    )
  }

  fun speakTestPhrase() {
    val prefs = preferences.value
    val strings = Translations.forLanguage(prefs.languageCode)
    val phrase = strings.voicePhraseTemplate("DoseBell", "10 mg")
    voiceReminderHelper.speak(
      message = phrase,
      languageCode = prefs.languageCode,
      speechRate = prefs.voiceSpeechRate,
      volume = prefs.voiceVolume,
    )
  }

  fun saveMedication(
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
    onSaved: (MedicationEntity) -> Unit = {},
  ) {
    viewModelScope.launch {
      val saved = repository.saveMedication(
        id = id,
        name = name,
        dosage = dosage,
        instructions = instructions,
        scheduleTimes = scheduleTimes,
        daysOfWeek = daysOfWeek,
        startDateEpochDay = startDateEpochDay,
        endDateEpochDay = endDateEpochDay,
        imageKey = imageKey,
        active = active,
      )
      onSaved(saved)
    }
  }

  fun toggleMedicationActive(medicationId: String, active: Boolean) {
    viewModelScope.launch {
      repository.toggleMedicationActive(medicationId, active)
    }
  }

  fun deleteMedication(medicationId: String, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      repository.deleteMedication(medicationId)
      onDeleted()
    }
  }

  fun completeOnboarding(guestMode: Boolean) {
    viewModelScope.launch {
      preferencesRepository.updateOnboarding(completed = true, guestMode = guestMode)
    }
  }

  fun setLanguage(code: String) {
    viewModelScope.launch {
      preferencesRepository.setLanguage(code)
      syncPrefsIfSignedIn()
    }
  }

  fun setAccessibilityMode(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setAccessibilityMode(enabled)
      syncPrefsIfSignedIn()
    }
  }

  fun setHighContrast(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setHighContrast(enabled)
      syncPrefsIfSignedIn()
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch {
      preferencesRepository.setThemeMode(mode)
    }
  }

  fun setVoiceSettings(enabled: Boolean, speechRate: Float, volume: Float) {
    viewModelScope.launch {
      preferencesRepository.setVoiceSettings(enabled, speechRate, volume)
    }
  }

  fun setReminderSound(sound: ReminderSound, vibrationEnabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setReminderSound(sound, vibrationEnabled)
    }
  }

  fun setDisplayName(name: String) {
    viewModelScope.launch {
      preferencesRepository.setDisplayName(name)
      syncPrefsIfSignedIn()
    }
  }

  fun setCloudBackupEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setCloudBackupEnabled(enabled)
      if (enabled) {
        syncNow()
      }
    }
  }

  fun syncNow() {
    viewModelScope.launch {
      _isSyncing.value = true
      val prefs = preferencesRepository.preferencesFlow.first()
      val res = repository.syncWithCloudIfSignedIn(prefs)
      _isSyncing.value = false
      res.fold(
        onSuccess = { count ->
          _feedback.emit(UiFeedbackEvent.Message("Synced $count records safely."))
        },
        onFailure = { err ->
          _feedback.emit(UiFeedbackEvent.Message(err.localizedMessage ?: "Offline — will sync when signed in & online."))
        }
      )
    }
  }

  private suspend fun syncPrefsIfSignedIn() {
    val prefs = preferencesRepository.preferencesFlow.first()
    if (prefs.cloudBackupEnabled) {
      repository.syncWithCloudIfSignedIn(prefs)
    }
  }

  fun clearLocalData() {
    viewModelScope.launch {
      repository.clearAllLocalData()
      _feedback.emit(UiFeedbackEvent.Message("Local schedule data cleared."))
    }
  }
}

class DoseBellViewModelFactory(
  private val repository: DoseBellRepository,
  private val preferencesRepository: UserPreferencesRepository,
  private val reminderScheduler: ReminderScheduler,
  private val voiceReminderHelper: VoiceReminderHelper,
) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(DoseBellViewModel::class.java)) {
      return DoseBellViewModel(
        repository = repository,
        preferencesRepository = preferencesRepository,
        reminderScheduler = reminderScheduler,
        voiceReminderHelper = voiceReminderHelper,
      ) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
  }
}
