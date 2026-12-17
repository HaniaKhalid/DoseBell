package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.DoseStatus
import com.example.data.remote.AuthHelper
import com.example.data.remote.CaregiverLinkDoc
import com.example.data.remote.CaregiverLinkStatus
import com.example.data.remote.DoseLogDoc
import com.example.data.remote.MedicationDoc
import com.example.i18n.AppStrings
import com.example.ui.components.DoseStatusBadge
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.viewmodel.CaregiverViewModel
import com.example.ui.viewmodel.UiState
import java.util.Locale

@Composable
fun CaregiverTabRoute(
  currentUserId: String?,
  patientDisplayName: String,
  strings: AppStrings,
  caregiverViewModel: CaregiverViewModel?,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (currentUserId.isNullOrBlank() || caregiverViewModel == null) {
    CaregiverGuestSignInPrompt(
      strings = strings,
      onSignedIn = { onShowMessage(strings.accountConnectedTitle) },
      onError = onShowMessage,
      modifier = modifier,
    )
  } else {
    CaregiverManagementScreen(
      viewModel = caregiverViewModel,
      patientDisplayName = patientDisplayName,
      strings = strings,
      onShowMessage = onShowMessage,
      modifier = modifier,
    )
  }
}

@Composable
private fun CaregiverGuestSignInPrompt(
  strings: AppStrings,
  onSignedIn: () -> Unit,
  onError: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Column(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Text(strings.caregiverTitle, style = MaterialTheme.typography.headlineMedium)
        Image(
          painter = painterResource(id = R.drawable.img_caregiver_support),
          contentDescription = strings.caregiverTitle,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(MaterialTheme.shapes.large),
        )
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
              Spacer(Modifier.width(8.dp))
              Text(strings.caregiverTitle, style = MaterialTheme.typography.titleLarge)
            }
            Text(strings.signInForCaregiverMsg, style = MaterialTheme.typography.bodyLarge)
            Button(
              onClick = {
                isLoading = true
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
                    onError(msg)
                  },
                  onAuthCancelled = { isLoading = false },
                )
              },
              enabled = !isLoading,
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("caregiver_google_signin_btn"),
            ) {
              if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
              } else {
                Text(strings.signInGoogleBtn, style = MaterialTheme.typography.titleMedium)
              }
            }
          }
        }
        SafetyNoticeCard(title = strings.privacyPolicyTitle, body = strings.privacyPolicyBody)
      }
    }
  }
}

@Composable
fun CaregiverManagementScreen(
  viewModel: CaregiverViewModel,
  patientDisplayName: String,
  strings: AppStrings,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val myLinksState by viewModel.myPatientLinks.collectAsStateWithLifecycle()
  val caringForState by viewModel.caringForLinks.collectAsStateWithLifecycle()
  val sharedMedsState by viewModel.sharedMedications.collectAsStateWithLifecycle()
  val sharedLogsState by viewModel.sharedDoseLogs.collectAsStateWithLifecycle()
  val busy by viewModel.busy.collectAsStateWithLifecycle()

  LaunchedEffect(viewModel) {
    viewModel.events.collect { msg -> onShowMessage(msg) }
  }

  var caregiverNameInput by remember { mutableStateOf("") }
  var permView by remember { mutableStateOf(true) }
  var permMissed by remember { mutableStateOf(true) }
  var permManage by remember { mutableStateOf(false) }
  var inviteCodeInput by remember { mutableStateOf("") }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Column(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(strings.caregiverTitle, style = MaterialTheme.typography.headlineMedium)
        Text(strings.caregiverSubtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Image(
          painter = painterResource(id = R.drawable.img_caregiver_support),
          contentDescription = strings.caregiverTitle,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(155.dp)
            .clip(MaterialTheme.shapes.large),
        )
      }
    }

    // 1. Invite a Trusted Caregiver with explicit consent
    item {
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Diversity3, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(strings.inviteCaregiverBtn, style = MaterialTheme.typography.titleLarge)
          }

          OutlinedTextField(
            value = caregiverNameInput,
            onValueChange = { caregiverNameInput = it },
            label = { Text(strings.caregiverNameLabel) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("caregiver_name_input"),
          )

          PermissionCheckboxRow(
            label = strings.permViewSchedule,
            checked = permView,
            onCheckedChange = { permView = it },
            testTag = "caregiver_perm_view",
          )
          PermissionCheckboxRow(
            label = strings.permMissedAlerts,
            checked = permMissed,
            onCheckedChange = { permMissed = it },
            testTag = "caregiver_perm_missed",
          )
          PermissionCheckboxRow(
            label = strings.permManageReminders,
            checked = permManage,
            onCheckedChange = { permManage = it },
            testTag = "caregiver_perm_manage",
          )

          Text(
            text = strings.explicitConsentNotice,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Button(
            onClick = {
              val label = caregiverNameInput.trim().ifBlank { "Trusted Caregiver" }
              viewModel.createInvite(
                patientName = patientDisplayName,
                caregiverName = label,
                canViewSchedule = permView,
                canReceiveMissedAlerts = permMissed,
                canManageReminders = permManage,
              )
              caregiverNameInput = ""
            },
            enabled = !busy,
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("create_caregiver_invite_btn"),
          ) {
            Text(strings.inviteCaregiverBtn, style = MaterialTheme.typography.titleMedium)
          }
        }
      }
    }

    // 2. My Caregiver Links (Manage & Revoke)
    when (val state = myLinksState) {
      is UiState.Loading -> item {
        CircularProgressIndicator(modifier = Modifier.padding(8.dp))
      }
      is UiState.Error -> item {
        Text(state.message, color = MaterialTheme.colorScheme.error)
      }
      is UiState.Success -> {
        if (state.data.isNotEmpty()) {
          items(state.data, key = { it.id }) { link ->
            PatientCaregiverLinkCard(
              link = link,
              strings = strings,
              onUpdatePermissions = { v, m, r -> viewModel.updatePermissions(link, v, m, r) },
              onRevoke = { viewModel.revokeLink(link) },
            )
          }
        }
      }
    }

    // 3. Join as Caregiver using Invite Code
    item {
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AddLink, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(8.dp))
            Text(strings.joinAsCaregiverTitle, style = MaterialTheme.typography.titleLarge)
          }
          OutlinedTextField(
            value = inviteCodeInput,
            onValueChange = { inviteCodeInput = it.uppercase() },
            label = { Text(strings.enterInviteCodeLabel) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("join_invite_code_input"),
          )
          Button(
            onClick = {
              viewModel.acceptInvite(inviteCodeInput)
              inviteCodeInput = ""
            },
            enabled = !busy && inviteCodeInput.trim().length >= 4,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("join_invite_code_btn"),
          ) {
            Text(strings.joinCodeBtn)
          }
        }
      }
    }

    // 4. Shared Care Schedules (Patients I Care For)
    val activeCaring = (caringForState as? UiState.Success)?.data.orEmpty()
    val sharedMeds = (sharedMedsState as? UiState.Success)?.data.orEmpty()
    val sharedLogs = (sharedLogsState as? UiState.Success)?.data.orEmpty()

    if (activeCaring.isNotEmpty()) {
      item {
        Text(
          text = strings.caringForTitle,
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        )
      }
      items(activeCaring, key = { "caring_${it.id}" }) { link ->
        val patientMeds = sharedMeds.filter { it.userId == link.patientUid }
        val patientLogs = sharedLogs.filter { it.userId == link.patientUid }
        val missedLogs = patientLogs.filter { it.status == DoseStatus.MISSED.name }

        Card(
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(link.patientName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)

            if (link.canReceiveMissedAlerts && missedLogs.isNotEmpty()) {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small,
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                  Spacer(Modifier.width(8.dp))
                  Text(
                    "${strings.missedLabel}: ${missedLogs.joinToString { "${it.medicationName} (${it.scheduledTime})" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                  )
                }
              }
            }

            if (link.canViewSchedule) {
              if (patientMeds.isEmpty()) {
                Text(strings.noMedicinesEmpty, style = MaterialTheme.typography.bodyMedium)
              } else {
                patientMeds.forEach { med ->
                  SharedMedicationRow(
                    med = med,
                    canManage = link.canManageReminders,
                    strings = strings,
                    onAddReminderTime = {
                      TimePickerDialog(
                        context,
                        { _, hour, min ->
                          val formatted = String.format(Locale.US, "%02d:%02d", hour, min)
                          val nextTimes = (med.scheduleTimes + formatted).distinct().sorted()
                          viewModel.updateSharedMedicationTimes(med, nextTimes, med.instructions, med.active)
                        },
                        8,
                        0,
                        true,
                      ).show()
                    },
                  )
                }
              }
            }

            patientLogs.take(5).forEach { log ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${log.medicationName} (${log.scheduledTime})", style = MaterialTheme.typography.bodyMedium)
                  Text(log.dosage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DoseStatusBadge(status = DoseStatus.fromRaw(log.status), strings = strings)
                if (link.canManageReminders && log.status != DoseStatus.TAKEN.name) {
                  Spacer(Modifier.width(6.dp))
                  OutlinedButton(
                    onClick = { viewModel.markSharedDose(log, DoseStatus.TAKEN) },
                    modifier = Modifier.height(48.dp),
                  ) {
                    Icon(Icons.Rounded.Check, contentDescription = strings.iTookItBtn, modifier = Modifier.size(18.dp))
                  }
                }
              }
            }
          }
        }
      }
    }

    item {
      Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
        SafetyNoticeCard(title = strings.privacyPolicyTitle, body = strings.privacyPolicyBody)
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun PermissionCheckboxRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Checkbox(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
    Spacer(Modifier.width(6.dp))
    Text(label, style = MaterialTheme.typography.bodyLarge)
  }
}

@Composable
private fun PatientCaregiverLinkCard(
  link: CaregiverLinkDoc,
  strings: AppStrings,
  onUpdatePermissions: (Boolean, Boolean, Boolean) -> Unit,
  onRevoke: () -> Unit,
) {
  val status = link.linkStatus()
  Card(
    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(link.caregiverName, style = MaterialTheme.typography.titleMedium)
          Text(
            "${strings.shareInviteCodeLabel}: ${link.inviteCode}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        val statusText = when (status) {
          CaregiverLinkStatus.ACTIVE -> strings.activeBadge
          CaregiverLinkStatus.PENDING -> strings.pendingBadge
          CaregiverLinkStatus.REVOKED -> strings.revokedBadge
        }
        Surface(
          color = when (status) {
            CaregiverLinkStatus.ACTIVE -> MaterialTheme.colorScheme.tertiaryContainer
            CaregiverLinkStatus.PENDING -> MaterialTheme.colorScheme.primaryContainer
            CaregiverLinkStatus.REVOKED -> MaterialTheme.colorScheme.errorContainer
          },
          shape = MaterialTheme.shapes.small,
        ) {
          Text(statusText, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
        }
      }

      if (status != CaregiverLinkStatus.REVOKED) {
        PermissionCheckboxRow(
          label = strings.permViewSchedule,
          checked = link.canViewSchedule,
          onCheckedChange = { onUpdatePermissions(it, link.canReceiveMissedAlerts, link.canManageReminders) },
          testTag = "link_perm_view_${link.id}",
        )
        PermissionCheckboxRow(
          label = strings.permMissedAlerts,
          checked = link.canReceiveMissedAlerts,
          onCheckedChange = { onUpdatePermissions(link.canViewSchedule, it, link.canManageReminders) },
          testTag = "link_perm_missed_${link.id}",
        )
        PermissionCheckboxRow(
          label = strings.permManageReminders,
          checked = link.canManageReminders,
          onCheckedChange = { onUpdatePermissions(link.canViewSchedule, link.canReceiveMissedAlerts, it) },
          testTag = "link_perm_manage_${link.id}",
        )

        OutlinedButton(
          onClick = onRevoke,
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("revoke_caregiver_btn_${link.id}"),
        ) {
          Icon(Icons.Rounded.Block, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text(strings.revokeAccessBtn)
        }
      }
    }
  }
}

@Composable
private fun SharedMedicationRow(
  med: MedicationDoc,
  canManage: Boolean,
  strings: AppStrings,
  onAddReminderTime: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    shape = MaterialTheme.shapes.small,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(med.name, style = MaterialTheme.typography.titleMedium)
        Text("${med.dosage} • ${med.scheduleTimes.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
      }
      if (canManage) {
        OutlinedButton(
          onClick = onAddReminderTime,
          modifier = Modifier.height(48.dp),
        ) {
          Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.addTimeBtn)
        }
      }
    }
  }
}
