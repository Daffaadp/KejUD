package com.kejud.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SeizureDao {
    @Query("SELECT * FROM seizure_logs ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<SeizureEntity>>

    @Query("SELECT * FROM seizure_logs WHERE id = :id")
    suspend fun getById(id: Long): SeizureEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SeizureEntity): Long

    @Query("DELETE FROM seizure_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MedicationDao {
    @Query("SELECT * FROM medication_logs ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<MedicationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MedicationLogEntity): Long

    @Delete
    suspend fun delete(entity: MedicationLogEntity)
}

@Dao
interface HospitalDao {
    @Query("SELECT * FROM hospitals")
    fun observeAll(): Flow<List<HospitalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<HospitalEntity>)

    @Query("DELETE FROM hospitals")
    suspend fun clear()

    @Transaction
    suspend fun replaceAll(items: List<HospitalEntity>) {
        clear()
        upsertAll(items)
    }
}
