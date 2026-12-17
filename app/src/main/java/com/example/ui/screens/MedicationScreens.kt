package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.MedicationEntity
import com.example.i18n.AppStrings
import com.example.ui.components.MedicineAvatar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.medicinePresets
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MyMedicinesScreen(
  medications: List<MedicationEntity>,
  strings: AppStrings,
  onAddMedication: () -> Unit,
  onOpenDetails: (String) -> Unit,
  onToggleActive: (String, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier.fillMaxSize(),
    floatingActionButton = {
      FloatingActionButton(
        onClick = onAddMedication,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("fab_add_medicine"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = strings.addMedicineBtn)
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item {
        Row(
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.myMedicinesTitle, style = MaterialTheme.typography.headlineMedium)
          OutlinedButton(
            onClick = onAddMedication,
            modifier = Modifier
              .height(48.dp)
              .testTag("medicines_add_btn"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(strings.addMedicineBtn)
          }
        }
      }

      if (medications.isEmpty()) {
        item {
          Card(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(strings.noMedicinesEmpty, style = MaterialTheme.typography.bodyLarge)
              Button(
                onClick = onAddMedication,
                modifier = Modifier.height(52.dp),
              ) {
                Text(strings.addMedicineBtn)
              }
            }
          }
        }
      }

      items(medications, key = { it.id }) { med ->
        Card(
          onClick = { onOpenDetails(med.id) },
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .testTag("medicine_card_${med.id}"),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            MedicineAvatar(
              imageKey = med.imageKey,
              contentDescription = med.name,
              size = 56.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(med.name, style = MaterialTheme.typography.titleLarge)
              Text(
                med.dosage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
              )
              Text(
                med.scheduleTimes().joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = med.active,
              onCheckedChange = { onToggleActive(med.id, it) },
              modifier = Modifier.testTag("medicine_active_switch_${med.id}"),
            )
          }
        }
      }

      item {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
          SafetyNoticeCard(
            title = strings.medicalSafetyNoticeTitle,
            body = strings.medicalSafetyNoticeBody,
          )
          Spacer(Modifier.height(72.dp))
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditMedicationScreen(
  existing: MedicationEntity?,
  strings: AppStrings,
  onSave: (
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
  ) -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val todayEpoch = remember { LocalDate.now().toEpochDay() }
  val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }

  var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
  var dosage by remember(existing?.id) { mutableStateOf(existing?.dosage ?: "") }
  var instructions by remember(existing?.id) { mutableStateOf(existing?.instructions ?: "") }
  var imageKey by remember(existing?.id) { mutableStateOf(existing?.imageKey ?: "pill_blue") }
  var startDateEpochDay by remember(existing?.id) { mutableLongStateOf(existing?.startDateEpochDay ?: todayEpoch) }
  var endDateEpochDay by remember(existing?.id) { mutableLongStateOf(existing?.endDateEpochDay ?: -1L) }
  var active by remember(existing?.id) { mutableStateOf(existing?.active ?: true) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val scheduleTimes = remember(existing?.id) {
    mutableStateListOf<String>().apply {
      addAll(existing?.scheduleTimes()?.takeIf { it.isNotEmpty() } ?: listOf("08:00"))
    }
  }
  val selectedDays = remember(existing?.id) {
    mutableStateListOf<Int>().apply {
      addAll(existing?.daysOfWeek()?.takeIf { it.isNotEmpty() } ?: listOf(1, 2, 3, 4, 5, 6, 7))
    }
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri ->
      if (uri != null) {
        val localPath = copyPickedImageToInternalStorage(context, uri)
        imageKey = if (localPath != null) "file:$localPath" else "uri:$uri"
      }
    }
  )

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(if (existing == null) strings.addMedicineTitle else strings.editMedicineTitle)
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("add_edit_back_btn")) {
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
        OutlinedTextField(
          value = name,
          onValueChange = { name = it; validationError = null },
          label = { Text(strings.medicineNameLabel) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("med_name_input"),
        )

        OutlinedTextField(
          value = dosage,
          onValueChange = { dosage = it; validationError = null },
          label = { Text(strings.dosageLabel) },
          supportingText = { Text(strings.dosageHelper) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("med_dosage_input"),
        )

        // Photo or Icon Selector
        Text(strings.medicinePhotoLabel, style = MaterialTheme.typography.titleMedium)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          MedicineAvatar(
            imageKey = imageKey,
            contentDescription = name.ifBlank { strings.medicineNameLabel },
            size = 64.dp,
          )
          OutlinedButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            modifier = Modifier
              .height(50.dp)
              .testTag("med_pick_photo_btn"),
          ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.pickPhotoBtn)
          }
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          medicinePresets().forEach { preset ->
            FilterChip(
              selected = imageKey == preset.key,
              onClick = { imageKey = preset.key },
              label = { Text(preset.label) },
              leadingIcon = {
                Icon(preset.icon, contentDescription = null, modifier = Modifier.size(18.dp))
              },
              modifier = Modifier.height(48.dp),
            )
          }
        }

        // Scheduled Times
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.scheduledTimesLabel, style = MaterialTheme.typography.titleMedium)
          OutlinedButton(
            onClick = {
              TimePickerDialog(
                context,
                { _, hour, minute ->
                  val formatted = String.format(Locale.US, "%02d:%02d", hour, minute)
                  if (!scheduleTimes.contains(formatted) && scheduleTimes.size < 10) {
                    scheduleTimes.add(formatted)
                    scheduleTimes.sort()
                  }
                },
                8,
                0,
                true,
              ).show()
            },
            modifier = Modifier
              .height(48.dp)
              .testTag("med_add_time_btn"),
          ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(strings.addTimeBtn)
          }
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          scheduleTimes.forEach { time ->
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = MaterialTheme.shapes.small,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 14.dp, end = 4.dp),
              ) {
                Text(
                  text = time,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                if (scheduleTimes.size > 1) {
                  IconButton(
                    onClick = { scheduleTimes.remove(time) },
                  ) {
                    Icon(
                      Icons.Rounded.Close,
                      contentDescription = "Remove $time",
                      modifier = Modifier.size(18.dp),
                    )
                  }
                } else {
                  Spacer(Modifier.size(12.dp, 48.dp))
                }
              }
            }
          }
        }

        // Recurring Days of Week (1..7)
        Text(strings.recurringDaysLabel, style = MaterialTheme.typography.titleMedium)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          (1..7).forEach { dayNum ->
            val label = strings.dayShortNames.getOrElse(dayNum - 1) { dayNum.toString() }
            val isSelected = selectedDays.contains(dayNum)
            FilterChip(
              selected = isSelected,
              onClick = {
                if (isSelected && selectedDays.size > 1) {
                  selectedDays.remove(dayNum)
                } else if (!isSelected) {
                  selectedDays.add(dayNum)
                }
              },
              label = { Text(label) },
              modifier = Modifier
                .height(48.dp)
                .testTag("med_day_chip_$dayNum"),
            )
          }
        }

        // Start & End Dates
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = {
              val d = LocalDate.ofEpochDay(startDateEpochDay)
              DatePickerDialog(
                context,
                { _, y, m, day ->
                  startDateEpochDay = LocalDate.of(y, m + 1, day).toEpochDay()
                },
                d.year,
                d.monthValue - 1,
                d.dayOfMonth,
              ).show()
            },
            modifier = Modifier
              .weight(1f)
              .height(54.dp)
              .testTag("med_start_date_btn"),
          ) {
            Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("${strings.startDateLabel}: ${LocalDate.ofEpochDay(startDateEpochDay).format(dateFormatter)}")
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = {
              val base = if (endDateEpochDay >= 0L) LocalDate.ofEpochDay(endDateEpochDay) else LocalDate.now().plusDays(30)
              DatePickerDialog(
                context,
                { _, y, m, day ->
                  endDateEpochDay = LocalDate.of(y, m + 1, day).toEpochDay()
                },
                base.year,
                base.monthValue - 1,
                base.dayOfMonth,
              ).show()
            },
            modifier = Modifier
              .weight(1f)
              .height(54.dp)
              .testTag("med_end_date_btn"),
          ) {
            Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(
              if (endDateEpochDay < 0L) strings.ongoingLabel
              else "${strings.endDateLabel}: ${LocalDate.ofEpochDay(endDateEpochDay).format(dateFormatter)}"
            )
          }
          if (endDateEpochDay >= 0L) {
            TextButton(
              onClick = { endDateEpochDay = -1L },
              modifier = Modifier.height(48.dp),
            ) {
              Text(strings.ongoingLabel)
            }
          }
        }

        OutlinedTextField(
          value = instructions,
          onValueChange = { instructions = it },
          label = { Text(strings.instructionsLabel) },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("med_instructions_input"),
        )

        validationError?.let { err ->
          Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        Button(
          onClick = {
            if (name.trim().isEmpty()) {
              validationError = "${strings.medicineNameLabel} is required."
              return@Button
            }
            if (dosage.trim().isEmpty()) {
              validationError = "${strings.dosageLabel} is required."
              return@Button
            }
            onSave(
              existing?.id,
              name.trim(),
              dosage.trim(),
              instructions.trim(),
              scheduleTimes.toList(),
              selectedDays.toList(),
              startDateEpochDay,
              endDateEpochDay,
              imageKey,
              active,
            )
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("save_medicine_btn"),
        ) {
          Text(strings.saveMedicineBtn, style = MaterialTheme.typography.titleMedium)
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
fun MedicationDetailsScreen(
  medication: MedicationEntity?,
  strings: AppStrings,
  onEdit: (String) -> Unit,
  onDelete: (String) -> Unit,
  onToggleActive: (String, Boolean) -> Unit,
  onSpeakDetails: (MedicationEntity) -> Unit,
  onPreviewReminder: (MedicationEntity) -> Unit,
  onBack: () -> Unit,
) {
  var showDeleteDialog by remember { mutableStateOf(false) }
  val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(medication?.name ?: strings.myMedicinesTitle) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("details_back_btn")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backBtn)
          }
        },
      )
    }
  ) { innerPadding ->
    if (medication == null) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(strings.noMedicinesEmpty, style = MaterialTheme.typography.bodyLarge)
      }
      return@Scaffold
    }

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
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              MedicineAvatar(
                imageKey = medication.imageKey,
                contentDescription = medication.name,
                size = 72.dp,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(medication.name, style = MaterialTheme.typography.headlineSmall)
                Text(
                  medication.dosage,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }

            if (medication.instructions.isNotBlank()) {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.small,
              ) {
                Text(
                  text = medication.instructions,
                  style = MaterialTheme.typography.bodyLarge,
                  modifier = Modifier.padding(14.dp),
                )
              }
            }

            Text(
              text = "${strings.scheduledTimesLabel}: ${medication.scheduleTimes().joinToString(" • ")}",
              style = MaterialTheme.typography.bodyLarge,
            )
            val dayLabels = medication.daysOfWeek().mapNotNull { strings.dayShortNames.getOrNull(it - 1) }
            Text(
              text = "${strings.recurringDaysLabel}: ${dayLabels.joinToString(", ")}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "${strings.startDateLabel}: ${LocalDate.ofEpochDay(medication.startDateEpochDay).format(dateFormatter)}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = if (medication.endDateEpochDay < 0L) strings.ongoingLabel
              else "${strings.endDateLabel}: ${LocalDate.ofEpochDay(medication.endDateEpochDay).format(dateFormatter)}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                if (medication.active) strings.activeRemindersLabel else strings.pauseRemindersLabel,
                style = MaterialTheme.typography.titleMedium,
              )
              Switch(
                checked = medication.active,
                onCheckedChange = { onToggleActive(medication.id, it) },
                modifier = Modifier.testTag("details_active_switch"),
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = { onSpeakDetails(medication) },
            modifier = Modifier
              .weight(1f)
              .height(52.dp)
              .testTag("details_speak_btn"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(strings.speakReminderBtn)
          }
          OutlinedButton(
            onClick = { onPreviewReminder(medication) },
            modifier = Modifier
              .weight(1f)
              .height(52.dp)
              .testTag("details_preview_btn"),
          ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(strings.previewReminderBtn)
          }
        }

        Button(
          onClick = { onEdit(medication.id) },
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("details_edit_btn"),
        ) {
          Icon(Icons.Rounded.Edit, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(strings.editMedicineTitle, style = MaterialTheme.typography.titleMedium)
        }

        OutlinedButton(
          onClick = { showDeleteDialog = true },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("details_delete_btn"),
        ) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(strings.deleteMedicineBtn)
        }

        SafetyNoticeCard(
          title = strings.medicalSafetyNoticeTitle,
          body = strings.medicalSafetyNoticeBody,
        )
      }
    }
  }

  if (showDeleteDialog && medication != null) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text(strings.deleteMedicineBtn) },
      text = { Text("${medication.name} (${medication.dosage})") },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteDialog = false
            onDelete(medication.id)
          },
          modifier = Modifier.testTag("confirm_delete_med_btn"),
        ) {
          Text(strings.confirmBtn, color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) {
          Text(strings.cancelBtn)
        }
      },
    )
  }
}

private fun copyPickedImageToInternalStorage(context: Context, uri: Uri): String? {
  return try {
    val dir = File(context.filesDir, "med_photos").apply { mkdirs() }
    val target = File(dir, "med_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
      target.outputStream().use { output ->
        input.copyTo(output)
      }
    }
    target.absolutePath
  } catch (_: Exception) {
    null
  }
}
