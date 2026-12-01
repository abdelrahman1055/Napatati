package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.NabatatiApplication
import com.example.data.EgyptPlantingCalendar

class WeeklyCalendarWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? NabatatiApplication ?: return Result.failure()
        if (!app.reminderPreferences.isWeeklyCalendarReminderEnabledOnce()) {
            return Result.success()
        }

        val language = app.reminderPreferences.getAppLanguageOnce()
        val month = EgyptPlantingCalendar.currentMonthNumber()
        val monthName = EgyptPlantingCalendar.monthName(month)
        val plantsThisMonth = EgyptPlantingCalendar.entries
            .filter { month in it.suitableMonths }
            .take(5)
            .joinToString("، ") { it.name }

        if (plantsThisMonth.isNotBlank()) {
            NotificationHelper.showWeeklyCalendarNotification(
                context = applicationContext,
                monthName = monthName,
                samplePlants = plantsThisMonth,
                language = language
            )
        }
        return Result.success()
    }
}
