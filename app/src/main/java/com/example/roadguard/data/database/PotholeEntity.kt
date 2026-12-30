// app/src/main/java/com/roadguard/data/database/PotholeEntity.kt
package com.roadguard.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "potholes")
data class PotholeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val latitude: Double,
    val longitude: Double,
    val severity: Int,
    val timestamp: Long,
    val speed: Float,
    val acceleration: Float,
    val synced: Boolean = false
)