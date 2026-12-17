package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String? = null,
  val cloudBackupEnabled: Boolean = true,
  val preferredLanguage: String = "en",
  val accessibilityMode: Boolean = false,
  val highContrast: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MedicationDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val dosage: String = "",
  val instructions: String = "",
  val scheduleTimes: List<String> = emptyList(),
  val daysOfWeek: List<Long> = emptyList(),
  val startDateEpochDay: Long = 0L,
  val endDateEpochDay: Long = -1L,
  val imageKey: String = "pill_blue",
  val active: Boolean = true,
  val caregiverUids: List<String> = emptyList(),
  val caregiverEditorUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DoseLogDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val medicationId: String = "",
  val medicationName: String = "",
  val dosage: String = "",
  val scheduledDateEpochDay: Long = 0L,
  val scheduledTime: String = "",
  val status: String = "PENDING",
  val actionAtMillis: Long = 0L,
  val caregiverUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class CaregiverLinkStatus {
  PENDING,
  ACTIVE,
  REVOKED;

  companion object {
    fun fromRaw(raw: String?): CaregiverLinkStatus =
      entries.firstOrNull { it.name == raw } ?: PENDING
  }
}

@Keep
@IgnoreExtraProperties
data class CaregiverLinkDoc(
  @DocumentId val id: String = "",
  val patientUid: String = "",
  val patientName: String = "",
  val caregiverUid: String = "",
  val caregiverName: String = "",
  val inviteCode: String = "",
  val status: String = "PENDING",
  val canViewSchedule: Boolean = true,
  val canReceiveMissedAlerts: Boolean = true,
  val canManageReminders: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun linkStatus(): CaregiverLinkStatus = CaregiverLinkStatus.fromRaw(status)
}
