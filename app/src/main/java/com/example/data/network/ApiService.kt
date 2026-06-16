package com.example.data.network

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    @POST("sessions")
    suspend fun createSession(
        @Header("Authorization") token: String,
        @Body sessionData: SessionRequest
    ): Response<ResponseBody>

    @POST("readings")
    suspend fun uploadReadings(
        @Header("Authorization") token: String,
        @Body readings: List<ReadingRequest>
    ): Response<ResponseBody>

    @GET("sessions")
    suspend fun getAllSessions(): Response<SessionsResponse>

    @GET("coverage")
    suspend fun getCoverageGrids(
        @Query("format") format: String = "geojson"
    ): Response<ResponseBody>

    @POST("export")
    suspend fun triggerDataExport(
        @Body exportParams: ExportRequest
    ): Response<ResponseBody>
}

// Data Transfer Objects for JSON request/response modeling
data class SessionRequest(
    val id: String,
    val start_time: String,
    val end_time: String?,
    val duration: String?,
    val upload_status: String = "Synced"
)

data class ReadingRequest(
    val session_id: String,
    val timestamp: Long,
    val latitude: Double,
    val longitude: Double,
    val rsrp: Int,
    val rsrq: Int,
    val sinr: Int,
    val rssi: Int?,
    val cell_id: String?,
    val operator_name: String?,
    val network_type: String?,
    val gps_accuracy: Float?
)

data class ExportRequest(
    val format: String, // "csv" or "geojson"
    val session_id: String? = null
)

data class SessionsResponse(
    val success: Boolean,
    val count: Int,
    val data: List<NetworkSession>
)

data class NetworkSession(
    val id: String,
    val start_time: String,
    val end_time: String?,
    val duration: String?,
    val upload_status: String,
    val readingCount: Int?
)
