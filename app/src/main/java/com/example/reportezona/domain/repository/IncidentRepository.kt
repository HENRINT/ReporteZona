package com.example.reportezona.domain.repository

import com.example.reportezona.domain.model.IncidentReport
import com.example.reportezona.domain.model.IncidentStatus
import kotlinx.coroutines.flow.Flow

interface IncidentRepository {
    fun getIncidents(): Flow<List<IncidentReport>>
    suspend fun refreshIncidents(): Result<Unit>
    suspend fun createIncident(incident: IncidentReport): Result<Unit>
    suspend fun updateIncidentStatus(id: String, status: IncidentStatus): Result<Unit>
    suspend fun deleteIncident(id: String): Result<Unit>
    suspend fun syncPendingIncidents(): Result<Unit>
    suspend fun findNearbyDuplicates(lat: Double, lng: Double, category: String): List<IncidentReport>
}
