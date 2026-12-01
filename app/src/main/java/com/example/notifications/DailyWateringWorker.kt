package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.NabatatiApplication

class DailyWateringWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? NabatatiApplication ?: return Result.failure()
        if (!app.reminderPreferences.isEnabledOnce()) {
            return Result.success()
        }

        val climate = app.reminderPreferences.getClimateSettingsOnce()
        val language = app.reminderPreferences.getAppLanguageOnce()
        val duePlants = app.plantRepository.getPlantsNeedingWaterToday(climate)
        if (duePlants.isNotEmpty()) {
            NotificationHelper.showWateringReminderNotification(
                context = applicationContext,
                plantsNeedingWater = duePlants,
                isPreview = false,
                language = language
            )
        }
        return Result.success()
    }
}
