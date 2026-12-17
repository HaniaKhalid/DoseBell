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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.data.local.MedicationEntity
import com.example.data.repository.DoseBellRepository
import com.example.i18n.AppStrings
import com.example.ui.components.DoseStatusBadge
import com.example.ui.components.SafetyNoticeCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MedicationHistoryScreen(
  medications: List<MedicationEntity>,
  doseLogs: List<DoseLogEntity>,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  var isWeekly by remember { mutableStateOf(false) }
  val today = remember { LocalDate.now() }
  val todayEpoch = remember { today.toEpochDay() }
  val startEpoch = if (isWeekly) todayEpoch - 6L else todayEpoch
  val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }

  // Compute expected scheduled doses across the selected window (daily or 7-day weekly)
  val scheduledCount = remember(medications, isWeekly) {
    var count = 0
    val days = if (isWeekly) 0L..6L else 0L..0L
    for (offset in days) {
      val date = today.minusDays(offset)
      for (med in medications) {
        if (DoseBellRepository.isMedicationScheduledOnDate(med, date)) {
          count += med.scheduleTimes().size
        }
      }
    }
    count
  }

  val filteredLogs = remember(doseLogs, startEpoch, todayEpoch) {
    doseLogs
      .filter { it.scheduledDateEpochDay in startEpoch..todayEpoch }
      .sortedWith(compareByDescending<DoseLogEntity> { it.scheduledDateEpochDay }.thenByDescending { it.scheduledTime })
  }

  val takenCount = filteredLogs.count { it.doseStatus() == DoseStatus.TAKEN }
  val missedCount = filteredLogs.count { it.doseStatus() == DoseStatus.MISSED }
  val skippedCount = filteredLogs.count { it.doseStatus() == DoseStatus.SKIPPED }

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
        Text(strings.historyTitle, style = MaterialTheme.typography.headlineMedium)

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = !isWeekly,
            onClick = { isWeekly = false },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            modifier = Modifier.testTag("history_daily_tab"),
          ) {
            Text(strings.dailyTab)
          }
          SegmentedButton(
            selected = isWeekly,
            onClick = { isWeekly = true },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            modifier = Modifier.testTag("history_weekly_tab"),
          ) {
            Text(strings.weeklyTab)
          }
        }
      }
    }

    // Simple visual counters (no complicated charts)
    item {
      Column(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          HistoryStatTile(
            label = strings.scheduledTotalLabel,
            count = scheduledCount,
            container = MaterialTheme.colorScheme.primaryContainer,
            content = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f),
          )
          HistoryStatTile(
            label = strings.takenLabel,
            count = takenCount,
            container = MaterialTheme.colorScheme.tertiaryContainer,
            content = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          HistoryStatTile(
            label = strings.missedLabel,
            count = missedCount,
            container = MaterialTheme.colorScheme.errorContainer,
            content = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.weight(1f),
          )
          HistoryStatTile(
            label = strings.skippedLabel,
            count = skippedCount,
            container = MaterialTheme.colorScheme.secondaryContainer,
            content = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    if (filteredLogs.isEmpty()) {
      item {
        Card(
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        ) {
          Text(
            text = strings.noHistoryEmpty,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(20.dp),
          )
        }
      }
    } else {
      items(filteredLogs, key = { it.id }) { log ->
        val formattedDate = LocalDate.ofEpochDay(log.scheduledDateEpochDay).format(dateFormatter)
        Card(
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .testTag("history_log_${log.id}"),
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(log.medicationName, style = MaterialTheme.typography.titleMedium)
              Text(
                log.dosage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                "$formattedDate • ${log.scheduledTime}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            DoseStatusBadge(status = log.doseStatus(), strings = strings)
          }
        }
      }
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

@Composable
private fun HistoryStatTile(
  label: String,
  count: Int,
  container: androidx.compose.ui.graphics.Color,
  content: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = container,
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.headlineMedium,
        color = content,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = content,
      )
    }
  }
}
