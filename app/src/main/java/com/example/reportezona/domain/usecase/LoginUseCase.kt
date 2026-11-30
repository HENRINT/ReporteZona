package com.example.reportezona.domain.usecase

import com.example.reportezona.domain.model.UserSession
import com.example.reportezona.domain.repository.AuthRepository
import com.example.reportezona.domain.repository.SessionRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionRepository: SessionRepository
) {
    suspend operator fun invoke(email: String, pass: String): Result<UserSession> {
        if (email.isBlank() || pass.isBlank()) {
            return Result.failure(IllegalArgumentException("Por favor completa correo y contraseña"))
        }
        val result = authRepository.login(email.trim(), pass.trim())
        result.onSuccess { session ->
            sessionRepository.saveSession(session)
        }
        return result
    }
}
