package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlantTipDao {
    @Query("SELECT * FROM plant_tips")
    fun observeAllTips(): Flow<List<PlantTipEntity>>

    @Query("SELECT * FROM plant_tips")
    suspend fun getAllTipsOnce(): List<PlantTipEntity>

    @Query("SELECT COUNT(*) FROM plant_tips")
    suspend fun countTips(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tips: List<PlantTipEntity>)
}
