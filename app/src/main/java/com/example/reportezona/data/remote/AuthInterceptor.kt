package com.example.reportezona.data.remote

import android.util.Log
import com.example.reportezona.data.local.SessionDataStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val sessionDataStore: SessionDataStore
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = try {
            runBlocking { sessionDataStore.getToken() }
        } catch (e: Exception) {
            null
        }

        Log.d("ReporteZonaDebug", "AuthInterceptor: Request URL=${original.url}, Token present=${!token.isNullOrBlank()}")

        val requestBuilder = original.newBuilder()
        if (!token.isNullOrBlank()) {
            requestBuilder.header("Authorization", "Bearer $token")
        }

        val response = chain.proceed(requestBuilder.build())
        Log.d("ReporteZonaDebug", "AuthInterceptor: Response Code=${response.code} for URL=${original.url}")

        if (response.code == 401) {
            Log.w("ReporteZonaDebug", "AuthInterceptor: Received 401 Unauthorized for URL=${original.url} (Session preserved against premature wipe)")
        }
        return response
    }
}
