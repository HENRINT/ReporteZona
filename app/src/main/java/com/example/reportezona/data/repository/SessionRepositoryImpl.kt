package com.example.reportezona.data.repository

import com.example.reportezona.data.local.SessionDataStore
import com.example.reportezona.domain.model.UserSession
import com.example.reportezona.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepositoryImpl @Inject constructor(
    private val sessionDataStore: SessionDataStore
) : SessionRepository {

    override fun getSession(): Flow<UserSession?> = sessionDataStore.sessionFlow

    override suspend fun saveSession(session: UserSession) {
        sessionDataStore.saveSession(session)
    }

    override suspend fun clearSession() {
        sessionDataStore.clearSession()
    }
}
