package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DoseStatus
import com.example.data.remote.CaregiverLinkDoc
import com.example.data.remote.CaregiverLinkStatus
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.DoseLogDoc
import com.example.data.remote.MedicationDoc
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

class CaregiverViewModel(
  private val cloudSyncRepository: CloudSyncRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _busy = MutableStateFlow(false)
  val busy: StateFlow<Boolean> = _busy.asStateFlow()

  private val _events = MutableSharedFlow<String>()
  val events: SharedFlow<String> = _events.asSharedFlow()

  val myPatientLinks: StateFlow<UiState<List<CaregiverLinkDoc>>> =
    cloudSyncRepository.observeCaregiverLinksAsPatient(currentUserId)
      .map<List<CaregiverLinkDoc>, UiState<List<CaregiverLinkDoc>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing patient caregiver links", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load caregiver invites"))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val caringForLinks: StateFlow<UiState<List<CaregiverLinkDoc>>> =
    cloudSyncRepository.observeCaregiverLinksAsCaregiver(currentUserId)
      .map<List<CaregiverLinkDoc>, UiState<List<CaregiverLinkDoc>>> { list ->
        UiState.Success(list.filter { it.linkStatus() == CaregiverLinkStatus.ACTIVE })
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing caregiver links", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load shared schedules"))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val sharedMedications: StateFlow<UiState<List<MedicationDoc>>> =
    cloudSyncRepository.observeSharedPatientMedications(currentUserId)
      .map<List<MedicationDoc>, UiState<List<MedicationDoc>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing shared medications", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load shared medications"))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val sharedDoseLogs: StateFlow<UiState<List<DoseLogDoc>>> =
    cloudSyncRepository.observeSharedPatientDoseLogs(currentUserId)
      .map<List<DoseLogDoc>, UiState<List<DoseLogDoc>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing shared dose logs", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load shared dose logs"))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  fun createInvite(
    patientName: String,
    caregiverName: String,
    canViewSchedule: Boolean,
    canReceiveMissedAlerts: Boolean,
    canManageReminders: Boolean,
  ) {
    viewModelScope.launch {
      _busy.value = true
      val res = cloudSyncRepository.createCaregiverInvite(
        patientName = patientName,
        caregiverName = caregiverName,
        canViewSchedule = canViewSchedule,
        canReceiveMissedAlerts = canReceiveMissedAlerts,
        canManageReminders = canManageReminders,
      )
      _busy.value = false
      res.fold(
        onSuccess = { code -> _events.emit("Invite created: $code") },
        onFailure = { err -> _events.emit(err.localizedMessage ?: "Could not create invite") }
      )
    }
  }

  fun acceptInvite(code: String) {
    viewModelScope.launch {
      _busy.value = true
      val res = cloudSyncRepository.acceptCaregiverInvite(code)
      _busy.value = false
      res.fold(
        onSuccess = { link -> _events.emit("Connected to ${link.patientName}") },
        onFailure = { err -> _events.emit(err.localizedMessage ?: "Could not join invite code") }
      )
    }
  }

  fun updatePermissions(
    link: CaregiverLinkDoc,
    canViewSchedule: Boolean,
    canReceiveMissedAlerts: Boolean,
    canManageReminders: Boolean,
  ) {
    viewModelScope.launch {
      val currentLinks = (myPatientLinks.value as? UiState.Success)?.data.orEmpty()
      val updatedList = currentLinks.map {
        if (it.id == link.id) {
          it.copy(
            canViewSchedule = canViewSchedule,
            canReceiveMissedAlerts = canReceiveMissedAlerts,
            canManageReminders = canManageReminders,
          )
        } else it
      }.filter { it.linkStatus() == CaregiverLinkStatus.ACTIVE }

      val viewerUids = updatedList.filter { it.canViewSchedule || it.canReceiveMissedAlerts }.map { it.caregiverUid }.distinct()
      val editorUids = updatedList.filter { it.canManageReminders }.map { it.caregiverUid }.distinct()

      val res = cloudSyncRepository.updateCaregiverLinkPermissions(
        linkId = link.id,
        canViewSchedule = canViewSchedule,
        canReceiveMissedAlerts = canReceiveMissedAlerts,
        canManageReminders = canManageReminders,
        activeViewerUids = viewerUids,
        activeEditorUids = editorUids,
      )
      res.onFailure { err ->
        _events.emit(err.localizedMessage ?: "Failed to update permissions")
      }
    }
  }

  fun revokeLink(link: CaregiverLinkDoc) {
    viewModelScope.launch {
      val currentLinks = (myPatientLinks.value as? UiState.Success)?.data.orEmpty()
      val remainingActive = currentLinks.filter {
        it.id != link.id && it.linkStatus() == CaregiverLinkStatus.ACTIVE
      }
      val viewerUids = remainingActive.filter { it.canViewSchedule || it.canReceiveMissedAlerts }.map { it.caregiverUid }.distinct()
      val editorUids = remainingActive.filter { it.canManageReminders }.map { it.caregiverUid }.distinct()

      val res = cloudSyncRepository.revokeCaregiverLink(
        linkId = link.id,
        remainingViewerUids = viewerUids,
        remainingEditorUids = editorUids,
      )
      res.fold(
        onSuccess = { _events.emit("Caregiver access revoked") },
        onFailure = { err -> _events.emit(err.localizedMessage ?: "Failed to revoke access") }
      )
    }
  }

  fun updateSharedMedicationTimes(
    medication: MedicationDoc,
    newTimes: List<String>,
    newInstructions: String,
    active: Boolean,
  ) {
    viewModelScope.launch {
      val res = cloudSyncRepository.updateSharedMedicationTimes(
        medicationId = medication.id,
        newTimes = newTimes,
        newInstructions = newInstructions,
        active = active,
      )
      res.fold(
        onSuccess = { _events.emit("Updated ${medication.name} schedule") },
        onFailure = { err -> _events.emit(err.localizedMessage ?: "Permission denied or offline") }
      )
    }
  }

  fun markSharedDose(log: DoseLogDoc, status: DoseStatus) {
    viewModelScope.launch {
      val res = cloudSyncRepository.updateSharedDoseStatus(log.id, status.name)
      res.onFailure { err ->
        _events.emit(err.localizedMessage ?: "Could not update shared dose")
      }
    }
  }

  private companion object {
    const val TAG = "CaregiverVM"
  }
}
