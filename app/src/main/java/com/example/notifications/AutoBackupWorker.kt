package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.NabatatiApplication

class AutoBackupWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? NabatatiApplication ?: return Result.success()
        val plants = app.plantRepository.getAllPlantsOnce()
        if (plants.isEmpty()) return Result.success()

        app.backupManager.createAutoBackupNow()
        return Result.success()
    }
}
