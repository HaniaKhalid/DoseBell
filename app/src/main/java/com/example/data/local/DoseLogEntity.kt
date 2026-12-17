package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DoseStatus {
  PENDING,
  TAKEN,
  SKIPPED,
  MISSED;

  companion object {
    fun fromRaw(raw: String?): DoseStatus =
      entries.firstOrNull { it.name == raw } ?: PENDING
  }
}

@Entity(tableName = "dose_logs")
data class DoseLogEntity(
  @PrimaryKey val id: String,
  val userId: String,
  val medicationId: String,
  val medicationName: String,
  val dosage: String,
  val scheduledDateEpochDay: Long,
  val scheduledTime: String,
  val status: String,
  val actionAtMillis: Long,
  val syncedToCloud: Boolean,
  val updatedAtMillis: Long,
) {
  fun doseStatus(): DoseStatus = DoseStatus.fromRaw(status)

  companion object {
    fun deterministicId(medicationId: String, epochDay: Long, scheduledTime: String): String {
      val safeTime = scheduledTime.replace(":", "")
      return "${medicationId}_${epochDay}_${safeTime}"
    }
  }
}
