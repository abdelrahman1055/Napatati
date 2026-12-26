package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Room schema version. A build from main must never be lower than what is already
 *  installed on the phone: Room refuses to open a database it would have to downgrade. */
internal object DbSchema {
    const val VERSION = 5
}

@Database(
    entities = [
        PlantEntity::class,
        CareLogEntity::class,
        PlantTipEntity::class,
        DiagnosisHistoryEntity::class,
        IdentificationHistoryEntity::class,
        AiAnalysisCacheEntity::class
    ],
    version = DbSchema.VERSION,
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

        /**
         * Adds the indexes the hot queries need. Only indexes are touched here, so an
         * installed copy keeps every plant, log and history row.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // care logs are read per plant, newest first
                db.execSQL("DROP INDEX IF EXISTS index_care_logs_plantId")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_care_logs_plantId_timestampMillis " +
                        "ON care_logs (plantId, timestampMillis)"
                )
                // the two history screens read the whole table newest first
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_diagnosis_history_timestampMillis " +
                        "ON diagnosis_history (timestampMillis)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_identification_history_timestampMillis " +
                        "ON identification_history (timestampMillis)"
                )
                // the plant list is ordered by creation time
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_plants_createdAtMillis " +
                        "ON plants (createdAtMillis)"
                )
                // AI cache expiry sweep and trim
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_ai_analysis_cache_createdAtMillis " +
                        "ON ai_analysis_cache (createdAtMillis)"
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
