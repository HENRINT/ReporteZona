package com.example.reportezona.data.repository

import com.example.reportezona.data.manager.FcmTokenManager
import com.example.reportezona.data.remote.ApiService
import com.example.reportezona.data.remote.dto.AuthRequestDto
import com.example.reportezona.data.remote.dto.ContactRequestDto
import com.example.reportezona.data.remote.toDomain
import com.example.reportezona.domain.model.UserRole
import com.example.reportezona.domain.model.UserSession
import com.example.reportezona.domain.repository.AuthRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class ErrorResponse(
    val detail: String? = null
)

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val fcmTokenManager: FcmTokenManager
) : AuthRepository {

    override suspend fun login(email: String, password: String): Result<UserSession> {
        return try {
            val response = apiService.login(AuthRequestDto(email = email, password = password))
            if (response.isSuccessful && response.body() != null) {
                val session = response.body()!!.toDomain()
                try {
                    fcmTokenManager.syncToken("Bearer ${session.token}")
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                Result.success(session)
            } else {
                val errorBody = response.errorBody()?.string()
                val errorDetail = try {
                    errorBody?.let { Json { ignoreUnknownKeys = true }.decodeFromString<ErrorResponse>(it).detail }
                } catch (e: Exception) {
                    null
                } ?: errorBody ?: "Error al iniciar sesión (HTTP ${response.code()})"
                Result.failure(Exception(errorDetail))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun register(email: String, password: String, role: UserRole): Result<UserSession> {
        return try {
            val response = apiService.register(AuthRequestDto(email = email, password = password, role = role.name))
            if (response.isSuccessful && response.body() != null) {
                val session = response.body()!!.toDomain()
                try {
                    fcmTokenManager.syncToken("Bearer ${session.token}")
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                Result.success(session)
            } else {
                val errorBody = response.errorBody()?.string()
                val errorDetail = try {
                    errorBody?.let { Json { ignoreUnknownKeys = true }.decodeFromString<ErrorResponse>(it).detail }
                } catch (e: Exception) {
                    null
                } ?: errorBody ?: "Error al registrarse (HTTP ${response.code()})"
                Result.failure(Exception(errorDetail))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendContact(name: String, email: String, message: String): Result<Unit> {
        return try {
            val response = apiService.sendContact(ContactRequestDto(name = name, email = email, message = message))
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }
}
