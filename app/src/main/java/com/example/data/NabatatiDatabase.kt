package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PlantEntity::class, CareLogEntity::class, PlantTipEntity::class],
    version = 2,
    exportSchema = false
)
abstract class NabatatiDatabase : RoomDatabase() {
    abstract fun plantDao(): PlantDao
    abstract fun careLogDao(): CareLogDao
    abstract fun plantTipDao(): PlantTipDao

    companion object {
        @Volatile
        private var instance: NabatatiDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE care_logs ADD COLUMN title TEXT")
                db.execSQL("ALTER TABLE care_logs ADD COLUMN details TEXT")
            }
        }

        fun getInstance(context: Context): NabatatiDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NabatatiDatabase::class.java,
                    "nabatati.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
