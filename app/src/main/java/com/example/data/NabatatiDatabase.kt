package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlantEntity::class,
        CareLogEntity::class,
        PlantTipEntity::class,
        DiagnosisHistoryEntity::class,
        IdentificationHistoryEntity::class,
        AiAnalysisCacheEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class NabatatiDatabase : RoomDatabase() {
    abstract fun plantDao(): PlantDao
    abstract fun careLogDao(): CareLogDao
    abstract fun plantTipDao(): PlantTipDao
    abstract fun diagnosisHistoryDao(): DiagnosisHistoryDao
    abstract fun identificationHistoryDao(): IdentificationHistoryDao
    abstract fun aiAnalysisCacheDao(): AiAnalysisCacheDao

    companion object {
        @Volatile
        private var instance: NabatatiDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE care_logs ADD COLUMN title TEXT")
                db.execSQL("ALTER TABLE care_logs ADD COLUMN details TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE plants ADD COLUMN pruningIntervalDays INTEGER NOT NULL DEFAULT 30")
                db.execSQL("ALTER TABLE plants ADD COLUMN lastPrunedEpochDay INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE plants ADD COLUMN waterReminderEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE plants ADD COLUMN fertilizeReminderEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE plants ADD COLUMN pruneReminderEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE plants ADD COLUMN reminderHour INTEGER NOT NULL DEFAULT 8")
                db.execSQL("ALTER TABLE plants ADD COLUMN reminderMinute INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS diagnosis_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        photoPath TEXT,
                        diseaseName TEXT NOT NULL,
                        severityLevel TEXT NOT NULL,
                        probableCause TEXT NOT NULL,
                        treatmentStepsText TEXT NOT NULL,
                        preventionTip TEXT NOT NULL,
                        timestampMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS identification_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        photoPath TEXT,
                        arabicName TEXT NOT NULL,
                        englishName TEXT NOT NULL,
                        wateringMethod TEXT NOT NULL,
                        wateringIntervalDays INTEGER NOT NULL,
                        sunExposure TEXT NOT NULL,
                        soilType TEXT NOT NULL,
                        fertilizingInfo TEXT NOT NULL,
                        fertilizingIntervalDays INTEGER NOT NULL,
                        temperatureRange TEXT NOT NULL,
                        seasonalAdvice TEXT NOT NULL,
                        tipsText TEXT NOT NULL,
                        timestampMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ai_analysis_cache (
                        cacheKey TEXT NOT NULL PRIMARY KEY,
                        analysisType TEXT NOT NULL,
                        imageHash TEXT NOT NULL,
                        languageCode TEXT NOT NULL,
                        jsonPayload TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): NabatatiDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NabatatiDatabase::class.java,
                    "nabatati.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
