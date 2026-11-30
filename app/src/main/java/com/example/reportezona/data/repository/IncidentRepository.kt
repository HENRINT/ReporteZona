package com.example.reportezona.data.repository

import com.example.reportezona.data.model.IncidentCategory
import com.example.reportezona.data.model.IncidentReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class IncidentRepository {

    private val _reports = MutableStateFlow<List<IncidentReport>>(emptyList())
    val reports: StateFlow<List<IncidentReport>> = _reports.asStateFlow()

    init {
        // Cargar incidencias iniciales de demostración para una demo fluida e inmediata
        seedMockData()
    }

    fun addReport(report: IncidentReport) {
        _reports.update { currentList ->
            listOf(report) + currentList
        }
    }

    fun deleteReport(id: String) {
        _reports.update { currentList ->
            currentList.filterNot { it.id == id }
        }
    }

    private fun seedMockData() {
        val mockData = listOf(
            IncidentReport(
                category = IncidentCategory.BACHE,
                description = "Bache grande en el carril derecho afectando el tránsito.",
                latitude = 19.432608,
                longitude = -99.133209,
                timestamp = System.currentTimeMillis() - 1000 * 60 * 30 // Hace 30 min
            ),
            IncidentReport(
                category = IncidentCategory.ACCIDENTE,
                description = "Choque por alcance entre dos vehículos. Bloquea carril central.",
                latitude = 19.434110,
                longitude = -99.138400,
                timestamp = System.currentTimeMillis() - 1000 * 60 * 120 // Hace 2 horas
            ),
            IncidentReport(
                category = IncidentCategory.REPARACION,
                description = "Zanja abierta sin señalización adecuada por fuga de agua.",
                latitude = 19.428500,
                longitude = -99.141200,
                timestamp = System.currentTimeMillis() - 1000 * 60 * 360 // Hace 6 horas
            )
        )
        _reports.value = mockData
    }
}
