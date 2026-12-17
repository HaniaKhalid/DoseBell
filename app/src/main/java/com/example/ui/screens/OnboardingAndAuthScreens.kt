package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.prefs.UserPreferences
import com.example.data.remote.AuthHelper
import com.example.i18n.AppStrings
import com.example.ui.components.SafetyNoticeCard

data class LanguageOption(
  val code: String,
  val nativeName: String,
  val englishName: String,
  val isRtl: Boolean,
)

val supportedLanguages = listOf(
  LanguageOption("en", "English", "English (LTR)", false),
  LanguageOption("ur", "اردو", "Urdu (RTL)", true),
  LanguageOption("ar", "العربية", "Arabic (RTL)", true),
  LanguageOption("es", "Español", "Spanish (LTR)", false),
)

@Composable
fun OnboardingScreen(
  prefs: UserPreferences,
  strings: AppStrings,
  isSignedIn: Boolean,
  onSelectLanguage: (String) -> Unit,
  onSelectAccessibilityMode: (Boolean) -> Unit,
  onFinishAsGuest: () -> Unit,
  onGoogleSignInSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var notificationGranted by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else true
    )
  }
  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    notificationGranted = granted
  }

  var authLoading by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  Scaffold { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_onboarding_care),
          contentDescription = strings.welcomeTitle,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(185.dp)
            .clip(MaterialTheme.shapes.large),
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = strings.welcomeTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = strings.tagline,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
          )
          Text(
            text = strings.welcomeSubtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        // Language picker card
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(8.dp))
              Text(strings.chooseLanguage, style = MaterialTheme.typography.titleMedium)
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              supportedLanguages.take(2).forEach { lang ->
                LanguageChipButton(
                  option = lang,
                  selected = prefs.languageCode == lang.code,
                  onClick = { onSelectLanguage(lang.code) },
                  modifier = Modifier.weight(1f),
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              supportedLanguages.drop(2).forEach { lang ->
                LanguageChipButton(
                  option = lang,
                  selected = prefs.languageCode == lang.code,
                  onClick = { onSelectLanguage(lang.code) },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        // Standard vs Accessibility Mode
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
              Spacer(Modifier.width(8.dp))
              Text(strings.displayModeLabel, style = MaterialTheme.typography.titleMedium)
            }
            ModeOptionTile(
              title = strings.standardMode,
              subtitle = strings.standardModeDesc,
              selected = !prefs.accessibilityMode,
              onClick = { onSelectAccessibilityMode(false) },
              testTag = "onboarding_standard_mode",
            )
            ModeOptionTile(
              title = strings.accessibilityMode,
              subtitle = strings.accessibilityModeDesc,
              selected = prefs.accessibilityMode,
              onClick = { onSelectAccessibilityMode(true) },
              testTag = "onboarding_accessibility_mode",
            )
          }
        }

        // Notification permission card
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(8.dp))
              Text(strings.allowNotificationsTitle, style = MaterialTheme.typography.titleMedium)
            }
            Text(strings.allowNotificationsDesc, style = MaterialTheme.typography.bodyMedium)
            if (notificationGranted) {
              Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = MaterialTheme.shapes.small,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    strings.notificationsEnabledBadge,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                }
              }
            } else {
              OutlinedButton(
                onClick = {
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(50.dp)
                  .testTag("onboarding_allow_notifications_btn"),
              ) {
                Text(strings.enableNotificationsBtn)
              }
            }
          }
        }

        // Caregiver note
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
          shape = MaterialTheme.shapes.medium,
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Rounded.Diversity3,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.width(12.dp))
            Text(
              strings.setupCaregiverPrompt,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }

        authError?.let { err ->
          Text(
            text = err,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }

        // Sign in or Guest buttons
        if (isSignedIn) {
          Button(
            onClick = onGoogleSignInSuccess,
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("onboarding_open_dashboard_btn"),
          ) {
            Text(strings.getStartedBtn, style = MaterialTheme.typography.titleMedium)
          }
        } else {
          Button(
            onClick = {
              authLoading = true
              authError = null
              AuthHelper.onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                  authLoading = false
                  onGoogleSignInSuccess()
                },
                onAuthError = { msg ->
                  authLoading = false
                  authError = msg
                },
                onAuthCancelled = { authLoading = false },
              )
            },
            enabled = !authLoading,
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("onboarding_google_signin_btn"),
          ) {
            if (authLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
              )
            } else {
              Icon(Icons.Rounded.VerifiedUser, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(strings.signInGoogleBtn, style = MaterialTheme.typography.titleMedium)
            }
          }

          OutlinedButton(
            onClick = onFinishAsGuest,
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("onboarding_guest_btn"),
          ) {
            Icon(Icons.Rounded.PersonOutline, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.continueGuestBtn, style = MaterialTheme.typography.labelLarge)
          }
        }

        SafetyNoticeCard(
          title = strings.medicalSafetyNoticeTitle,
          body = strings.medicalSafetyNoticeBody,
        )
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthAndGuestScreen(
  strings: AppStrings,
  onBack: () -> Unit,
  onSignedIn: () -> Unit,
  onContinueGuest: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.profilePrivacyTitle) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("auth_back_btn")) {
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
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(strings.appName, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(strings.tagline, style = MaterialTheme.typography.titleMedium)
            Text(strings.guestModeSubtitle, style = MaterialTheme.typography.bodyLarge)
          }
        }

        errorText?.let {
          Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        Button(
          onClick = {
            isLoading = true
            errorText = null
            AuthHelper.onGoogleSignInClicked(
              context = context,
              credentialManager = credentialManager,
              scope = scope,
              onAuthSuccess = {
                isLoading = false
                onSignedIn()
              },
              onAuthError = { msg ->
                isLoading = false
                errorText = msg
              },
              onAuthCancelled = { isLoading = false },
            )
          },
          enabled = !isLoading,
          modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("auth_google_signin_btn"),
        ) {
          if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
          } else {
            Text(strings.signInGoogleBtn, style = MaterialTheme.typography.titleMedium)
          }
        }

        OutlinedButton(
          onClick = onContinueGuest,
          modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("auth_continue_guest_btn"),
        ) {
          Text(strings.continueGuestBtn, style = MaterialTheme.typography.labelLarge)
        }

        SafetyNoticeCard(title = strings.privacyPolicyTitle, body = strings.privacyPolicyBody)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectionScreen(
  currentLanguageCode: String,
  strings: AppStrings,
  onSelectLanguage: (String) -> Unit,
  onBack: () -> Unit,
) {
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.languageSettingsTitle) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("language_back_btn")) {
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
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = strings.chooseLanguage,
          style = MaterialTheme.typography.titleLarge,
        )
        supportedLanguages.forEach { lang ->
          val selected = currentLanguageCode == lang.code
          Card(
            onClick = { onSelectLanguage(lang.code) },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("language_option_${lang.code}"),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
              containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            ),
            border = BorderStroke(
              width = if (selected) 2.dp else 1.dp,
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(lang.nativeName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(lang.englishName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              if (selected) {
                Icon(
                  Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LanguageChipButton(
  option: LanguageOption,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  OutlinedButton(
    onClick = onClick,
    modifier = modifier
      .height(52.dp)
      .testTag("onboarding_lang_${option.code}"),
    colors = ButtonDefaults.outlinedButtonColors(
      containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
      contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
    ),
    border = BorderStroke(
      width = if (selected) 2.dp else 1.dp,
      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
    ),
  ) {
    Text(option.nativeName, style = MaterialTheme.typography.labelLarge)
  }
}

@Composable
private fun ModeOptionTile(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Card(
    onClick = onClick,
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag),
    shape = MaterialTheme.shapes.small,
    colors = CardDefaults.cardColors(
      containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ),
    border = BorderStroke(
      width = if (selected) 2.dp else 1.dp,
      color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if (selected) {
        Spacer(Modifier.width(8.dp))
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
      }
    }
  }
}
