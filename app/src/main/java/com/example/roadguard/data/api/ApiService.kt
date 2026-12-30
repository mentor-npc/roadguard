// app/src/main/java/com/roadguard/data/api/ApiService.kt
package com.roadguard.data.api

import com.roadguard.data.models.Pothole
import com.roadguard.data.models.PotholeResponse
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    @POST("/api/potholes")
    suspend fun reportPothole(
        @Body pothole: Pothole
    ): Response<PotholeResponse>

    @GET("/api/potholes/nearby")
    suspend fun getNearbyPotholes(
        @Query("lat") latitude: Double,
        @Query("lng") longitude: Double,
        @Query("radius") radius: Double = 100.0
    ): Response<List<Pothole>>

    @POST("/api/potholes/batch")
    suspend fun reportBatchPotholes(
        @Body potholes: List<Pothole>
    ): Response<PotholeResponse>
}