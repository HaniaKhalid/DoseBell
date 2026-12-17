package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medications")
data class MedicationEntity(
  @PrimaryKey val id: String,
  val userId: String,
  val name: String,
  val dosage: String,
  val instructions: String,
  val scheduleTimesCsv: String,
  val daysOfWeekCsv: String,
  val startDateEpochDay: Long,
  val endDateEpochDay: Long,
  val imageKey: String,
  val active: Boolean,
  val syncedToCloud: Boolean,
  val updatedAtMillis: Long,
) {
  fun scheduleTimes(): List<String> =
    scheduleTimesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

  fun daysOfWeek(): List<Int> =
    daysOfWeekCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
}
