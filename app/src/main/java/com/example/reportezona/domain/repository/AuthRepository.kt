package com.example.reportezona.domain.repository

import com.example.reportezona.domain.model.UserRole
import com.example.reportezona.domain.model.UserSession

interface AuthRepository {
    suspend fun login(email: String, password: String): Result<UserSession>
    suspend fun register(email: String, password: String, role: UserRole): Result<UserSession>
    suspend fun sendContact(name: String, email: String, message: String): Result<Unit>
}
