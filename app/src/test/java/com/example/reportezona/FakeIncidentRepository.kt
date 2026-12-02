package com.example.reportezona

import com.example.reportezona.domain.model.IncidentReport
import com.example.reportezona.domain.model.IncidentStatus
import com.example.reportezona.domain.repository.IncidentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeIncidentRepository : IncidentRepository {

    private val incidentsFlow = MutableStateFlow<List<IncidentReport>>(emptyList())
    var shouldFailRefresh = false
    var refreshError: Throwable = RuntimeException("Sin conexión")
    var shouldFailCreate = false
    var lastUpdatedStatus: Pair<String, IncidentStatus>? = null
    var lastDeletedId: String? = null

    fun setInitialIncidents(items: List<IncidentReport>) {
        incidentsFlow.value = items
    }

    override fun getIncidents(): Flow<List<IncidentReport>> = incidentsFlow

    override suspend fun refreshIncidents(): Result<Unit> {
        return if (shouldFailRefresh) Result.failure(refreshError)
        else Result.success(Unit)
    }

    override suspend fun createIncident(incident: IncidentReport): Result<Unit> {
        if (shouldFailCreate) return Result.failure(RuntimeException("Error al guardar"))
        incidentsFlow.value = incidentsFlow.value + incident
        return Result.success(Unit)
    }

    override suspend fun updateIncidentStatus(id: String, status: IncidentStatus): Result<Unit> {
        lastUpdatedStatus = id to status
        incidentsFlow.value = incidentsFlow.value.map {
            if (it.id == id) it.copy(status = status) else it
        }
        return Result.success(Unit)
    }

    override suspend fun deleteIncident(id: String): Result<Unit> {
        lastDeletedId = id
        incidentsFlow.value = incidentsFlow.value.filterNot { it.id == id }
        return Result.success(Unit)
    }

    override suspend fun syncPendingIncidents(): Result<Unit> = Result.success(Unit)
}