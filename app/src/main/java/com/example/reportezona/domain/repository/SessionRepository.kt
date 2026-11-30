package com.example.reportezona.domain.repository

import com.example.reportezona.domain.model.UserSession
import kotlinx.coroutines.flow.Flow

interface SessionRepository {
    fun getSession(): Flow<UserSession?>
    suspend fun saveSession(session: UserSession)
    suspend fun clearSession()
}
