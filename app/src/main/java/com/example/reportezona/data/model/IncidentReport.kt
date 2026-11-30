package com.example.reportezona.data.model

import java.util.UUID

/**
 * Categorías de incidencias urbanas soportadas en ReporteZona.
 */
enum class IncidentCategory(val displayName: String, val description: String) {
    BACHE("Bache", "Daño en la carpeta asfáltica o bache profundo"),
    REPARACION("Reparación Vial", "Obras en la vía, tuberías o mantenimiento"),
    ACCIDENTE("Accidente", "Colisión vehicular u otro percance vial"),
    OTRO("Otro", "Falla en alumbrado, basura u otra incidencia")
}

/**
 * Modelo de datos que representa una incidencia urbana reportada por el usuario.
 */
data class IncidentReport(
    val id: String = UUID.randomUUID().toString(),
    val category: IncidentCategory,
    val description: String,
    val photoUri: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timestamp: Long = System.currentTimeMillis()
)
