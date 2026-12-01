package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CareLogDao {
    @Query("SELECT * FROM care_logs WHERE plantId = :plantId ORDER BY timestampMillis DESC")
    fun observeLogsForPlant(plantId: Long): Flow<List<CareLogEntity>>

    @Insert
    suspend fun insertLog(log: CareLogEntity)

    @Query("DELETE FROM care_logs")
    suspend fun deleteAllLogs()
}
