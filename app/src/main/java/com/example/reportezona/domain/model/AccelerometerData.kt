package com.example.reportezona.domain.model

/**
 * Modelo de datos capturados por el sensor de Acelerómetro (3er Hardware).
 * Permite detectar movimientos bruscos o impactos al capturar un reporte de incidente.
 */
data class AccelerometerData(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val magnitude: Float = 0f,
    val isImpactDetected: Boolean = false
)
