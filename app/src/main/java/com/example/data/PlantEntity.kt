package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "plants")
data class PlantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val photoPath: String? = null,
    val wateringIntervalDays: Int,
    val fertilizingIntervalDays: Int,
    val lastWateredEpochDay: Long,
    val lastFertilizedEpochDay: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)
