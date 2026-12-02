package com.example.reportezona

import com.example.reportezona.domain.model.IncidentCategory
import com.example.reportezona.domain.model.IncidentReport
import com.example.reportezona.domain.model.IncidentStatus
import com.example.reportezona.domain.usecase.CreateIncidentUseCase
import com.example.reportezona.domain.usecase.UpdateIncidentStatusUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class IncidentUseCasesTest {

    private lateinit var fakeRepository: FakeIncidentRepository
    private lateinit var createIncidentUseCase: CreateIncidentUseCase
    private lateinit var updateIncidentStatusUseCase: UpdateIncidentStatusUseCase

    @Before
    fun setUp() {
        fakeRepository = FakeIncidentRepository()
        createIncidentUseCase = CreateIncidentUseCase(fakeRepository)
        updateIncidentStatusUseCase = UpdateIncidentStatusUseCase(fakeRepository)
    }

    @Test
    fun `createIncident falla cuando la descripcion esta vacia`() = runTest {
        val invalidReport = IncidentReport(
            category = IncidentCategory.BACHE,
            description = "   "
        )

        val result = createIncidentUseCase(invalidReport)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertTrue(fakeRepository.getIncidents().first().isEmpty())
    }

    @Test
    fun `createIncident guarda el reporte en el repositorio cuando es valido`() = runTest {
        val validReport = IncidentReport(
            id = "rep-01",
            category = IncidentCategory.ACCIDENTE,
            description = "Choque en avenida principal",
            latitude = 20.6597,
            longitude = -103.3496
        )

        val result = createIncidentUseCase(validReport)

        assertTrue(result.isSuccess)
        val stored = fakeRepository.getIncidents().first()
        assertEquals(1, stored.size)
        assertEquals("rep-01", stored.first().id)
        assertEquals(IncidentStatus.PENDIENTE, stored.first().status)
    }

    @Test
    fun `updateIncidentStatus actualiza el estado y delete elimina el reporte`() = runTest {
        val initial = IncidentReport(
            id = "rep-02",
            category = IncidentCategory.REPARACION,
            description = "Fuga de agua en banqueta"
        )
        fakeRepository.setInitialIncidents(listOf(initial))

        val updateResult = updateIncidentStatusUseCase("rep-02", IncidentStatus.RESUELTO)
        assertTrue(updateResult.isSuccess)
        assertEquals(IncidentStatus.RESUELTO, fakeRepository.getIncidents().first().first().status)

        val deleteResult = updateIncidentStatusUseCase.delete("rep-02")
        assertTrue(deleteResult.isSuccess)
        assertTrue(fakeRepository.getIncidents().first().isEmpty())
    }
}
