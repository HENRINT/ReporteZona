package com.example.reportezona.domain.usecase

import com.example.reportezona.domain.model.UserRole
import com.example.reportezona.domain.model.UserSession
import com.example.reportezona.domain.repository.AuthRepository
import com.example.reportezona.domain.repository.SessionRepository
import javax.inject.Inject

class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionRepository: SessionRepository
) {
    suspend operator fun invoke(email: String, pass: String, role: UserRole): Result<UserSession> {
        if (email.isBlank() || pass.isBlank()) {
            return Result.failure(IllegalArgumentException("Completa todos los campos obligatorios"))
        }
        val result = authRepository.register(email.trim(), pass.trim(), role)
        result.onSuccess { session ->
            sessionRepository.saveSession(session)
        }
        return result
    }
}
