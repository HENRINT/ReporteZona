package com.example.reportezona

import com.example.reportezona.domain.model.UserRole
import com.example.reportezona.domain.model.UserSession
import com.example.reportezona.domain.repository.AuthRepository

class FakeAuthRepository : AuthRepository {

    var shouldFailAuth = false
    var authErrorMessage = "Credenciales inválidas"
    var lastRegisteredRole: UserRole? = null

    override suspend fun login(email: String, password: String): Result<UserSession> {
        if (shouldFailAuth) {
            return Result.failure(RuntimeException(authErrorMessage))
        }
        val role = if (email.contains("operador")) UserRole.OPERADOR else UserRole.CIUDADANO
        return Result.success(
            UserSession(
                token = "fake-jwt-token-123",
                email = email,
                role = role
            )
        )
    }

    override suspend fun register(email: String, password: String, role: UserRole): Result<UserSession> {
        if (shouldFailAuth) {
            return Result.failure(RuntimeException(authErrorMessage))
        }
        lastRegisteredRole = role
        return Result.success(
            UserSession(
                token = "fake-jwt-register-456",
                email = email,
                role = role
            )
        )
    }

    override suspend fun sendContact(name: String, email: String, message: String): Result<Unit> {
        return if (shouldFailAuth) Result.failure(RuntimeException("Error de envío"))
        else Result.success(Unit)
    }
}