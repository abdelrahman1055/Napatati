package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.data.NabatatiBackupManager
import com.example.data.NabatatiDatabase
import com.example.data.PlantLibraryRepository
import com.example.data.PlantPhotoStorage
import com.example.data.PlantProblemsRepository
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

    lateinit var plantLibraryRepository: PlantLibraryRepository
        private set

    lateinit var plantProblemsRepository: PlantProblemsRepository
        private set

    lateinit var backupManager: NabatatiBackupManager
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
            diagnosisHistoryDao = database.diagnosisHistoryDao(),
            identificationHistoryDao = database.identificationHistoryDao(),
            photoStorage = PlantPhotoStorage(this)
        )
        reminderPreferences = ReminderPreferences(this)
        plantLibraryRepository = PlantLibraryRepository(this)
        plantProblemsRepository = PlantProblemsRepository(this)
        backupManager = NabatatiBackupManager(this, plantRepository, reminderPreferences)

        NotificationHelper.createChannel(this)
        appScope.launch {
            runCatching {
                reminderPreferences.ensureFirstLaunchRecorded()
                plantRepository.ensureTipsSeeded()
                plantRepository.cleanupStaleTempCache()
                database.aiAnalysisCacheDao().deleteOlderThan(
                    System.currentTimeMillis() - com.example.ai.AiCachePolicy.IDENTIFY_TTL_MS
                )
                ReminderScheduler.rescheduleAll(this@NabatatiApplication)
            }
        }
    }
}
