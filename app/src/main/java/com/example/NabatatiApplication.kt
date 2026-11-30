package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.data.NabatatiDatabase
import com.example.data.PlantPhotoStorage
import com.example.data.PlantRepository
import com.example.data.ReminderPreferences
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NabatatiApplication : Application(), Configuration.Provider {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: NabatatiDatabase
        private set

    lateinit var plantRepository: PlantRepository
        private set

    lateinit var reminderPreferences: ReminderPreferences
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        database = NabatatiDatabase.getInstance(this)
        plantRepository = PlantRepository(
            plantDao = database.plantDao(),
            careLogDao = database.careLogDao(),
            plantTipDao = database.plantTipDao(),
            photoStorage = PlantPhotoStorage(this)
        )
        reminderPreferences = ReminderPreferences(this)

        NotificationHelper.createChannel(this)
        appScope.launch {
            runCatching {
                plantRepository.ensureTipsSeeded()
                if (reminderPreferences.isEnabledOnce()) {
                    ReminderScheduler.scheduleDaily8AmReminder(this@NabatatiApplication)
                }
            }
        }
    }
}
