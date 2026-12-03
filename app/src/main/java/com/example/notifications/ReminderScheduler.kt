package com.example.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.NabatatiApplication
import com.example.data.DateUtils
import com.example.data.PlantEntity
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    private const val WORK_NAME = "daily_8am_watering_reminder"
    private const val WEEKLY_CALENDAR_WORK_NAME = "weekly_egypt_calendar_reminder"
    private const val AUTO_BACKUP_WORK_NAME = "weekly_offline_auto_backup"

    fun scheduleDaily8AmReminder(context: Context, replaceExisting: Boolean = false) {
        val initialDelayMillis = DateUtils.millisUntilNext8Am()
        val request = PeriodicWorkRequestBuilder<DailyWateringWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .build()

        val policy = if (replaceExisting) {
            ExistingPeriodicWorkPolicy.UPDATE
        } else {
            ExistingPeriodicWorkPolicy.KEEP
        }

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            policy,
            request
        )
    }

    fun cancelDailyReminder(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun scheduleWeeklyCalendarReminder(context: Context, replaceExisting: Boolean = false) {
        val initialDelayMillis = DateUtils.millisUntilNextTime(hour = 9, minute = 0)
        val request = PeriodicWorkRequestBuilder<WeeklyCalendarWorker>(7, TimeUnit.DAYS)
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .build()

        val policy = if (replaceExisting) {
            ExistingPeriodicWorkPolicy.UPDATE
        } else {
            ExistingPeriodicWorkPolicy.KEEP
        }

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WEEKLY_CALENDAR_WORK_NAME,
            policy,
            request
        )
    }

    fun cancelWeeklyCalendarReminder(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WEEKLY_CALENDAR_WORK_NAME)
    }

    fun scheduleWeeklyAutoBackup(context: Context) {
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(7, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            AUTO_BACKUP_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun schedulePlantReminder(context: Context, plant: PlantEntity) {
        val workName = plantWorkName(plant.id)
        val hasAnyEnabled = plant.waterReminderEnabled ||
            plant.fertilizeReminderEnabled ||
            plant.pruneReminderEnabled

        if (!hasAnyEnabled) {
            WorkManager.getInstance(context).cancelUniqueWork(workName)
            return
        }

        val delayMillis = DateUtils.millisUntilNextTime(
            hour = plant.reminderHour,
            minute = plant.reminderMinute
        )
        val request = OneTimeWorkRequestBuilder<PlantReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(PlantReminderWorker.KEY_PLANT_ID to plant.id))
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            workName,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelPlantReminder(context: Context, plantId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(plantWorkName(plantId))
    }

    suspend fun rescheduleAll(context: Context) {
        val app = context.applicationContext as? NabatatiApplication ?: return
        if (app.reminderPreferences.isEnabledOnce()) {
            scheduleDaily8AmReminder(context, replaceExisting = true)
        } else {
            cancelDailyReminder(context)
        }

        if (app.reminderPreferences.isWeeklyCalendarReminderEnabledOnce()) {
            scheduleWeeklyCalendarReminder(context, replaceExisting = true)
        } else {
            cancelWeeklyCalendarReminder(context)
        }

        scheduleWeeklyAutoBackup(context)

        val plants = app.plantRepository.getAllPlantsOnce()
        plants.forEach { plant ->
            schedulePlantReminder(context, plant)
        }
    }

    private fun plantWorkName(plantId: Long): String = "plant_reminder_$plantId"
}
