package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.DoseLogEntity
import com.example.data.local.MedicationEntity
import com.example.data.prefs.UserPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing cloud sync.")
  }

  private fun sanitizeId(raw: String): String =
    raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)

  suspend fun upsertUserProfile(prefs: UserPreferences): Result<Unit> {
    var docPath = "users/unauthenticated"
    return try {
      val uid = requireUserId()
      val user = auth.currentUser
      val safeDisplayName = (prefs.displayName.takeIf { it.isNotBlank() && it != "Friend" }
        ?: user?.displayName
        ?: "DoseBell User").take(80)
      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      val existing = docRef.get().await()
      if (existing.exists()) {
        val updates = mutableMapOf<String, Any>(
          "displayName" to safeDisplayName,
          "cloudBackupEnabled" to prefs.cloudBackupEnabled,
          "preferredLanguage" to prefs.languageCode.takeIf { it in listOf("en", "ur", "ar", "es") }.orEmpty().ifEmpty { "en" },
          "accessibilityMode" to prefs.accessibilityMode,
          "highContrast" to prefs.highContrast,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        user?.email?.take(120)?.let { updates["email"] = it }
        docRef.update(updates).await()
      } else {
        val payload = mapOf(
          "userId" to uid,
          "displayName" to safeDisplayName,
          "email" to user?.email?.take(120),
          "cloudBackupEnabled" to prefs.cloudBackupEnabled,
          "preferredLanguage" to prefs.languageCode.takeIf { it in listOf("en", "ur", "ar", "es") }.orEmpty().ifEmpty { "en" },
          "accessibilityMode" to prefs.accessibilityMode,
          "highContrast" to prefs.highContrast,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun syncMedicationToCloud(
    med: MedicationEntity,
    caregiverUids: List<String>,
    caregiverEditorUids: List<String>,
  ): Result<Unit> {
    val safeId = sanitizeId(med.id)
    val docPath = "medications/$safeId"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("medications").document(safeId)
      val existing = docRef.get().await()
      val safeTimes = med.scheduleTimes().take(10).ifEmpty { listOf("08:00") }
      val safeDays = med.daysOfWeek().map { it.toLong() }.take(7).ifEmpty { listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L) }
      val safeImageKey = if (med.imageKey.startsWith("uri:") || med.imageKey.startsWith("file:")) {
        "custom_photo"
      } else {
        med.imageKey.take(80).ifBlank { "pill_blue" }
      }
      if (existing.exists()) {
        docRef.update(
          mapOf(
            "name" to med.name.take(100).ifBlank { "Medication" },
            "dosage" to med.dosage.take(100).ifBlank { "As prescribed" },
            "instructions" to med.instructions.take(300),
            "scheduleTimes" to safeTimes,
            "daysOfWeek" to safeDays,
            "startDateEpochDay" to med.startDateEpochDay,
            "endDateEpochDay" to med.endDateEpochDay,
            "imageKey" to safeImageKey,
            "active" to med.active,
            "caregiverUids" to caregiverUids.take(10),
            "caregiverEditorUids" to caregiverEditorUids.take(10),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "name" to med.name.take(100).ifBlank { "Medication" },
            "dosage" to med.dosage.take(100).ifBlank { "As prescribed" },
            "instructions" to med.instructions.take(300),
            "scheduleTimes" to safeTimes,
            "daysOfWeek" to safeDays,
            "startDateEpochDay" to med.startDateEpochDay,
            "endDateEpochDay" to med.endDateEpochDay,
            "imageKey" to safeImageKey,
            "active" to med.active,
            "caregiverUids" to caregiverUids.take(10),
            "caregiverEditorUids" to caregiverEditorUids.take(10),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteMedicationFromCloud(medicationId: String): Result<Unit> {
    val safeId = sanitizeId(medicationId)
    val docPath = "medications/$safeId"
    return try {
      requireUserId()
      val docRef = db.collection("medications").document(safeId)
      if (docRef.get().await().exists()) {
        docRef.delete().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun syncDoseLogToCloud(
    log: DoseLogEntity,
    caregiverUids: List<String>,
  ): Result<Unit> {
    val safeId = sanitizeId(log.id)
    val docPath = "dose_logs/$safeId"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("dose_logs").document(safeId)
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef.update(
          mapOf(
            "status" to log.status,
            "actionAtMillis" to log.actionAtMillis.coerceAtLeast(0L),
            "caregiverUids" to caregiverUids.take(10),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "medicationId" to sanitizeId(log.medicationId),
            "medicationName" to log.medicationName.take(100).ifBlank { "Medication" },
            "dosage" to log.dosage.take(100).ifBlank { "As prescribed" },
            "scheduledDateEpochDay" to log.scheduledDateEpochDay,
            "scheduledTime" to log.scheduledTime.take(10).ifBlank { "08:00" },
            "status" to log.status,
            "actionAtMillis" to log.actionAtMillis.coerceAtLeast(0L),
            "caregiverUids" to caregiverUids.take(10),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun fetchOwnMedicationsOnce(): Result<List<MedicationDoc>> {
    val path = "medications"
    return try {
      val uid = requireUserId()
      val snap = db.collection(path)
        .whereEqualTo("userId", uid)
        .get()
        .await()
      Result.success(snap.toObjects(MedicationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      Result.failure(e)
    }
  }

  suspend fun fetchOwnDoseLogsOnce(): Result<List<DoseLogDoc>> {
    val path = "dose_logs"
    return try {
      val uid = requireUserId()
      val snap = db.collection(path)
        .whereEqualTo("userId", uid)
        .get()
        .await()
      Result.success(snap.toObjects(DoseLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      Result.failure(e)
    }
  }

  fun observeCaregiverLinksAsPatient(uid: String): Flow<List<CaregiverLinkDoc>> = flow {
    require(uid.isNotBlank()) { "Authenticated UID required" }
    val path = "caregiver_links"
    emitAll(
      db.collection(path)
        .whereEqualTo("patientUid", uid)
        .snapshots()
        .map { snap -> snap.toObjects(CaregiverLinkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeCaregiverLinksAsCaregiver(uid: String): Flow<List<CaregiverLinkDoc>> = flow {
    require(uid.isNotBlank()) { "Authenticated UID required" }
    val path = "caregiver_links"
    emitAll(
      db.collection(path)
        .whereEqualTo("caregiverUid", uid)
        .snapshots()
        .map { snap -> snap.toObjects(CaregiverLinkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeSharedPatientMedications(caregiverUid: String): Flow<List<MedicationDoc>> = flow {
    require(caregiverUid.isNotBlank()) { "Authenticated UID required" }
    val path = "medications"
    emitAll(
      db.collection(path)
        .whereArrayContains("caregiverUids", caregiverUid)
        .snapshots()
        .map { snap -> snap.toObjects(MedicationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == caregiverUid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeSharedPatientDoseLogs(caregiverUid: String): Flow<List<DoseLogDoc>> = flow {
    require(caregiverUid.isNotBlank()) { "Authenticated UID required" }
    val path = "dose_logs"
    emitAll(
      db.collection(path)
        .whereArrayContains("caregiverUids", caregiverUid)
        .snapshots()
        .map { snap -> snap.toObjects(DoseLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == caregiverUid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun createCaregiverInvite(
    patientName: String,
    caregiverName: String,
    canViewSchedule: Boolean,
    canReceiveMissedAlerts: Boolean,
    canManageReminders: Boolean,
  ): Result<String> {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val code = buildString {
      append("DB")
      repeat(6) { append(chars.random()) }
    }
    val docPath = "caregiver_links/$code"
    return try {
      val uid = requireUserId()
      val safePatientName = patientName.trim().ifBlank { "Patient" }.take(80)
      val safeCaregiverName = caregiverName.trim().ifBlank { "Caregiver" }.take(80)
      db.collection("caregiver_links").document(code).set(
        mapOf(
          "patientUid" to uid,
          "patientName" to safePatientName,
          "caregiverUid" to "",
          "caregiverName" to safeCaregiverName,
          "inviteCode" to code,
          "status" to "PENDING",
          "canViewSchedule" to canViewSchedule,
          "canReceiveMissedAlerts" to canReceiveMissedAlerts,
          "canManageReminders" to canManageReminders,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(code)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun acceptCaregiverInvite(rawCode: String): Result<CaregiverLinkDoc> {
    val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
    val docPath = "caregiver_links/$code"
    return try {
      val uid = requireUserId()
      require(code.length in 4..32) { "Please enter a valid invite code" }
      val docRef = db.collection("caregiver_links").document(code)
      val snap = docRef.get().await()
      val link = snap.toObject(CaregiverLinkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        ?: return Result.failure(IllegalArgumentException("Invite code not found"))
      if (link.patientUid == uid) {
        return Result.failure(IllegalArgumentException("You cannot accept your own invite code"))
      }
      if (link.status != "PENDING" || link.caregiverUid.isNotEmpty()) {
        return Result.failure(IllegalStateException("This invite code is no longer available"))
      }
      docRef.update(
        mapOf(
          "caregiverUid" to uid,
          "status" to "ACTIVE",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(link.copy(caregiverUid = uid, status = "ACTIVE"))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateCaregiverLinkPermissions(
    linkId: String,
    canViewSchedule: Boolean,
    canReceiveMissedAlerts: Boolean,
    canManageReminders: Boolean,
    activeViewerUids: List<String>,
    activeEditorUids: List<String>,
  ): Result<Unit> {
    val safeId = sanitizeId(linkId)
    val docPath = "caregiver_links/$safeId"
    return try {
      val uid = requireUserId()
      db.collection("caregiver_links").document(safeId).update(
        mapOf(
          "canViewSchedule" to canViewSchedule,
          "canReceiveMissedAlerts" to canReceiveMissedAlerts,
          "canManageReminders" to canManageReminders,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      propagateCaregiverArraysToPatientDocs(uid, activeViewerUids, activeEditorUids)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun revokeCaregiverLink(
    linkId: String,
    remainingViewerUids: List<String>,
    remainingEditorUids: List<String>,
  ): Result<Unit> {
    val safeId = sanitizeId(linkId)
    val docPath = "caregiver_links/$safeId"
    return try {
      val uid = requireUserId()
      db.collection("caregiver_links").document(safeId).update(
        mapOf(
          "status" to "REVOKED",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      propagateCaregiverArraysToPatientDocs(uid, remainingViewerUids, remainingEditorUids)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun propagateCaregiverArraysToPatientDocs(
    uid: String,
    viewerUids: List<String>,
    editorUids: List<String>,
  ) {
    try {
      val meds = db.collection("medications").whereEqualTo("userId", uid).get().await()
      for (doc in meds.documents) {
        doc.reference.update(
          mapOf(
            "caregiverUids" to viewerUids.take(10),
            "caregiverEditorUids" to editorUids.take(10),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      val logs = db.collection("dose_logs").whereEqualTo("userId", uid).get().await()
      for (doc in logs.documents) {
        doc.reference.update(
          mapOf(
            "caregiverUids" to viewerUids.take(10),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("CloudSync", "Propagating caregiver permissions partially skipped: ${e.message}")
    }
  }

  suspend fun updateSharedMedicationTimes(
    medicationId: String,
    newTimes: List<String>,
    newInstructions: String,
    active: Boolean,
  ): Result<Unit> {
    val safeId = sanitizeId(medicationId)
    val docPath = "medications/$safeId"
    return try {
      requireUserId()
      db.collection("medications").document(safeId).update(
        mapOf(
          "scheduleTimes" to newTimes.take(10).ifEmpty { listOf("08:00") },
          "instructions" to newInstructions.take(300),
          "active" to active,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateSharedDoseStatus(
    logId: String,
    status: String,
  ): Result<Unit> {
    val safeId = sanitizeId(logId)
    val docPath = "dose_logs/$safeId"
    return try {
      requireUserId()
      db.collection("dose_logs").document(safeId).update(
        mapOf(
          "status" to status,
          "actionAtMillis" to System.currentTimeMillis(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }
}
