package com.kejud.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Skema versi 2. File database baru ("kejud2.db") dipakai karena versi pengembangan awal (kejud.db)
 * berubah skema tanpa migrasi; data uji lama tidak dibawa. Mulai dari sini, setiap perubahan skema
 * WAJIB menaikkan versi dan menambah Migration (jangan memakai fallbackToDestructiveMigration).
 */
@Database(
    entities = [
        SeizureEntity::class,
        MedicationLogEntity::class,
        MedicationScheduleEntity::class,
        RiskAssessmentEntity::class,
        FirstAidStepEntity::class,
        HospitalEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun seizureDao(): SeizureDao
    abstract fun medicationDao(): MedicationDao
    abstract fun medicationScheduleDao(): MedicationScheduleDao
    abstract fun riskAssessmentDao(): RiskAssessmentDao
    abstract fun firstAidDao(): FirstAidDao
    abstract fun hospitalDao(): HospitalDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "kejud2.db")
                .build()
    }
}
