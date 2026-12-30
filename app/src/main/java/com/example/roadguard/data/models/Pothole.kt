// app/src/main/java/com/roadguard/data/models/Pothole.kt
package com.roadguard.data.models

import com.google.gson.annotations.SerializedName
import java.util.Date

data class Pothole(
    val id: String = "",
    val latitude: Double,
    val longitude: Double,
    val severity: Int, // 1-5 (1=light, 5=severe)
    val timestamp: Long = System.currentTimeMillis(),
    val speed: Float = 0f,
    val acceleration: Float = 0f
)

data class PotholeResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String,

    @SerializedName("data")
    val data: Pothole?
)