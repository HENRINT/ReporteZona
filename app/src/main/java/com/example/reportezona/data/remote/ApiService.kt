package com.example.reportezona.data.remote

import com.example.reportezona.data.remote.dto.AuthRequestDto
import com.example.reportezona.data.remote.dto.AuthResponseDto
import com.example.reportezona.data.remote.dto.ContactRequestDto
import com.example.reportezona.data.remote.dto.DeviceRegisterDto
import com.example.reportezona.data.remote.dto.IncidentDto
import com.example.reportezona.data.remote.dto.UpdateStatusDto
import com.example.reportezona.data.remote.dto.UploadResponseDto
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("auth/login")
    suspend fun login(@Body request: AuthRequestDto): Response<AuthResponseDto>

    @POST("auth/register")
    suspend fun register(@Body request: AuthRequestDto): Response<AuthResponseDto>

    @GET("incidents")
    suspend fun getIncidents(): Response<List<IncidentDto>>

    @GET("incidents/nearby")
    suspend fun getNearbyIncidents(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("category") category: String,
        @Query("radius_meters") radiusMeters: Double = 50.0
    ): Response<List<IncidentDto>>

    @POST("incidents")
    suspend fun createIncident(@Body incident: IncidentDto): Response<IncidentDto>

    @PATCH("incidents/{id}/status")
    suspend fun updateIncidentStatus(
        @Path("id") id: String,
        @Body body: UpdateStatusDto
    ): Response<Unit>

    @DELETE("incidents/{id}")
    suspend fun deleteIncident(@Path("id") id: String): Response<Unit>

    @POST("contact")
    suspend fun sendContact(@Body request: ContactRequestDto): Response<Unit>

    @POST("devices")
    suspend fun registerDevice(
        @Header("Authorization") authHeader: String? = null,
        @Body body: DeviceRegisterDto
    ): Response<Unit>

    @Multipart
    @POST("incidents/upload")
    suspend fun uploadPhoto(
        @Part file: MultipartBody.Part
    ): Response<UploadResponseDto>
}
