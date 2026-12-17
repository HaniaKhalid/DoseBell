package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicationDao {
  @Query("SELECT * FROM medications ORDER BY name ASC")
  fun observeAll(): Flow<List<MedicationEntity>>

  @Query("SELECT * FROM medications WHERE active = 1")
  suspend fun getActiveOnce(): List<MedicationEntity>

  @Query("SELECT * FROM medications")
  suspend fun getAllOnce(): List<MedicationEntity>

  @Query("SELECT * FROM medications WHERE id = :id LIMIT 1")
  fun observeById(id: String): Flow<MedicationEntity?>

  @Query("SELECT * FROM medications WHERE id = :id LIMIT 1")
  suspend fun getByIdOnce(id: String): MedicationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(medication: MedicationEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(medications: List<MedicationEntity>)

  @Query("DELETE FROM medications WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("DELETE FROM medications")
  suspend fun deleteAll()

  @Query("UPDATE medications SET userId = :newUserId, syncedToCloud = 0")
  suspend fun reassignOwner(newUserId: String)
}
