package com.kejud.app.data.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {
    fun scheduleAll() {
        scheduleNextMedication()
    }

    fun scheduleNextMedication() {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24L, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "medication_reminder",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
