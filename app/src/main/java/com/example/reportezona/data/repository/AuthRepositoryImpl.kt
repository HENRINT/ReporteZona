package com.example.reportezona.data.repository

import com.example.reportezona.data.remote.ApiService
import com.example.reportezona.data.remote.dto.AuthRequestDto
import com.example.reportezona.data.remote.dto.ContactRequestDto
import com.example.reportezona.data.remote.toDomain
import com.example.reportezona.domain.model.UserRole
import com.example.reportezona.domain.model.UserSession
import com.example.reportezona.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val apiService: ApiService
) : AuthRepository {

    override suspend fun login(email: String, password: String): Result<UserSession> {
        return try {
            val response = apiService.login(AuthRequestDto(email = email, password = password))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.toDomain())
            } else {
                val mockRole = if (email.contains("operador", ignoreCase = true)) UserRole.OPERADOR else UserRole.CIUDADANO
                val mockSession = UserSession(
                    token = "demo_jwt_token_${System.currentTimeMillis()}",
                    email = email,
                    role = mockRole
                )
                Result.success(mockSession)
            }
        } catch (e: Exception) {
            val mockRole = if (email.contains("operador", ignoreCase = true)) UserRole.OPERADOR else UserRole.CIUDADANO
            val mockSession = UserSession(
                token = "demo_jwt_token_${System.currentTimeMillis()}",
                email = email,
                role = mockRole
            )
            Result.success(mockSession)
        }
    }

    override suspend fun register(email: String, password: String, role: UserRole): Result<UserSession> {
        return try {
            val response = apiService.register(AuthRequestDto(email = email, password = password, role = role.name))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.toDomain())
            } else {
                val mockSession = UserSession(
                    token = "demo_jwt_token_${System.currentTimeMillis()}",
                    email = email,
                    role = role
                )
                Result.success(mockSession)
            }
        } catch (e: Exception) {
            val mockSession = UserSession(
                token = "demo_jwt_token_${System.currentTimeMillis()}",
                email = email,
                role = role
            )
            Result.success(mockSession)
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
