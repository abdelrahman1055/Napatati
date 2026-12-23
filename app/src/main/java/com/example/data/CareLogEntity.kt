package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class CareActionType {
    WATER,
    FERTILIZE,
    PRUNE,
    DIAGNOSIS
}

@Entity(
    tableName = "care_logs",
    foreignKeys = [
        ForeignKey(
            entity = PlantEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["plantId", "timestampMillis"])]
)
data class CareLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val plantId: Long,
    val actionType: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val title: String? = null,
    val details: String? = null
)
