package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiagnosisHistoryDao {
    @Query("SELECT * FROM diagnosis_history ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<DiagnosisHistoryEntity>>

    @Query("SELECT * FROM diagnosis_history ORDER BY timestampMillis DESC")
    suspend fun getAllOnce(): List<DiagnosisHistoryEntity>

    @Insert
    suspend fun insert(item: DiagnosisHistoryEntity): Long

    @Insert
    suspend fun insertAll(items: List<DiagnosisHistoryEntity>): List<Long>

    @Query("DELETE FROM diagnosis_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM diagnosis_history")
    suspend fun deleteAll()
}

@Dao
interface IdentificationHistoryDao {
    @Query("SELECT * FROM identification_history ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<IdentificationHistoryEntity>>

    @Query("SELECT * FROM identification_history ORDER BY timestampMillis DESC")
    suspend fun getAllOnce(): List<IdentificationHistoryEntity>

    @Insert
    suspend fun insert(item: IdentificationHistoryEntity): Long

    @Insert
    suspend fun insertAll(items: List<IdentificationHistoryEntity>): List<Long>

    @Query("DELETE FROM identification_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM identification_history")
    suspend fun deleteAll()
}
