// app/src/main/java/com/roadguard/data/database/PotholeDao.kt
package com.roadguard.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PotholeDao {

    @Insert
    suspend fun insertPothole(pothole: PotholeEntity): Long

    @Query("SELECT * FROM potholes ORDER BY timestamp DESC")
    fun getAllPotholes(): Flow<List<PotholeEntity>>

    @Query("SELECT * FROM potholes WHERE synced = 0 ORDER BY timestamp ASC")
    suspend fun getUnsyncedPotholes(): List<PotholeEntity>

    @Query("UPDATE potholes SET synced = 1 WHERE id = :id")
    suspend fun markAsSynced(id: Long)

    @Query("DELETE FROM potholes WHERE synced = 1 AND timestamp < :cutoffDate")
    suspend fun deleteOldSyncedPotholes(cutoffDate: Long)

    @Query("SELECT COUNT(*) FROM potholes WHERE synced = 0")
    suspend fun getUnsyncedCount(): Int
}