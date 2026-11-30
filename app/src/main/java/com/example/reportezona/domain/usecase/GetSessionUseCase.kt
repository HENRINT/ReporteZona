package com.example.reportezona.domain.usecase

import com.example.reportezona.domain.model.UserSession
import com.example.reportezona.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetSessionUseCase @Inject constructor(
    private val sessionRepository: SessionRepository
) {
    operator fun invoke(): Flow<UserSession?> = sessionRepository.getSession()
}
