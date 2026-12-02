package com.example.reportezona

import com.example.reportezona.domain.model.UserSession
import com.example.reportezona.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSessionRepository : SessionRepository {

    private val sessionFlow = MutableStateFlow<UserSession?>(null)

    override fun getSession(): Flow<UserSession?> = sessionFlow

    override suspend fun saveSession(session: UserSession) {
        sessionFlow.value = session
    }

    override suspend fun clearSession() {
        sessionFlow.value = null
    }
}