package com.example.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.DoseBellApp
import com.example.data.local.DoseStatus
import com.example.data.remote.AuthHelper
import com.example.data.remote.authStateFlow
import com.example.i18n.Translations
import com.example.ui.screens.AccessibilitySettingsScreen
import com.example.ui.screens.AddEditMedicationScreen
import com.example.ui.screens.AuthAndGuestScreen
import com.example.ui.screens.CaregiverTabRoute
import com.example.ui.screens.DailyScheduleScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LanguageSelectionScreen
import com.example.ui.screens.MedicationDetailsScreen
import com.example.ui.screens.MedicationHistoryScreen
import com.example.ui.screens.MyMedicinesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfilePrivacyScreen
import com.example.ui.screens.ReminderNotificationScreen
import com.example.ui.screens.SettingsHubScreen
import com.example.ui.theme.DoseBellTheme
import com.example.ui.viewmodel.CaregiverViewModel
import com.example.ui.viewmodel.DoseBellViewModel
import com.example.ui.viewmodel.DoseBellViewModelFactory
import com.example.ui.viewmodel.ScheduledDoseItem
import com.example.ui.viewmodel.UiFeedbackEvent
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ReminderLaunchPayload(
  val medId: String,
  val scheduledTime: String,
  val epochDay: Long,
)

private object Routes {
  const val ONBOARDING = "onboarding"
  const val AUTH_GUEST = "auth_guest"
  const val LANGUAGE_SELECTION = "language_selection"
  const val HOME = "home"
  const val MEDICINES = "medicines"
  const val ADD_EDIT_MEDICATION = "add_edit_medication"
  const val MEDICATION_DETAILS = "medication_details"
  const val DAILY_SCHEDULE = "daily_schedule"
  const val REMINDER_NOTIFICATION = "reminder_notification"
  const val HISTORY = "history"
  const val CAREGIVER = "caregiver"
  const val SETTINGS = "settings"
  const val ACCESSIBILITY_SETTINGS = "accessibility_settings"
  const val PROFILE_PRIVACY = "profile_privacy"
}

private data class BottomTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

@Composable
fun DoseBellRoot(
  app: DoseBellApp,
  launchReminder: ReminderLaunchPayload?,
  onConsumeLaunchReminder: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val doseBellViewModel: DoseBellViewModel = viewModel(
    factory = DoseBellViewModelFactory(
      repository = app.repository,
      preferencesRepository = app.preferencesRepository,
      reminderScheduler = app.reminderScheduler,
      voiceReminderHelper = app.voiceReminderHelper,
    )
  )

  val prefs by doseBellViewModel.preferences.collectAsStateWithLifecycle()
  val medications by doseBellViewModel.medications.collectAsStateWithLifecycle()
  val doseLogs by doseBellViewModel.allDoseLogs.collectAsStateWithLifecycle()
  val summary by doseBellViewModel.dashboardSummary.collectAsStateWithLifecycle()
  val isSyncing by doseBellViewModel.isSyncing.collectAsStateWithLifecycle()

  val currentUser by remember { Firebase.auth.authStateFlow() }
    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

  // Attempt silent auto sign-in once at startup if user previously used Google Sign-In
  LaunchedEffect(Unit) {
    if (Firebase.auth.currentUser == null && prefs.cloudBackupEnabled) {
      AuthHelper.attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        scope = scope,
        onAuthSuccess = { doseBellViewModel.syncNow() },
        onUnauthenticated = {},
      )
    }
  }

  val strings = remember(prefs.languageCode) { Translations.forLanguage(prefs.languageCode) }
  val layoutDirection = if (Translations.isRtl(prefs.languageCode)) LayoutDirection.Rtl else LayoutDirection.Ltr
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(doseBellViewModel) {
    doseBellViewModel.feedback.collect { ev ->
      when (ev) {
        is UiFeedbackEvent.Message -> snackbarHostState.showSnackbar(ev.text)
      }
    }
  }

  DoseBellTheme(
    themeMode = prefs.themeMode,
    highContrast = prefs.highContrast,
    accessibilityMode = prefs.accessibilityMode,
  ) {
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
      val navController = rememberNavController()
      val backStackEntry by navController.currentBackStackEntryAsState()
      val currentRoute = backStackEntry?.destination?.route

      val startDestination = remember {
        if (prefs.onboardingCompleted) Routes.HOME else Routes.ONBOARDING
      }

      LaunchedEffect(launchReminder) {
        if (launchReminder != null) {
          val encodedTime = Uri.encode(launchReminder.scheduledTime)
          navController.navigate(
            "${Routes.REMINDER_NOTIFICATION}/${launchReminder.medId}/$encodedTime/${launchReminder.epochDay}"
          )
          onConsumeLaunchReminder()
        }
      }

      val topTabs = listOf(
        BottomTab(Routes.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
        BottomTab(Routes.MEDICINES, strings.navMedicines, Icons.Rounded.Medication, Icons.Outlined.Medication, "nav_medicines"),
        BottomTab(Routes.HISTORY, strings.navHistory, Icons.Rounded.History, Icons.Outlined.History, "nav_history"),
        BottomTab(Routes.CAREGIVER, strings.navCaregiver, Icons.Rounded.Diversity3, Icons.Outlined.Diversity3, "nav_caregiver"),
        BottomTab(Routes.SETTINGS, strings.navSettings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
      )
      val showNavChrome = currentRoute in topTabs.map { it.route }

      val caregiverViewModel: CaregiverViewModel? = currentUser?.uid?.takeIf { it.isNotBlank() }?.let { uid ->
        key(uid) {
          viewModel(
            key = "caregiver_$uid",
            factory = viewModelFactory {
              initializer {
                CaregiverViewModel(app.cloudSyncRepository, uid)
              }
            }
          )
        }
      }

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
          contentWindowInsets = WindowInsets.safeDrawing,
          snackbarHost = { SnackbarHost(snackbarHostState) },
          bottomBar = {
            if (showNavChrome && !useRail) {
              NavigationBar {
                topTabs.forEach { tab ->
                  val selected = currentRoute == tab.route
                  NavigationBarItem(
                    selected = selected,
                    onClick = {
                      navController.navigate(tab.route) {
                        popUpTo(Routes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                      }
                    },
                    icon = {
                      Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                      )
                    },
                    label = { Text(tab.label, maxLines = 1) },
                    modifier = Modifier.testTag(tab.testTag),
                  )
                }
              }
            }
          },
        ) { innerPadding ->
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding)
          ) {
            if (showNavChrome && useRail) {
              NavigationRail {
                topTabs.forEach { tab ->
                  val selected = currentRoute == tab.route
                  NavigationRailItem(
                    selected = selected,
                    onClick = {
                      navController.navigate(tab.route) {
                        popUpTo(Routes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                      }
                    },
                    icon = {
                      Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                      )
                    },
                    label = { Text(tab.label, maxLines = 1) },
                    modifier = Modifier.testTag(tab.testTag),
                  )
                }
              }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
              NavHost(
                navController = navController,
                startDestination = startDestination,
              ) {
                // 1. Welcome & Onboarding
                composable(Routes.ONBOARDING) {
                  OnboardingScreen(
                    prefs = prefs,
                    strings = strings,
                    isSignedIn = currentUser != null,
                    onSelectLanguage = { doseBellViewModel.setLanguage(it) },
                    onSelectAccessibilityMode = { doseBellViewModel.setAccessibilityMode(it) },
                    onFinishAsGuest = {
                      doseBellViewModel.completeOnboarding(guestMode = true)
                      navController.navigate(Routes.HOME) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                      }
                    },
                    onGoogleSignInSuccess = {
                      doseBellViewModel.completeOnboarding(guestMode = false)
                      doseBellViewModel.setCloudBackupEnabled(true)
                      navController.navigate(Routes.HOME) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                      }
                    },
                  )
                }

                // 2. Login / Guest Access
                composable(Routes.AUTH_GUEST) {
                  AuthAndGuestScreen(
                    strings = strings,
                    onBack = { navController.popBackStack() },
                    onSignedIn = {
                      doseBellViewModel.completeOnboarding(guestMode = false)
                      doseBellViewModel.setCloudBackupEnabled(true)
                      navController.popBackStack()
                    },
                    onContinueGuest = {
                      doseBellViewModel.completeOnboarding(guestMode = true)
                      navController.popBackStack()
                    },
                  )
                }

                // 3. Language Selection
                composable(Routes.LANGUAGE_SELECTION) {
                  LanguageSelectionScreen(
                    currentLanguageCode = prefs.languageCode,
                    strings = strings,
                    onSelectLanguage = { doseBellViewModel.setLanguage(it) },
                    onBack = { navController.popBackStack() },
                  )
                }

                // 4. Home Dashboard
                composable(Routes.HOME) {
                  HomeDashboardScreen(
                    prefs = prefs,
                    strings = strings,
                    summary = summary,
                    onMarkTaken = { doseBellViewModel.acknowledgeDose(it, DoseStatus.TAKEN) },
                    onMarkSkipped = { doseBellViewModel.acknowledgeDose(it, DoseStatus.SKIPPED) },
                    onSpeakReminder = { doseBellViewModel.speakReminder(it.medication.name, it.medication.dosage) },
                    onOpenMedicationDetails = { medId ->
                      navController.navigate("${Routes.MEDICATION_DETAILS}/$medId")
                    },
                    onOpenDailySchedule = {
                      navController.navigate(Routes.DAILY_SCHEDULE)
                    },
                    onOpenReminderPreview = { item ->
                      val encodedTime = Uri.encode(item.scheduledTime)
                      navController.navigate(
                        "${Routes.REMINDER_NOTIFICATION}/${item.medication.id}/$encodedTime/${item.epochDay}"
                      )
                    },
                  )
                }

                // My Medicines List Tab
                composable(Routes.MEDICINES) {
                  MyMedicinesScreen(
                    medications = medications,
                    strings = strings,
                    onAddMedication = { navController.navigate(Routes.ADD_EDIT_MEDICATION) },
                    onOpenDetails = { medId ->
                      navController.navigate("${Routes.MEDICATION_DETAILS}/$medId")
                    },
                    onToggleActive = { id, active -> doseBellViewModel.toggleMedicationActive(id, active) },
                  )
                }

                // 5. Add / Edit Medication
                composable(
                  route = "${Routes.ADD_EDIT_MEDICATION}?medId={medId}",
                  arguments = listOf(navArgument("medId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                  })
                ) { entry ->
                  val medId = entry.arguments?.getString("medId")
                  val existing = medications.firstOrNull { it.id == medId }
                  AddEditMedicationScreen(
                    existing = existing,
                    strings = strings,
                    onSave = { id, name, dosage, instructions, times, days, startDay, endDay, imageKey, active ->
                      doseBellViewModel.saveMedication(
                        id = id,
                        name = name,
                        dosage = dosage,
                        instructions = instructions,
                        scheduleTimes = times,
                        daysOfWeek = days,
                        startDateEpochDay = startDay,
                        endDateEpochDay = endDay,
                        imageKey = imageKey,
                        active = active,
                      ) {
                        navController.popBackStack()
                      }
                    },
                    onBack = { navController.popBackStack() },
                  )
                }

                // 6. Medication Details
                composable(
                  route = "${Routes.MEDICATION_DETAILS}/{medId}",
                  arguments = listOf(navArgument("medId") { type = NavType.StringType })
                ) { entry ->
                  val medId = entry.arguments?.getString("medId")
                  val med = medications.firstOrNull { it.id == medId }
                  MedicationDetailsScreen(
                    medication = med,
                    strings = strings,
                    onEdit = { id -> navController.navigate("${Routes.ADD_EDIT_MEDICATION}?medId=$id") },
                    onDelete = { id ->
                      doseBellViewModel.deleteMedication(id) {
                        navController.popBackStack()
                      }
                    },
                    onToggleActive = { id, active -> doseBellViewModel.toggleMedicationActive(id, active) },
                    onSpeakDetails = { m -> doseBellViewModel.speakReminder(m.name, m.dosage) },
                    onPreviewReminder = { m ->
                      val time = m.scheduleTimes().firstOrNull() ?: "08:00"
                      val encoded = Uri.encode(time)
                      val today = LocalDate.now().toEpochDay()
                      navController.navigate("${Routes.REMINDER_NOTIFICATION}/${m.id}/$encoded/$today")
                    },
                    onBack = { navController.popBackStack() },
                  )
                }

                // 7. Daily Schedule
                composable(Routes.DAILY_SCHEDULE) {
                  DailyScheduleScreen(
                    strings = strings,
                    summary = summary,
                    onMarkTaken = { doseBellViewModel.acknowledgeDose(it, DoseStatus.TAKEN) },
                    onMarkSkipped = { doseBellViewModel.acknowledgeDose(it, DoseStatus.SKIPPED) },
                    onOpenMedicationDetails = { medId ->
                      navController.navigate("${Routes.MEDICATION_DETAILS}/$medId")
                    },
                    onBack = { navController.popBackStack() },
                  )
                }

                // 8. Reminder Notification Screen
                composable(
                  route = "${Routes.REMINDER_NOTIFICATION}/{medId}/{scheduledTime}/{epochDay}",
                  arguments = listOf(
                    navArgument("medId") { type = NavType.StringType },
                    navArgument("scheduledTime") { type = NavType.StringType },
                    navArgument("epochDay") { type = NavType.LongType },
                  )
                ) { entry ->
                  val medId = entry.arguments?.getString("medId")
                  val scheduledTime = entry.arguments?.getString("scheduledTime") ?: "08:00"
                  val epochDay = entry.arguments?.getLong("epochDay") ?: LocalDate.now().toEpochDay()
                  val matchingItem = summary.todayItems.firstOrNull {
                    it.medication.id == medId && it.scheduledTime == scheduledTime
                  } ?: medications.firstOrNull { it.id == medId }?.let { med ->
                    ScheduledDoseItem(
                      medication = med,
                      epochDay = epochDay,
                      scheduledTime = scheduledTime,
                      status = DoseStatus.PENDING,
                    )
                  }
                  ReminderNotificationScreen(
                    item = matchingItem,
                    prefs = prefs,
                    strings = strings,
                    onConfirmTaken = { doseBellViewModel.acknowledgeDose(it, DoseStatus.TAKEN) },
                    onSkip = { doseBellViewModel.acknowledgeDose(it, DoseStatus.SKIPPED) },
                    onSnooze = { doseBellViewModel.snoozeReminder(it) },
                    onSpeak = { doseBellViewModel.speakReminder(it.medication.name, it.medication.dosage) },
                    onDismiss = { navController.popBackStack() },
                  )
                }

                // 9. Medication History
                composable(Routes.HISTORY) {
                  MedicationHistoryScreen(
                    medications = medications,
                    doseLogs = doseLogs,
                    strings = strings,
                  )
                }

                // 10. Caregiver Management
                composable(Routes.CAREGIVER) {
                  CaregiverTabRoute(
                    currentUserId = currentUser?.uid,
                    patientDisplayName = prefs.displayName,
                    strings = strings,
                    caregiverViewModel = caregiverViewModel,
                    onShowMessage = { msg ->
                      scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                  )
                }

                // Settings Hub -> 11, 3, 12
                composable(Routes.SETTINGS) {
                  SettingsHubScreen(
                    prefs = prefs,
                    strings = strings,
                    currentUser = currentUser,
                    onOpenAccessibility = { navController.navigate(Routes.ACCESSIBILITY_SETTINGS) },
                    onOpenLanguage = { navController.navigate(Routes.LANGUAGE_SELECTION) },
                    onOpenProfilePrivacy = { navController.navigate(Routes.PROFILE_PRIVACY) },
                  )
                }

                // 11. Accessibility Settings
                composable(Routes.ACCESSIBILITY_SETTINGS) {
                  AccessibilitySettingsScreen(
                    prefs = prefs,
                    strings = strings,
                    onSetAccessibilityMode = { doseBellViewModel.setAccessibilityMode(it) },
                    onSetHighContrast = { doseBellViewModel.setHighContrast(it) },
                    onSetThemeMode = { doseBellViewModel.setThemeMode(it) },
                    onSetVoiceSettings = { enabled, rate, vol ->
                      doseBellViewModel.setVoiceSettings(enabled, rate, vol)
                    },
                    onTestVoice = { doseBellViewModel.speakTestPhrase() },
                    onSetReminderSound = { sound, vib ->
                      doseBellViewModel.setReminderSound(sound, vib)
                    },
                    onBack = { navController.popBackStack() },
                  )
                }

                // 12. User Profile & Privacy Settings
                composable(Routes.PROFILE_PRIVACY) {
                  ProfilePrivacyScreen(
                    prefs = prefs,
                    strings = strings,
                    currentUser = currentUser,
                    isSyncing = isSyncing,
                    onUpdateDisplayName = { doseBellViewModel.setDisplayName(it) },
                    onToggleCloudBackup = { doseBellViewModel.setCloudBackupEnabled(it) },
                    onSyncNow = { doseBellViewModel.syncNow() },
                    onClearLocalData = { doseBellViewModel.clearLocalData() },
                    onOpenAuthScreen = { navController.navigate(Routes.AUTH_GUEST) },
                    onSignedOut = {
                      doseBellViewModel.setCloudBackupEnabled(false)
                      scope.launch { snackbarHostState.showSnackbar("Signed out") }
                    },
                    onBack = { navController.popBackStack() },
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
