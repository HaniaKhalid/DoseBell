package com.example

import android.app.Application
import com.example.data.local.DoseBellDatabase
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.remote.CloudSyncRepository
import com.example.data.repository.DoseBellRepository
import com.example.notifications.NotificationChannels
import com.example.notifications.ReminderScheduler
import com.example.voice.VoiceReminderHelper

class DoseBellApp : Application() {
  lateinit var database: DoseBellDatabase
    private set
  lateinit var preferencesRepository: UserPreferencesRepository
    private set
  lateinit var cloudSyncRepository: CloudSyncRepository
    private set
  lateinit var repository: DoseBellRepository
    private set
  lateinit var reminderScheduler: ReminderScheduler
    private set
  lateinit var voiceReminderHelper: VoiceReminderHelper
    private set

  override fun onCreate() {
    super.onCreate()
    NotificationChannels.ensureChannels(this)
    database = DoseBellDatabase.getInstance(this)
    preferencesRepository = UserPreferencesRepository(this)
    cloudSyncRepository = CloudSyncRepository(this)
    reminderScheduler = ReminderScheduler(this)
    repository = DoseBellRepository(
      medicationDao = database.medicationDao(),
      doseLogDao = database.doseLogDao(),
      cloudSyncRepository = cloudSyncRepository,
      reminderScheduler = reminderScheduler,
      preferencesRepository = preferencesRepository,
    )
    voiceReminderHelper = VoiceReminderHelper(this)
  }
}
