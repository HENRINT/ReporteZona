package com.example.reportezona.domain.usecase

import com.example.reportezona.domain.model.IncidentStatus
import com.example.reportezona.domain.repository.IncidentRepository
import javax.inject.Inject

class UpdateIncidentStatusUseCase @Inject constructor(
    private val incidentRepository: IncidentRepository
) {
    suspend operator fun invoke(id: String, status: IncidentStatus): Result<Unit> {
        return incidentRepository.updateIncidentStatus(id, status)
    }

    suspend fun delete(id: String): Result<Unit> {
        return incidentRepository.deleteIncident(id)
    }
}
