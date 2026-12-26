package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(
    tableName = "ai_analysis_cache",
    indices = [Index(value = ["createdAtMillis"])]
)
data class AiAnalysisCacheEntity(
    @PrimaryKey
    val cacheKey: String,
    val analysisType: String, // "identify" or "diagnose"
    val imageHash: String,
    val languageCode: String,
    val jsonPayload: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface AiAnalysisCacheDao {
    @Query("SELECT * FROM ai_analysis_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getByKey(cacheKey: String): AiAnalysisCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: AiAnalysisCacheEntity)

    @Query("DELETE FROM ai_analysis_cache WHERE cacheKey = :cacheKey")
    suspend fun deleteByKey(cacheKey: String)

    @Query("DELETE FROM ai_analysis_cache WHERE createdAtMillis < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)

    @Query(
        """
        DELETE FROM ai_analysis_cache
        WHERE cacheKey NOT IN (
            SELECT cacheKey FROM ai_analysis_cache
            ORDER BY createdAtMillis DESC
            LIMIT :maxEntries
        )
        """
    )
    suspend fun trimToMaxEntries(maxEntries: Int)

    @Query("DELETE FROM ai_analysis_cache")
    suspend fun clearAll()
}
