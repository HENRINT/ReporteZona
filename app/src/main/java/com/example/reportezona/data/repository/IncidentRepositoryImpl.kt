package com.example.reportezona.data.repository

import com.example.reportezona.data.local.IncidentDao
import com.example.reportezona.data.remote.ApiService
import com.example.reportezona.data.remote.dto.UpdateStatusDto
import com.example.reportezona.data.remote.toDomain
import com.example.reportezona.data.remote.toDto
import com.example.reportezona.data.remote.toEntity
import com.example.reportezona.domain.model.IncidentReport
import com.example.reportezona.domain.model.IncidentStatus
import com.example.reportezona.domain.repository.IncidentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IncidentRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val incidentDao: IncidentDao
) : IncidentRepository {

    override fun getIncidents(): Flow<List<IncidentReport>> {
        return incidentDao.getAllIncidents().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun refreshIncidents(): Result<Unit> {
        return try {
            val response = apiService.getIncidents()
            if (response.isSuccessful && response.body() != null) {
                val dtos = response.body()!!
                val entities = dtos.map { it.toDomain().toEntity() }
                incidentDao.insertIncidents(entities)
                Result.success(Unit)
            } else if (response.code() == 401) {
                Result.failure(IllegalStateException("UNAUTHORIZED"))
            } else {
                Result.failure(Exception("Error servidor: ${response.code()}"))
            }
        } catch (e: Exception) {
            // Fallback transparente a la caché local Room sin crashear cuando no hay internet
            Result.failure(e)
        }
    }

    override suspend fun createIncident(incident: IncidentReport): Result<Unit> {
        return try {
            val response = apiService.createIncident(incident.toDto())
            if (response.isSuccessful && response.body() != null) {
                val savedIncident = response.body()!!.toDomain()
                incidentDao.insertIncident(savedIncident.toEntity())
                Result.success(Unit)
            } else {
                // Guardar localmente como pendiente de sincronización
                val pendingIncident = incident.copy(isPendingSync = true)
                incidentDao.insertIncident(pendingIncident.toEntity())
                Result.success(Unit)
            }
        } catch (e: Exception) {
            // Modo Offline: Guardar localmente en Room sin perder el reporte
            val pendingIncident = incident.copy(isPendingSync = true)
            incidentDao.insertIncident(pendingIncident.toEntity())
            Result.success(Unit)
        }
    }

    override suspend fun updateIncidentStatus(id: String, status: IncidentStatus): Result<Unit> {
        return try {
            val response = apiService.updateIncidentStatus(id, UpdateStatusDto(status.name))
            if (response.isSuccessful) {
                incidentDao.updateStatus(id, status.name)
                Result.success(Unit)
            } else {
                incidentDao.updateStatus(id, status.name)
                Result.success(Unit)
            }
        } catch (e: Exception) {
            incidentDao.updateStatus(id, status.name)
            Result.success(Unit)
        }
    }

    override suspend fun deleteIncident(id: String): Result<Unit> {
        return try {
            apiService.deleteIncident(id)
            incidentDao.deleteIncident(id)
            Result.success(Unit)
        } catch (e: Exception) {
            incidentDao.deleteIncident(id)
            Result.success(Unit)
        }
    }

    override suspend fun syncPendingIncidents(): Result<Unit> {
        return try {
            val pending = incidentDao.getPendingIncidents()
            for (entity in pending) {
                val domain = entity.toDomain()
                val response = apiService.createIncident(domain.toDto())
                if (response.isSuccessful) {
                    incidentDao.insertIncident(domain.copy(isPendingSync = false).toEntity())
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
