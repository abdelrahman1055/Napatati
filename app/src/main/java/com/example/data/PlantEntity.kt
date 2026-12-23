package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "plants",
    indices = [Index(value = ["createdAtMillis"])]
)
data class PlantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val photoPath: String? = null,
    val wateringIntervalDays: Int,
    val fertilizingIntervalDays: Int,
    val lastWateredEpochDay: Long,
    val lastFertilizedEpochDay: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val pruningIntervalDays: Int = 30,
    val lastPrunedEpochDay: Long = 0L,
    val waterReminderEnabled: Boolean = true,
    val fertilizeReminderEnabled: Boolean = false,
    val pruneReminderEnabled: Boolean = false,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0
)
