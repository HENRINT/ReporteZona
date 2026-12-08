package com.example.reportezona.data.manager

import android.util.Log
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
            val token = try {
                FirebaseMessaging.getInstance().token.await()
            } catch (e: Exception) {
                null
            }
            if (!token.isNullOrBlank()) {
                Log.d("ReporteZonaDebug", "FcmTokenManager: Fetched FCM token: $token")
                val response = apiService.registerDevice(authHeader, DeviceRegisterDto(fcmToken = token))
                if (response.isSuccessful) {
                    Log.d("ReporteZonaDebug", "FcmTokenManager: Device token registered successfully on backend")
                } else {
                    Log.w("ReporteZonaDebug", "FcmTokenManager: Failed to register device token: ${response.code()}")
                }
            }
        } catch (e: Exception) {
            Log.e("ReporteZonaDebug", "FcmTokenManager: Error syncing token", e)
        }
    }
}
