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

    @Query("SELECT * FROM medication_logs ORDER BY timestamp DESC")
    suspend fun getAll(): List<MedicationLogEntity>

    @Delete
    suspend fun delete(entity: MedicationLogEntity)
}

@Dao
interface MedicationScheduleDao {
    @Query("SELECT * FROM medication_schedules ORDER BY timeHhmm ASC")
    fun observeAll(): Flow<List<MedicationScheduleEntity>>

    @Query("SELECT * FROM medication_schedules ORDER BY timeHhmm ASC")
    suspend fun getAll(): List<MedicationScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MedicationScheduleEntity): Long

    @Query("DELETE FROM medication_schedules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM medication_logs WHERE scheduleId = :scheduleId")
    suspend fun deleteLogsOf(scheduleId: Long)
}

@Dao
interface RiskAssessmentDao {
    @Insert
    suspend fun insert(entity: RiskAssessmentEntity): Long

    @Query("SELECT * FROM risk_assessments ORDER BY evaluatedAt DESC")
    fun observeAll(): Flow<List<RiskAssessmentEntity>>

    @Query("SELECT * FROM risk_assessments ORDER BY evaluatedAt DESC LIMIT 1")
    suspend fun latest(): RiskAssessmentEntity?
}

@Dao
interface FirstAidDao {
    @Query("SELECT * FROM first_aid_steps ORDER BY section, stepOrder")
    fun observeAll(): Flow<List<FirstAidStepEntity>>

    @Query("SELECT COUNT(*) FROM first_aid_steps")
    suspend fun count(): Int

    @Insert
    suspend fun insertAll(items: List<FirstAidStepEntity>)
}

@Dao
interface HospitalDao {
    @Query("SELECT * FROM hospitals")
    fun observeAll(): Flow<List<HospitalEntity>>

    @Query("SELECT COUNT(*) FROM hospitals")
    suspend fun count(): Int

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
