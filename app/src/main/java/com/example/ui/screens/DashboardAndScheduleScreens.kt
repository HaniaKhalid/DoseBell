package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DoseStatus
import com.example.data.prefs.UserPreferences
import com.example.i18n.AppStrings
import com.example.ui.components.DoseStatusBadge
import com.example.ui.components.MedicineAvatar
import com.example.ui.components.OfflineStatusPill
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.viewmodel.DashboardSummary
import com.example.ui.viewmodel.ScheduledDoseItem

@Composable
fun HomeDashboardScreen(
  prefs: UserPreferences,
  strings: AppStrings,
  summary: DashboardSummary,
  onMarkTaken: (ScheduledDoseItem) -> Unit,
  onMarkSkipped: (ScheduledDoseItem) -> Unit,
  onSpeakReminder: (ScheduledDoseItem) -> Unit,
  onOpenMedicationDetails: (String) -> Unit,
  onOpenDailySchedule: () -> Unit,
  onOpenReminderPreview: (ScheduledDoseItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${strings.goodDayGreeting}, ${prefs.displayName}",
              style = MaterialTheme.typography.headlineMedium,
            )
            Text(
              text = strings.tagline,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          OfflineStatusPill(strings.offlineReadyBadge)
        }
      }
    }

    // Daily Progress Card
    item {
      val progress = if (summary.totalTodayCount > 0) {
        summary.takenCount.toFloat() / summary.totalTodayCount.toFloat()
      } else 0f

      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(strings.todayProgress, style = MaterialTheme.typography.titleLarge)
          LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
              .fillMaxWidth()
              .height(12.dp)
              .clip(MaterialTheme.shapes.small),
            color = MaterialTheme.colorScheme.tertiary,
            trackColor = MaterialTheme.colorScheme.surface,
          )
          Text(
            text = "${summary.takenCount} / ${summary.totalTodayCount} ${strings.dosesCompletedOf}",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            MetricPill(
              label = strings.completedLabel,
              count = summary.takenCount,
              container = MaterialTheme.colorScheme.tertiaryContainer,
              content = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.weight(1f),
            )
            MetricPill(
              label = strings.upcomingLabel,
              count = summary.upcomingCount,
              container = MaterialTheme.colorScheme.primaryContainer,
              content = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.weight(1f),
            )
            MetricPill(
              label = strings.missedLabel,
              count = summary.missedCount,
              container = MaterialTheme.colorScheme.errorContainer,
              content = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    // Next Scheduled Medicine Hero Card
    item {
      Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
        Text(
          text = strings.nextUpTitle,
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.padding(bottom = 8.dp),
        )
        val next = summary.nextDose
        if (next == null) {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = if (summary.totalTodayCount == 0) strings.noUpcomingToday else strings.allDoneToday,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
        } else {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                MedicineAvatar(
                  imageKey = next.medication.imageKey,
                  contentDescription = next.medication.name,
                  size = 60.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(next.medication.name, style = MaterialTheme.typography.headlineSmall)
                  Text(
                    next.medication.dosage,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      Icons.Rounded.Alarm,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                      tint = MaterialTheme.colorScheme.secondary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                      next.scheduledTime,
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.secondary,
                    )
                  }
                }
                DoseStatusBadge(status = next.status, strings = strings)
              }

              if (next.medication.instructions.isNotBlank()) {
                Text(
                  text = next.medication.instructions,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Button(
                  onClick = { onMarkTaken(next) },
                  modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("dashboard_take_next_btn"),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                  ),
                ) {
                  Icon(Icons.Rounded.Check, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text(strings.iTookItBtn, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                  onClick = { onMarkSkipped(next) },
                  modifier = Modifier
                    .height(54.dp)
                    .testTag("dashboard_skip_next_btn"),
                ) {
                  Icon(Icons.Rounded.SkipNext, contentDescription = null)
                  Spacer(Modifier.width(4.dp))
                  Text(strings.skipBtn)
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedButton(
                  onClick = { onSpeakReminder(next) },
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("dashboard_speak_next_btn"),
                ) {
                  Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(strings.speakReminderBtn)
                }
                OutlinedButton(
                  onClick = { onOpenReminderPreview(next) },
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("dashboard_preview_alert_btn"),
                ) {
                  Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(strings.previewReminderBtn)
                }
              }
            }
          }
        }
      }
    }

    // Today's Schedule Header
    item {
      Row(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(strings.todayScheduleTitle, style = MaterialTheme.typography.titleLarge)
        TextButton(
          onClick = onOpenDailySchedule,
          modifier = Modifier.testTag("dashboard_open_daily_schedule_btn"),
        ) {
          Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.viewFullScheduleBtn)
        }
      }
    }

    items(summary.todayItems, key = { "${it.medication.id}_${it.scheduledTime}" }) { item ->
      BoxScheduledDoseCard(
        item = item,
        strings = strings,
        onMarkTaken = { onMarkTaken(item) },
        onMarkSkipped = { onMarkSkipped(item) },
        onOpenDetails = { onOpenMedicationDetails(item.medication.id) },
      )
    }

    item {
      Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
        SafetyNoticeCard(
          title = strings.medicalSafetyNoticeTitle,
          body = strings.medicalSafetyNoticeBody,
        )
        Spacer(Modifier.height(12.dp))
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyScheduleScreen(
  strings: AppStrings,
  summary: DashboardSummary,
  onMarkTaken: (ScheduledDoseItem) -> Unit,
  onMarkSkipped: (ScheduledDoseItem) -> Unit,
  onOpenMedicationDetails: (String) -> Unit,
  onBack: () -> Unit,
) {
  val morning = summary.todayItems.filter { (it.scheduledTime.substringBefore(":").toIntOrNull() ?: 0) < 12 }
  val afternoon = summary.todayItems.filter {
    val h = it.scheduledTime.substringBefore(":").toIntOrNull() ?: 0
    h in 12..16
  }
  val evening = summary.todayItems.filter { (it.scheduledTime.substringBefore(":").toIntOrNull() ?: 0) >= 17 }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.todayScheduleTitle) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("daily_schedule_back_btn")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backBtn)
          }
        },
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (summary.todayItems.isEmpty()) {
        item {
          Card(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
            Text(
              strings.noUpcomingToday,
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.padding(20.dp),
            )
          }
        }
      }
      if (morning.isNotEmpty()) {
        item { ScheduleSectionHeader("Morning (00:00 – 11:59)") }
        items(morning, key = { "m_${it.medication.id}_${it.scheduledTime}" }) { item ->
          BoxScheduledDoseCard(item, strings, { onMarkTaken(item) }, { onMarkSkipped(item) }) {
            onOpenMedicationDetails(item.medication.id)
          }
        }
      }
      if (afternoon.isNotEmpty()) {
        item { ScheduleSectionHeader("Afternoon (12:00 – 16:59)") }
        items(afternoon, key = { "a_${it.medication.id}_${it.scheduledTime}" }) { item ->
          BoxScheduledDoseCard(item, strings, { onMarkTaken(item) }, { onMarkSkipped(item) }) {
            onOpenMedicationDetails(item.medication.id)
          }
        }
      }
      if (evening.isNotEmpty()) {
        item { ScheduleSectionHeader("Evening & Night (17:00 – 23:59)") }
        items(evening, key = { "e_${it.medication.id}_${it.scheduledTime}" }) { item ->
          BoxScheduledDoseCard(item, strings, { onMarkTaken(item) }, { onMarkSkipped(item) }) {
            onOpenMedicationDetails(item.medication.id)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderNotificationScreen(
  item: ScheduledDoseItem?,
  prefs: UserPreferences,
  strings: AppStrings,
  onConfirmTaken: (ScheduledDoseItem) -> Unit,
  onSkip: (ScheduledDoseItem) -> Unit,
  onSnooze: (ScheduledDoseItem) -> Unit,
  onSpeak: (ScheduledDoseItem) -> Unit,
  onDismiss: () -> Unit,
) {
  LaunchedEffect(item?.medication?.id, item?.scheduledTime) {
    if (item != null && prefs.voiceRemindersEnabled) {
      onSpeak(item)
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.appName) },
        navigationIcon = {
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("reminder_close_btn")) {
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
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      if (item == null) {
        Text(strings.noUpcomingToday, style = MaterialTheme.typography.titleLarge)
        Button(onClick = onDismiss, modifier = Modifier.height(54.dp)) {
          Text(strings.backBtn)
        }
        return@Column
      }

      Column(
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = MaterialTheme.shapes.extraLarge,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(
              text = item.scheduledTime,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }

        MedicineAvatar(
          imageKey = item.medication.imageKey,
          contentDescription = item.medication.name,
          size = 104.dp,
        )

        Text(
          text = item.medication.name,
          style = MaterialTheme.typography.displaySmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = item.medication.dosage,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.primary,
        )

        if (item.medication.instructions.isNotBlank()) {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
          ) {
            Text(
              text = item.medication.instructions,
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.padding(16.dp),
            )
          }
        }

        OutlinedButton(
          onClick = { onSpeak(item) },
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("reminder_speak_btn"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(strings.speakReminderBtn, style = MaterialTheme.typography.titleMedium)
        }

        val alreadyTaken = item.status == DoseStatus.TAKEN
        Button(
          onClick = {
            onConfirmTaken(item)
            onDismiss()
          },
          enabled = !alreadyTaken,
          modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .testTag("reminder_took_it_btn"),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary,
          ),
        ) {
          Icon(Icons.Rounded.Check, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (alreadyTaken) strings.takenLabel else strings.iTookItBtn,
            style = MaterialTheme.typography.titleLarge,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = {
              onSnooze(item)
              onDismiss()
            },
            modifier = Modifier
              .weight(1f)
              .height(54.dp)
              .testTag("reminder_snooze_btn"),
          ) {
            Icon(Icons.Rounded.Snooze, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(strings.snooze10MinBtn)
          }
          OutlinedButton(
            onClick = {
              onSkip(item)
              onDismiss()
            },
            modifier = Modifier
              .weight(1f)
              .height(54.dp)
              .testTag("reminder_skip_btn"),
          ) {
            Icon(Icons.Rounded.SkipNext, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(strings.skipBtn)
          }
        }

        SafetyNoticeCard(
          title = strings.medicalSafetyNoticeTitle,
          body = strings.medicalSafetyNoticeBody,
        )
      }
    }
  }
}

@Composable
private fun ScheduleSectionHeader(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.titleMedium,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier
      .widthIn(max = 640.dp)
      .fillMaxWidth()
      .padding(top = 6.dp),
  )
}

@Composable
private fun MetricPill(
  label: String,
  count: Int,
  container: androidx.compose.ui.graphics.Color,
  content: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = container,
    shape = MaterialTheme.shapes.small,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.headlineSmall,
        color = content,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = content,
      )
    }
  }
}

@Composable
private fun BoxScheduledDoseCard(
  item: ScheduledDoseItem,
  strings: AppStrings,
  onMarkTaken: () -> Unit,
  onMarkSkipped: () -> Unit,
  onOpenDetails: () -> Unit,
) {
  Card(
    onClick = onOpenDetails,
    modifier = Modifier
      .widthIn(max = 640.dp)
      .fillMaxWidth()
      .testTag("schedule_item_${item.medication.id}_${item.scheduledTime}"),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        MedicineAvatar(
          imageKey = item.medication.imageKey,
          contentDescription = item.medication.name,
          size = 48.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(item.medication.name, style = MaterialTheme.typography.titleMedium)
          Text(
            "${item.scheduledTime} • ${item.medication.dosage}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        DoseStatusBadge(status = item.status, strings = strings)
      }

      if (item.status == DoseStatus.PENDING || item.status == DoseStatus.MISSED) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onMarkTaken,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("dose_take_btn_${item.medication.id}_${item.scheduledTime}"),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.tertiary,
              contentColor = MaterialTheme.colorScheme.onTertiary,
            ),
          ) {
            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.iTookItBtn)
          }
          OutlinedButton(
            onClick = onMarkSkipped,
            modifier = Modifier
              .height(48.dp)
              .testTag("dose_skip_btn_${item.medication.id}_${item.scheduledTime}"),
          ) {
            Text(strings.skipBtn)
          }
        }
      }
    }
  }
}
