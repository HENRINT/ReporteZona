package com.example.reportezona.data.remote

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

        val requestBuilder = original.newBuilder()
        if (!token.isNullOrBlank()) {
            requestBuilder.header("Authorization", "Bearer $token")
        }

        val response = chain.proceed(requestBuilder.build())
        if (response.code == 401 && !original.url.encodedPath.contains("auth/")) {
            try {
                runBlocking { sessionDataStore.clearSession() }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return response
    }
}
