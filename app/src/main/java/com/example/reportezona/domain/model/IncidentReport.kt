package com.example.reportezona.domain.model

import java.util.UUID

enum class IncidentCategory(val displayName: String) {
    BACHE("Bache"),
    REPARACION("Reparación Vial"),
    ACCIDENTE("Accidente"),
    OTRO("Otro")
}

enum class IncidentStatus(val displayName: String) {
    PENDIENTE("Pendiente"),
    EN_PROCESO("En Proceso"),
    RESUELTO("Resuelto")
}

data class IncidentReport(
    val id: String = UUID.randomUUID().toString(),
    val category: IncidentCategory,
    val description: String,
    val photoUri: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val status: IncidentStatus = IncidentStatus.PENDIENTE,
    val timestamp: Long = System.currentTimeMillis(),
    val isPendingSync: Boolean = false
)
