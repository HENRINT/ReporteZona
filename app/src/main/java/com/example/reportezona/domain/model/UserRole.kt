package com.example.reportezona.domain.model

/**
 * Roles de usuario soportados en ReporteZona para la RBAC (Control de acceso basado en roles).
 */
enum class UserRole {
    CIUDADANO,
    OPERADOR
}

/**
 * Modelo de sesión del usuario autenticado.
 */
data class UserSession(
    val token: String,
    val email: String,
    val role: UserRole
)
