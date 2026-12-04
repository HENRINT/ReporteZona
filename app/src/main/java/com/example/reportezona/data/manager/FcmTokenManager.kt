package com.example.reportezona.data.manager

import com.example.reportezona.data.remote.ApiService
import com.example.reportezona.data.remote.dto.DeviceRegisterDto
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FcmTokenManager @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun syncToken(authHeader: String? = null) {
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isNotBlank()) {
                apiService.registerDevice(authHeader, DeviceRegisterDto(fcmToken = token))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
