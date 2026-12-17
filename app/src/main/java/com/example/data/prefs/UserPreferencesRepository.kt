package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dosebell_prefs")

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK;

  companion object {
    fun fromRaw(raw: String?): ThemeMode =
      entries.firstOrNull { it.name == raw } ?: SYSTEM
  }
}

enum class ReminderSound(val key: String) {
  GENTLE_CHIME("gentle_chime"),
  SOFT_BELL("soft_bell"),
  WARM_HARP("warm_harp"),
  SILENT_VIBRATE("silent_vibrate");

  companion object {
    fun fromKey(key: String?): ReminderSound =
      entries.firstOrNull { it.key == key } ?: GENTLE_CHIME
  }
}

data class UserPreferences(
  val onboardingCompleted: Boolean = false,
  val guestMode: Boolean = false,
  val languageCode: String = "en",
  val accessibilityMode: Boolean = false,
  val highContrast: Boolean = false,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val voiceRemindersEnabled: Boolean = true,
  val voiceSpeechRate: Float = 0.92f,
  val voiceVolume: Float = 0.9f,
  val reminderSound: ReminderSound = ReminderSound.GENTLE_CHIME,
  val vibrationEnabled: Boolean = true,
  val cloudBackupEnabled: Boolean = false,
  val displayName: String = "Friend",
  val sampleDataSeeded: Boolean = false,
)

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val GUEST_MODE = booleanPreferencesKey("guest_mode")
    val LANGUAGE_CODE = stringPreferencesKey("language_code")
    val ACCESSIBILITY_MODE = booleanPreferencesKey("accessibility_mode")
    val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val VOICE_REMINDERS_ENABLED = booleanPreferencesKey("voice_reminders_enabled")
    val VOICE_SPEECH_RATE = floatPreferencesKey("voice_speech_rate")
    val VOICE_VOLUME = floatPreferencesKey("voice_volume")
    val REMINDER_SOUND = stringPreferencesKey("reminder_sound")
    val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
    val CLOUD_BACKUP_ENABLED = booleanPreferencesKey("cloud_backup_enabled")
    val DISPLAY_NAME = stringPreferencesKey("display_name")
    val SAMPLE_DATA_SEEDED = booleanPreferencesKey("sample_data_seeded")
  }

  val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
    UserPreferences(
      onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
      guestMode = prefs[Keys.GUEST_MODE] ?: false,
      languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
      accessibilityMode = prefs[Keys.ACCESSIBILITY_MODE] ?: false,
      highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
      themeMode = ThemeMode.fromRaw(prefs[Keys.THEME_MODE]),
      voiceRemindersEnabled = prefs[Keys.VOICE_REMINDERS_ENABLED] ?: true,
      voiceSpeechRate = prefs[Keys.VOICE_SPEECH_RATE] ?: 0.92f,
      voiceVolume = prefs[Keys.VOICE_VOLUME] ?: 0.9f,
      reminderSound = ReminderSound.fromKey(prefs[Keys.REMINDER_SOUND]),
      vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
      cloudBackupEnabled = prefs[Keys.CLOUD_BACKUP_ENABLED] ?: false,
      displayName = prefs[Keys.DISPLAY_NAME] ?: "Friend",
      sampleDataSeeded = prefs[Keys.SAMPLE_DATA_SEEDED] ?: false,
    )
  }

  suspend fun updateOnboarding(completed: Boolean, guestMode: Boolean) {
    context.dataStore.edit {
      it[Keys.ONBOARDING_COMPLETED] = completed
      it[Keys.GUEST_MODE] = guestMode
    }
  }

  suspend fun setLanguage(code: String) {
    context.dataStore.edit { it[Keys.LANGUAGE_CODE] = code }
  }

  suspend fun setAccessibilityMode(enabled: Boolean) {
    context.dataStore.edit { it[Keys.ACCESSIBILITY_MODE] = enabled }
  }

  suspend fun setHighContrast(enabled: Boolean) {
    context.dataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setVoiceSettings(enabled: Boolean, speechRate: Float, volume: Float) {
    context.dataStore.edit {
      it[Keys.VOICE_REMINDERS_ENABLED] = enabled
      it[Keys.VOICE_SPEECH_RATE] = speechRate.coerceIn(0.6f, 1.3f)
      it[Keys.VOICE_VOLUME] = volume.coerceIn(0.1f, 1.0f)
    }
  }

  suspend fun setReminderSound(sound: ReminderSound, vibrationEnabled: Boolean) {
    context.dataStore.edit {
      it[Keys.REMINDER_SOUND] = sound.key
      it[Keys.VIBRATION_ENABLED] = vibrationEnabled
    }
  }

  suspend fun setCloudBackupEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.CLOUD_BACKUP_ENABLED] = enabled }
  }

  suspend fun setDisplayName(name: String) {
    context.dataStore.edit { it[Keys.DISPLAY_NAME] = name.trim().ifEmpty { "Friend" } }
  }

  suspend fun markSampleDataSeeded() {
    context.dataStore.edit { it[Keys.SAMPLE_DATA_SEEDED] = true }
  }
}
