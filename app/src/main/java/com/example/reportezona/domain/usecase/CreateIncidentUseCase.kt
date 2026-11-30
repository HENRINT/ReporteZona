package com.example.reportezona.domain.usecase

import com.example.reportezona.domain.model.IncidentReport
import com.example.reportezona.domain.repository.IncidentRepository
import javax.inject.Inject

class CreateIncidentUseCase @Inject constructor(
    private val incidentRepository: IncidentRepository
) {
    suspend operator fun invoke(incident: IncidentReport): Result<Unit> {
        if (incident.description.isBlank()) {
            return Result.failure(IllegalArgumentException("La descripción no puede estar vacía"))
        }
        return incidentRepository.createIncident(incident)
    }
}
