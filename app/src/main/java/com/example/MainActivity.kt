package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.DoseBellRoot
import com.example.ui.ReminderLaunchPayload
import java.time.LocalDate

class MainActivity : ComponentActivity() {

  private var launchReminderState by mutableStateOf<ReminderLaunchPayload?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleReminderIntent(intent)

    val app = application as DoseBellApp
    setContent {
      DoseBellRoot(
        app = app,
        launchReminder = launchReminderState,
        onConsumeLaunchReminder = { launchReminderState = null },
      )
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleReminderIntent(intent)
  }

  private fun handleReminderIntent(intent: Intent?) {
    if (intent == null) return
    val fromNotification = intent.getBooleanExtra(EXTRA_FROM_NOTIFICATION, false)
    if (!fromNotification) return

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      setShowWhenLocked(true)
      setTurnScreenOn(true)
    }

    val medId = intent.getStringExtra(EXTRA_MED_ID) ?: return
    val scheduledTime = intent.getStringExtra(EXTRA_SCHEDULED_TIME) ?: "08:00"
    val epochDay = intent.getLongExtra(EXTRA_EPOCH_DAY, LocalDate.now().toEpochDay())
    launchReminderState = ReminderLaunchPayload(
      medId = medId,
      scheduledTime = scheduledTime,
      epochDay = epochDay,
    )
  }

  companion object {
    const val EXTRA_FROM_NOTIFICATION = "extra_from_notification"
    const val EXTRA_MED_ID = "extra_med_id"
    const val EXTRA_SCHEDULED_TIME = "extra_scheduled_time"
    const val EXTRA_EPOCH_DAY = "extra_epoch_day"
  }
}
