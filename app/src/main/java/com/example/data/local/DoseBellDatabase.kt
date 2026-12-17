package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [MedicationEntity::class, DoseLogEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class DoseBellDatabase : RoomDatabase() {
  abstract fun medicationDao(): MedicationDao
  abstract fun doseLogDao(): DoseLogDao

  companion object {
    @Volatile private var INSTANCE: DoseBellDatabase? = null

    fun getInstance(context: Context): DoseBellDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          DoseBellDatabase::class.java,
          "dosebell_offline.db"
        ).build().also { INSTANCE = it }
      }
    }
  }
}
