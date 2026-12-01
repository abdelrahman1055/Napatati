package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PlantEntity
import com.example.data.PlantItem
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings

object NotificationHelper {

    const val CHANNEL_ID = "watering_reminders"
    const val CALENDAR_CHANNEL_ID = "weekly_planting_calendar"
    private const val NOTIFICATION_ID = 8001
    private const val WEEKLY_NOTIFICATION_ID = 8002
    private const val PLANT_NOTIFICATION_BASE_ID = 9000

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val careChannel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
            }
            val calendarChannel = NotificationChannel(
                CALENDAR_CHANNEL_ID,
                context.getString(R.string.notification_calendar_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_calendar_channel_desc)
            }
            manager.createNotificationChannel(careChannel)
            manager.createNotificationChannel(calendarChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun mainPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showWateringReminderNotification(
        context: Context,
        plantsNeedingWater: List<PlantItem>,
        isPreview: Boolean = false,
        language: AppLanguage = AppLanguage.EGYPTIAN_ARABIC
    ) {
        if (!hasNotificationPermission(context)) return
        if (plantsNeedingWater.isEmpty() && !isPreview) return

        createChannel(context)
        val strings = AppStrings.forLanguage(language)

        val bodyText = when {
            plantsNeedingWater.isEmpty() -> strings.notificationBodyNone
            plantsNeedingWater.size == 1 -> strings.notificationBodySingle(
                plantsNeedingWater.first().entity.name
            )
            else -> strings.notificationBodyMultiple(
                plantsNeedingWater.joinToString("، ") { it.entity.name }
            )
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_leaf)
            .setContentTitle(strings.notificationTitle)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(mainPendingIntent(context, 0))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    fun showPlantCustomReminderNotification(
        context: Context,
        plant: PlantEntity,
        needsWater: Boolean,
        needsFertilize: Boolean,
        needsPrune: Boolean,
        language: AppLanguage = AppLanguage.EGYPTIAN_ARABIC
    ) {
        if (!hasNotificationPermission(context)) return
        if (!needsWater && !needsFertilize && !needsPrune) return

        createChannel(context)
        val strings = AppStrings.forLanguage(language)

        val actions = buildList {
            if (needsWater) add(strings.careActionWater)
            if (needsFertilize) add(strings.careActionFertilize)
            if (needsPrune) add(strings.careActionPrune)
        }.joinToString(" • ")

        val title = "${plant.name} - ${strings.appName}"
        val body = actions

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_leaf)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(mainPendingIntent(context, plant.id.toInt()))
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(PLANT_NOTIFICATION_BASE_ID + plant.id.toInt(), notification)
        }
    }

    fun showWeeklyCalendarNotification(
        context: Context,
        monthName: String,
        samplePlants: String,
        language: AppLanguage = AppLanguage.EGYPTIAN_ARABIC
    ) {
        if (!hasNotificationPermission(context)) return
        createChannel(context)
        val strings = AppStrings.forLanguage(language)
        val bodyText = strings.weeklyNotificationBody(monthName, samplePlants)

        val notification = NotificationCompat.Builder(context, CALENDAR_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_leaf)
            .setContentTitle(strings.weeklyNotificationTitle)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(mainPendingIntent(context, WEEKLY_NOTIFICATION_ID))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(WEEKLY_NOTIFICATION_ID, notification)
        }
    }
}
