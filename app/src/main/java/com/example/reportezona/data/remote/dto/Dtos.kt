package com.example.reportezona.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class AuthRequestDto(
    val email: String,
    val password: String,
    val role: String? = null
)

@Serializable
data class AuthResponseDto(
    val token: String,
    val email: String,
    val role: String
)

@Serializable
data class IncidentDto(
    val id: String,
    val category: String,
    val description: String,
    val photoUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val status: String = "PENDIENTE",
    val timestamp: Long
)

@Serializable
data class ContactRequestDto(
    val name: String,
    val email: String,
    val message: String
)

@Serializable
data class UpdateStatusDto(
    val status: String
)

@Serializable
data class DeviceRegisterDto(
    val fcmToken: String,
    val platform: String = "ANDROID"
)

@Serializable
data class UploadResponseDto(
    val url: String? = null,
    val photoUrl: String? = null,
    val imageUrl: String? = null
)
