package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "diagnosis_history",
    indices = [Index(value = ["timestampMillis"])]
)
data class DiagnosisHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val photoPath: String? = null,
    val diseaseName: String,
    val severityLevel: String,
    val probableCause: String,
    val treatmentStepsText: String,
    val preventionTip: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "identification_history",
    indices = [Index(value = ["timestampMillis"])]
)
data class IdentificationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val photoPath: String? = null,
    val arabicName: String,
    val englishName: String,
    val wateringMethod: String,
    val wateringIntervalDays: Int,
    val sunExposure: String,
    val soilType: String,
    val fertilizingInfo: String,
    val fertilizingIntervalDays: Int,
    val temperatureRange: String,
    val seasonalAdvice: String,
    val tipsText: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
