package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.NabatatiApplication
import com.example.data.DateUtils
import com.example.data.PlantRepository.Companion.toPlantItem

class PlantReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? NabatatiApplication ?: return Result.failure()
        val plantId = inputData.getLong(KEY_PLANT_ID, -1L)
        if (plantId <= 0L) return Result.success()

        val plant = app.plantRepository.getPlantById(plantId) ?: return Result.success()
        val climate = app.reminderPreferences.getClimateSettingsOnce()
        val language = app.reminderPreferences.getAppLanguageOnce()
        val today = DateUtils.todayEpochDay()
        val item = plant.toPlantItem(todayEpochDay = today, climate = climate)

        val needsWater = plant.waterReminderEnabled && item.needsWaterTodayOrOverdue
        val needsFertilize = plant.fertilizeReminderEnabled && item.daysUntilFertilizing <= 0
        val needsPrune = plant.pruneReminderEnabled && item.needsPruneTodayOrOverdue

        if (needsWater || needsFertilize || needsPrune) {
            NotificationHelper.showPlantCustomReminderNotification(
                context = applicationContext,
                plant = plant,
                needsWater = needsWater,
                needsFertilize = needsFertilize,
                needsPrune = needsPrune,
                language = language
            )
        }

        // Reschedule for the plant's configured custom time next day
        ReminderScheduler.schedulePlantReminder(applicationContext, plant)
        return Result.success()
    }

    companion object {
        const val KEY_PLANT_ID = "plant_id"
    }
}
