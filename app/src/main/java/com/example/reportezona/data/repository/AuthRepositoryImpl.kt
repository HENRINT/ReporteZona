package com.example.reportezona.data.repository

import com.example.reportezona.data.manager.FcmTokenManager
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
                val errorMsg = if (response.code() == 401) "Credenciales incorrectas" else "Error de inicio de sesión (${response.code()})"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error de conexión al servidor: ${e.localizedMessage}"))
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
                val errorMsg = if (response.code() == 400) "El usuario ya existe o datos inválidos" else "Error al registrarse (${response.code()})"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error de conexión al servidor: ${e.localizedMessage}"))
        }
    }

    override suspend fun sendContact(name: String, email: String, message: String): Result<Unit> {
        return try {
            val response = apiService.sendContact(ContactRequestDto(name = name, email = email, message = message))
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error al enviar mensaje (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
