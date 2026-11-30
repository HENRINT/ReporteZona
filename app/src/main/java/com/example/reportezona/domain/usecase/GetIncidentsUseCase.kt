package com.example.reportezona.domain.usecase

import com.example.reportezona.domain.model.IncidentReport
import com.example.reportezona.domain.repository.IncidentRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetIncidentsUseCase @Inject constructor(
    private val incidentRepository: IncidentRepository
) {
    operator fun invoke(): Flow<List<IncidentReport>> = incidentRepository.getIncidents()

    suspend fun refresh(): Result<Unit> = incidentRepository.refreshIncidents()
}
