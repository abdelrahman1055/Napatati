package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CareLogDao {
    @Query("SELECT * FROM care_logs WHERE plantId = :plantId ORDER BY timestampMillis DESC")
    fun observeLogsForPlant(plantId: Long): Flow<List<CareLogEntity>>

    /** Newest [limit] logs for one plant; the screen raises [limit] as the user asks for more. */
    @Query(
        "SELECT * FROM care_logs WHERE plantId = :plantId " +
            "ORDER BY timestampMillis DESC LIMIT :limit"
    )
    fun observeRecentLogsForPlant(plantId: Long, limit: Int): Flow<List<CareLogEntity>>

    @Query("SELECT * FROM care_logs ORDER BY timestampMillis DESC")
    suspend fun getAllLogsOnce(): List<CareLogEntity>

    @Insert
    suspend fun insertLog(log: CareLogEntity)

    @Insert
    suspend fun insertAll(logs: List<CareLogEntity>)

    @Query("DELETE FROM care_logs")
    suspend fun deleteAllLogs()
}
