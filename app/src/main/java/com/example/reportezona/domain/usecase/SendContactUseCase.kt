package com.example.reportezona.domain.usecase

import com.example.reportezona.domain.repository.AuthRepository
import javax.inject.Inject

class SendContactUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(name: String, email: String, message: String): Result<Unit> {
        if (name.isBlank() || email.isBlank() || message.isBlank()) {
            return Result.failure(IllegalArgumentException("Todos los campos del formulario de contacto son requeridos"))
        }
        return authRepository.sendContact(name.trim(), email.trim(), message.trim())
    }
}
