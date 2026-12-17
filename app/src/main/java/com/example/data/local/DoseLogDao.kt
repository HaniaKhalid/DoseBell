package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DoseLogDao {
  @Query("SELECT * FROM dose_logs ORDER BY scheduledDateEpochDay DESC, scheduledTime DESC")
  fun observeAll(): Flow<List<DoseLogEntity>>

  @Query("SELECT * FROM dose_logs WHERE scheduledDateEpochDay = :epochDay ORDER BY scheduledTime ASC")
  fun observeForDay(epochDay: Long): Flow<List<DoseLogEntity>>

  @Query("SELECT * FROM dose_logs WHERE scheduledDateEpochDay BETWEEN :startDay AND :endDay ORDER BY scheduledDateEpochDay DESC, scheduledTime DESC")
  fun observeBetweenDays(startDay: Long, endDay: Long): Flow<List<DoseLogEntity>>

  @Query("SELECT * FROM dose_logs WHERE id = :id LIMIT 1")
  suspend fun getByIdOnce(id: String): DoseLogEntity?

  @Query("SELECT * FROM dose_logs")
  suspend fun getAllOnce(): List<DoseLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(log: DoseLogEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(logs: List<DoseLogEntity>)

  @Query("DELETE FROM dose_logs WHERE medicationId = :medicationId")
  suspend fun deleteByMedicationId(medicationId: String)

  @Query("DELETE FROM dose_logs")
  suspend fun deleteAll()

  @Query("UPDATE dose_logs SET userId = :newUserId, syncedToCloud = 0")
  suspend fun reassignOwner(newUserId: String)
}
