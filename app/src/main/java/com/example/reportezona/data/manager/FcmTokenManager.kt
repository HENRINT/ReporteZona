package com.example.reportezona.data.manager

import android.util.Log
import com.example.reportezona.data.local.SessionDataStore
import com.example.reportezona.data.remote.ApiService
import com.example.reportezona.data.remote.dto.DeviceRegisterDto
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FcmTokenManager @Inject constructor(
    private val apiService: ApiService,
    private val sessionDataStore: SessionDataStore
) {
    companion object {
        private const val TAG = "FcmTokenManager"
    }

    suspend fun syncToken(authHeader: String? = null) {
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isNotBlank()) {
                val header = authHeader?.takeIf { it.isNotBlank() }
                    ?: sessionDataStore.getToken()?.let { "Bearer $it" }

                if (header.isNullOrBlank()) {
                    Log.w(TAG, "No active session token found; skipping device FCM registration.")
                    return
                }

                val response = apiService.registerDevice(header, DeviceRegisterDto(fcmToken = token))
                if (response.isSuccessful) {
                    Log.d(TAG, "Device FCM token successfully registered on backend.")
                } else {
                    Log.e(TAG, "Failed to register FCM token: HTTP ${response.code()} - ${response.errorBody()?.string()}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing FCM token", e)
        }
    }
}
