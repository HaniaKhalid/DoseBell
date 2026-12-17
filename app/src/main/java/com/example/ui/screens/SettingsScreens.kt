package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.prefs.ReminderSound
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.data.remote.AuthHelper
import com.example.i18n.AppStrings
import com.example.ui.components.SafetyNoticeCard
import com.google.firebase.auth.FirebaseUser

@Composable
fun SettingsHubScreen(
  prefs: UserPreferences,
  strings: AppStrings,
  currentUser: FirebaseUser?,
  onOpenAccessibility: () -> Unit,
  onOpenLanguage: () -> Unit,
  onOpenProfilePrivacy: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Column(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(strings.settingsTitle, style = MaterialTheme.typography.headlineMedium)

        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.width(10.dp))
            Text(
              strings.freeForeverBadge,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }

        SettingsNavCard(
          icon = Icons.Rounded.AccessibilityNew,
          title = strings.accessibilitySettingsTitle,
          subtitle = "${if (prefs.accessibilityMode) strings.accessibilityMode else strings.standardMode} • ${strings.voiceAssistanceTitle}",
          onClick = onOpenAccessibility,
          testTag = "settings_accessibility_card",
        )
        SettingsNavCard(
          icon = Icons.Rounded.Language,
          title = strings.languageSettingsTitle,
          subtitle = supportedLanguages.firstOrNull { it.code == prefs.languageCode }?.nativeName ?: "English",
          onClick = onOpenLanguage,
          testTag = "settings_language_card",
        )
        SettingsNavCard(
          icon = Icons.Rounded.AccountCircle,
          title = strings.profilePrivacyTitle,
          subtitle = currentUser?.email ?: strings.guestModeTitle,
          onClick = onOpenProfilePrivacy,
          testTag = "settings_profile_privacy_card",
        )

        SafetyNoticeCard(
          title = strings.medicalSafetyNoticeTitle,
          body = strings.medicalSafetyNoticeBody,
        )
        Text(
          text = strings.footerMotto,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccessibilitySettingsScreen(
  prefs: UserPreferences,
  strings: AppStrings,
  onSetAccessibilityMode: (Boolean) -> Unit,
  onSetHighContrast: (Boolean) -> Unit,
  onSetThemeMode: (ThemeMode) -> Unit,
  onSetVoiceSettings: (Boolean, Float, Float) -> Unit,
  onTestVoice: () -> Unit,
  onSetReminderSound: (ReminderSound, Boolean) -> Unit,
  onBack: () -> Unit,
) {
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.accessibilitySettingsTitle) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("accessibility_back_btn")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backBtn)
          }
        },
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Display & High Contrast
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(strings.accessibilityMode, style = MaterialTheme.typography.titleMedium)
                Text(strings.accessibilityModeDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(
                checked = prefs.accessibilityMode,
                onCheckedChange = onSetAccessibilityMode,
                modifier = Modifier.testTag("accessibility_mode_switch"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(strings.highContrastLabel, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
              Switch(
                checked = prefs.highContrast,
                onCheckedChange = onSetHighContrast,
                modifier = Modifier.testTag("high_contrast_switch"),
              )
            }

            Text(strings.themeLabel, style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(
                ThemeMode.SYSTEM to strings.themeSystem,
                ThemeMode.LIGHT to strings.themeLight,
                ThemeMode.DARK to strings.themeDark,
              ).forEach { (mode, label) ->
                FilterChip(
                  selected = prefs.themeMode == mode,
                  onClick = { onSetThemeMode(mode) },
                  label = { Text(label) },
                  modifier = Modifier
                    .height(48.dp)
                    .testTag("theme_chip_${mode.name}"),
                )
              }
            }
          }
        }

        // Voice Assistance Card
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(8.dp))
              Text(strings.voiceAssistanceTitle, style = MaterialTheme.typography.titleLarge)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(strings.voiceRemindersToggle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
              Switch(
                checked = prefs.voiceRemindersEnabled,
                onCheckedChange = { onSetVoiceSettings(it, prefs.voiceSpeechRate, prefs.voiceVolume) },
                modifier = Modifier.testTag("voice_enabled_switch"),
              )
            }

            Text("${strings.speechRateLabel}: ${String.format("%.2fx", prefs.voiceSpeechRate)}")
            Slider(
              value = prefs.voiceSpeechRate,
              onValueChange = { onSetVoiceSettings(prefs.voiceRemindersEnabled, it, prefs.voiceVolume) },
              valueRange = 0.6f..1.3f,
              modifier = Modifier.testTag("voice_rate_slider"),
            )

            Text("${strings.voiceVolumeLabel}: ${(prefs.voiceVolume * 100).toInt()}%")
            Slider(
              value = prefs.voiceVolume,
              onValueChange = { onSetVoiceSettings(prefs.voiceRemindersEnabled, prefs.voiceSpeechRate, it) },
              valueRange = 0.2f..1.0f,
              modifier = Modifier.testTag("voice_volume_slider"),
            )

            OutlinedButton(
              onClick = onTestVoice,
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("test_voice_btn"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(strings.testVoiceBtn)
            }
          }
        }

        // Reminder Sound & Vibration Card
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
              Spacer(Modifier.width(8.dp))
              Text(strings.reminderSoundTitle, style = MaterialTheme.typography.titleLarge)
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(
                ReminderSound.GENTLE_CHIME to "Gentle Chime",
                ReminderSound.SOFT_BELL to "Soft Bell",
                ReminderSound.WARM_HARP to "Warm Alert",
                ReminderSound.SILENT_VIBRATE to "Silent",
              ).forEach { (sound, label) ->
                FilterChip(
                  selected = prefs.reminderSound == sound,
                  onClick = { onSetReminderSound(sound, prefs.vibrationEnabled) },
                  label = { Text(label) },
                  modifier = Modifier
                    .height(48.dp)
                    .testTag("sound_chip_${sound.key}"),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(strings.vibrationToggle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
              Switch(
                checked = prefs.vibrationEnabled,
                onCheckedChange = { onSetReminderSound(prefs.reminderSound, it) },
                modifier = Modifier.testTag("vibration_switch"),
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilePrivacyScreen(
  prefs: UserPreferences,
  strings: AppStrings,
  currentUser: FirebaseUser?,
  isSyncing: Boolean,
  onUpdateDisplayName: (String) -> Unit,
  onToggleCloudBackup: (Boolean) -> Unit,
  onSyncNow: () -> Unit,
  onClearLocalData: () -> Unit,
  onOpenAuthScreen: () -> Unit,
  onSignedOut: () -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var nameDraft by remember(prefs.displayName) { mutableStateOf(prefs.displayName) }
  var showClearDialog by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.profilePrivacyTitle) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_btn")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backBtn)
          }
        },
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Account card
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(8.dp))
              Text(
                if (currentUser != null) strings.accountConnectedTitle else strings.guestModeTitle,
                style = MaterialTheme.typography.titleLarge,
              )
            }
            if (currentUser != null) {
              Text(
                currentUser.email ?: currentUser.displayName ?: currentUser.uid,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            } else {
              Text(strings.guestModeSubtitle, style = MaterialTheme.typography.bodyMedium)
            }

            OutlinedTextField(
              value = nameDraft,
              onValueChange = { nameDraft = it },
              label = { Text("Display Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
            )
            OutlinedButton(
              onClick = { onUpdateDisplayName(nameDraft) },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_save_name_btn"),
            ) {
              Text(strings.confirmBtn)
            }

            if (currentUser == null) {
              Button(
                onClick = onOpenAuthScreen,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(52.dp)
                  .testTag("profile_signin_btn"),
              ) {
                Text(strings.signInGoogleBtn)
              }
            } else {
              OutlinedButton(
                onClick = {
                  AuthHelper.signOut(credentialManager, scope) {
                    onSignedOut()
                  }
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(50.dp)
                  .testTag("profile_signout_btn"),
              ) {
                Text(strings.signOutBtn)
              }
            }
          }
        }

        // Cloud Sync Card
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(strings.cloudBackupToggle, style = MaterialTheme.typography.titleMedium)
              }
              Switch(
                checked = prefs.cloudBackupEnabled,
                onCheckedChange = onToggleCloudBackup,
                enabled = currentUser != null,
                modifier = Modifier.testTag("cloud_backup_switch"),
              )
            }

            Button(
              onClick = onSyncNow,
              enabled = currentUser != null && !isSyncing,
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("sync_now_btn"),
            ) {
              if (isSyncing) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
              } else {
                Text(strings.syncNowBtn)
              }
            }
          }
        }

        SafetyNoticeCard(title = strings.privacyPolicyTitle, body = strings.privacyPolicyBody)
        SafetyNoticeCard(title = strings.medicalSafetyNoticeTitle, body = strings.medicalSafetyNoticeBody)

        OutlinedButton(
          onClick = { showClearDialog = true },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("clear_local_data_btn"),
        ) {
          Icon(Icons.Rounded.DeleteForever, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(strings.clearLocalDataBtn)
        }
      }
    }
  }

  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      title = { Text(strings.clearLocalDataBtn) },
      text = { Text(strings.guestModeSubtitle) },
      confirmButton = {
        TextButton(
          onClick = {
            showClearDialog = false
            onClearLocalData()
          },
        ) {
          Text(strings.confirmBtn, color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearDialog = false }) {
          Text(strings.cancelBtn)
        }
      },
    )
  }
}

@Composable
private fun SettingsNavCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Card(
    onClick = onClick,
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.small,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(10.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
