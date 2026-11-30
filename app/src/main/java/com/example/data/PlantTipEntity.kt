package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "plant_tips")
data class PlantTipEntity(
    @PrimaryKey val id: String,
    val plantName: String,
    val keywords: String,
    val suggestedWateringDays: Int,
    val suggestedFertilizingDays: Int,
    val lightTip: String,
    val wateringTip: String,
    val careTip: String
)
