package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlantDao {
    @Query("SELECT * FROM plants ORDER BY createdAtMillis DESC")
    fun observeAllPlants(): Flow<List<PlantEntity>>

    @Query("SELECT * FROM plants")
    suspend fun getAllPlantsOnce(): List<PlantEntity>

    @Query("SELECT * FROM plants WHERE id = :id LIMIT 1")
    suspend fun getPlantById(id: Long): PlantEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlant(plant: PlantEntity): Long

    /** One transaction for a whole restore instead of one insert per plant. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlants(plants: List<PlantEntity>): List<Long>

    @Query("UPDATE plants SET lastWateredEpochDay = :epochDay WHERE id = :id")
    suspend fun markWatered(id: Long, epochDay: Long)

    @Query("UPDATE plants SET lastFertilizedEpochDay = :epochDay WHERE id = :id")
    suspend fun markFertilized(id: Long, epochDay: Long)

    @Query("UPDATE plants SET lastPrunedEpochDay = :epochDay WHERE id = :id")
    suspend fun markPruned(id: Long, epochDay: Long)

    @Query("DELETE FROM plants WHERE id = :id")
    suspend fun deletePlantById(id: Long)

    @Query("DELETE FROM plants")
    suspend fun deleteAllPlants()
}
