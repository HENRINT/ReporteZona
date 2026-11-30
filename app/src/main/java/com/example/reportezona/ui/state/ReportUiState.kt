package com.example.reportezona.ui.state

import android.net.Uri
import com.example.reportezona.data.model.IncidentCategory
import com.example.reportezona.data.model.IncidentReport

/**
 * Estado general de la UI para la pantalla principal y lista de reportes.
 */
data class ReportListUiState(
    val reports: List<IncidentReport> = emptyList(),
    val isLoading: Boolean = false,
    val userMessage: String? = null
)

/**
 * Estado del formulario de creación de reporte.
 */
data class CreateReportFormState(
    val category: IncidentCategory = IncidentCategory.BACHE,
    val description: String = "",
    val tempPhotoUri: Uri? = null,
    val capturedPhotoPath: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isFetchingLocation: Boolean = false,
    val locationError: String? = null,
    val isSaving: Boolean = false,
    val showCreateDialog: Boolean = false
) {
    val isValid: Boolean
        get() = description.isNotBlank() && (capturedPhotoPath != null || tempPhotoUri != null)
}
