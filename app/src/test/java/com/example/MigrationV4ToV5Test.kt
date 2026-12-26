package com.example

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.DbSchema
import com.example.data.NabatatiDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Guards the upgrade an installed copy takes when it moves from the v4 schema
 * (the build published on Dec 16) to the v5 schema (indexes only, from the perf
 * branch). It builds a real v4 database holding plants, care logs, diagnosis and
 * identification history and an AI cache row, runs the app's own MIGRATION_4_5
 * over it, and checks that every row is still there afterwards.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MigrationV4ToV5Test {

    private lateinit var context: Context
    private val dbName = "nabatati-migration-v4-v5-test.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun `v4 database keeps plants care logs and history after migrating to v5`() {
        // 1. A v4 database with real rows, the way an installed copy has it.
        val helper4 = open(name = dbName, version = 4, onUpgradeStep = { _, _, _ -> })
        val db4 = helper4.writableDatabase
        seedV4(db4)
        helper4.close()

        // 2. Reopen the same file at v5, running the app's own migration.
        val helper5 = open(name = dbName, version = 5, onUpgradeStep = { db, oldVersion, newVersion ->
            if (oldVersion == 4 && newVersion == 5) {
                NabatatiDatabase.MIGRATION_4_5.migrate(db)
            }
        })
        val db5 = helper5.writableDatabase

        // 3. Every row survived.
        assertEquals(2, count(db5, "plants"))
        assertEquals(3, count(db5, "care_logs"))
        assertEquals(1, count(db5, "diagnosis_history"))
        assertEquals(1, count(db5, "identification_history"))
        assertEquals(1, count(db5, "ai_analysis_cache"))
        assertEquals(8, count(db5, "plant_tips"))

        assertEquals("ريحان", text(db5, "SELECT name FROM plants WHERE id = 1"))
        assertEquals(4L, number(db5, "SELECT wateringIntervalDays FROM plants WHERE id = 1"))
        assertEquals(2L, number(db5, "SELECT COUNT(*) FROM care_logs WHERE plantId = 1"))
        assertEquals("سقي أول", text(db5, "SELECT title FROM care_logs WHERE id = 1"))
        assertEquals("البياض الدقيقي", text(db5, "SELECT diseaseName FROM diagnosis_history WHERE id = 1"))
        assertEquals("بوتس", text(db5, "SELECT arabicName FROM identification_history WHERE id = 1"))

        // 4. The indexes the migration exists for are in place.
        val careLogIndexes = indexNames(db5, "care_logs")
        assertTrue(
            "care_logs should get the (plantId, timestampMillis) index",
            careLogIndexes.contains("index_care_logs_plantId_timestampMillis")
        )
        assertFalse(
            "the old single-column care_logs index should be gone",
            careLogIndexes.contains("index_care_logs_plantId")
        )
        assertTrue(indexNames(db5, "plants").contains("index_plants_createdAtMillis"))
        assertTrue(indexNames(db5, "diagnosis_history").contains("index_diagnosis_history_timestampMillis"))
        assertTrue(indexNames(db5, "identification_history").contains("index_identification_history_timestampMillis"))
        assertTrue(indexNames(db5, "ai_analysis_cache").contains("index_ai_analysis_cache_createdAtMillis"))

        helper5.close()
    }

    @Test
    fun `database schema version is five or above so an installed perf build can upgrade`() {
        assertTrue(
            "Database version is ${DbSchema.VERSION}; a build from main must never be below the v5 " +
                "schema already installed on the phone, or Room refuses to open it",
            DbSchema.VERSION >= 5
        )
    }

    private fun open(
        name: String,
        version: Int,
        onUpgradeStep: (SupportSQLiteDatabase, Int, Int) -> Unit
    ): SupportSQLiteOpenHelper =
        FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                    override fun onCreate(db: SupportSQLiteDatabase) = createV4Schema(db)

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        onUpgradeStep(db, oldVersion, newVersion)
                    }
                })
                .build()
        )

    private fun createV4Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS plants (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                photoPath TEXT,
                wateringIntervalDays INTEGER NOT NULL,
                fertilizingIntervalDays INTEGER NOT NULL,
                lastWateredEpochDay INTEGER NOT NULL,
                lastFertilizedEpochDay INTEGER NOT NULL,
                createdAtMillis INTEGER NOT NULL,
                pruningIntervalDays INTEGER NOT NULL DEFAULT 30,
                lastPrunedEpochDay INTEGER NOT NULL DEFAULT 0,
                waterReminderEnabled INTEGER NOT NULL DEFAULT 1,
                fertilizeReminderEnabled INTEGER NOT NULL DEFAULT 0,
                pruneReminderEnabled INTEGER NOT NULL DEFAULT 0,
                reminderHour INTEGER NOT NULL DEFAULT 8,
                reminderMinute INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS care_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                plantId INTEGER NOT NULL,
                actionType TEXT NOT NULL,
                timestampMillis INTEGER NOT NULL,
                title TEXT,
                details TEXT,
                FOREIGN KEY (plantId) REFERENCES plants (id) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_care_logs_plantId ON care_logs (plantId)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS plant_tips (
                id TEXT NOT NULL PRIMARY KEY,
                plantName TEXT NOT NULL,
                keywords TEXT NOT NULL,
                suggestedWateringDays INTEGER NOT NULL,
                suggestedFertilizingDays INTEGER NOT NULL,
                lightTip TEXT NOT NULL,
                wateringTip TEXT NOT NULL,
                careTip TEXT NOT NULL
            )
            """.trimIndent()
        )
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

    private fun seedV4(db: SupportSQLiteDatabase) {
        db.execSQL(
            "INSERT INTO plants (id, name, photoPath, wateringIntervalDays, fertilizingIntervalDays, " +
                "lastWateredEpochDay, lastFertilizedEpochDay, createdAtMillis) " +
                "VALUES (1, 'ريحان', NULL, 4, 30, 20000, 19900, 1700000000000)"
        )
        db.execSQL(
            "INSERT INTO plants (id, name, photoPath, wateringIntervalDays, fertilizingIntervalDays, " +
                "lastWateredEpochDay, lastFertilizedEpochDay, createdAtMillis) " +
                "VALUES (2, 'بوتس', '/data/photo.jpg', 7, 45, 20001, 19950, 1700000500000)"
        )
        db.execSQL(
            "INSERT INTO care_logs (id, plantId, actionType, timestampMillis, title, details) " +
                "VALUES (1, 1, 'WATER', 1700000100000, 'سقي أول', 'تم السقي')"
        )
        db.execSQL(
            "INSERT INTO care_logs (id, plantId, actionType, timestampMillis, title, details) " +
                "VALUES (2, 1, 'FERTILIZE', 1700000200000, 'تسميد', NULL)"
        )
        db.execSQL(
            "INSERT INTO care_logs (id, plantId, actionType, timestampMillis, title, details) " +
                "VALUES (3, 2, 'WATER', 1700000300000, NULL, NULL)"
        )
        db.execSQL(
            "INSERT INTO diagnosis_history (id, photoPath, diseaseName, severityLevel, probableCause, " +
                "treatmentStepsText, preventionTip, timestampMillis) " +
                "VALUES (1, NULL, 'البياض الدقيقي', 'MEDIUM', 'فطريات', 'قلل الرطوبة', 'تهوية جيدة', 1700000400000)"
        )
        db.execSQL(
            "INSERT INTO identification_history (id, photoPath, arabicName, englishName, wateringMethod, " +
                "wateringIntervalDays, sunExposure, soilType, fertilizingInfo, fertilizingIntervalDays, " +
                "temperatureRange, seasonalAdvice, tipsText, timestampMillis) " +
                "VALUES (1, NULL, 'بوتس', 'Pothos', 'ري معتدل', 7, 'FULL_SUN', 'طميية', 'كل شهر', 30, " +
                "'18-28', 'قلل الري شتاءً', 'نصائح', 1700000600000)"
        )
        db.execSQL(
            "INSERT INTO ai_analysis_cache (cacheKey, analysisType, imageHash, languageCode, jsonPayload, " +
                "createdAtMillis) VALUES ('identify_v2_abc', 'identify', 'abc', 'ar-EG', '{}', 1700000700000)"
        )
        repeat(8) { index ->
            db.execSQL(
                "INSERT INTO plant_tips (id, plantName, keywords, suggestedWateringDays, " +
                    "suggestedFertilizingDays, lightTip, wateringTip, careTip) " +
                    "VALUES ('tip$index', 'نبتة$index', 'kw', 4, 30, 'light', 'water', 'care')"
            )
        }
    }

    private fun count(db: SupportSQLiteDatabase, table: String): Int =
        db.query("SELECT COUNT(*) FROM $table").use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else -1
        }

    private fun number(db: SupportSQLiteDatabase, sql: String): Long =
        db.query(sql).use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else -1L
        }

    private fun text(db: SupportSQLiteDatabase, sql: String): String? =
        db.query(sql).use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

    private fun indexNames(db: SupportSQLiteDatabase, table: String): List<String> =
        db.query("PRAGMA index_list($table)").use { cursor ->
            val names = mutableListOf<String>()
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIndex >= 0) names.add(cursor.getString(nameIndex))
            }
            names
        }
}
