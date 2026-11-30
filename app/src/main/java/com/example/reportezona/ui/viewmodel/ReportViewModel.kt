package com.example.reportezona.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reportezona.data.model.IncidentCategory
import com.example.reportezona.data.model.IncidentReport
import com.example.reportezona.data.repository.IncidentRepository
import com.example.reportezona.ui.state.CreateReportFormState
import com.example.reportezona.ui.state.ReportListUiState
import com.example.reportezona.util.ImageUtils
import com.example.reportezona.util.LocationUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ReportViewModel(
    private val repository: IncidentRepository = IncidentRepository()
) : ViewModel() {

    private val _listUiState = MutableStateFlow(ReportListUiState())
    val listUiState: StateFlow<ReportListUiState> = _listUiState.asStateFlow()

    private val _formState = MutableStateFlow(CreateReportFormState())
    val formState: StateFlow<CreateReportFormState> = _formState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.reports.collect { reportsList ->
                _listUiState.update { it.copy(reports = reportsList) }
            }
        }
    }

    fun openCreateDialog() {
        _formState.update { it.copy(showCreateDialog = true) }
    }

    fun dismissCreateDialog() {
        _formState.update { CreateReportFormState() }
    }

    fun updateCategory(category: IncidentCategory) {
        _formState.update { it.copy(category = category) }
    }

    fun updateDescription(description: String) {
        _formState.update { it.copy(description = description) }
    }

    /**
     * Prepara una URI de archivo temporal para que la aplicación de Cámara capture la foto.
     */
    fun prepareCameraUri(context: Context): Uri {
        val uri = ImageUtils.createTempImageUri(context)
        _formState.update { it.copy(tempPhotoUri = uri) }
        return uri
    }

    /**
     * Llamado tras capturar la foto exitosamente con la Cámara.
     * Procesa y comprime la imagen en segundo plano.
     */
    fun onPhotoCaptured(context: Context) {
        val tempUri = _formState.value.tempPhotoUri ?: return

        viewModelScope.launch {
            val savedPath = ImageUtils.processAndSaveImage(context, tempUri)
            if (savedPath != null) {
                _formState.update {
                    it.copy(capturedPhotoPath = savedPath)
                }
            } else {
                _listUiState.update {
                    it.copy(userMessage = "Error al procesar la imagen capturada")
                }
            }
        }
    }

    /**
     * Obtiene la ubicación puntual del GPS usando FusedLocationProviderClient.
     */
    fun fetchLocation(context: Context) {
        _formState.update { it.copy(isFetchingLocation = true, locationError = null) }

        LocationUtils.fetchCurrentLocation(
            context = context,
            onSuccess = { lat, lng ->
                _formState.update {
                    it.copy(
                        latitude = lat,
                        longitude = lng,
                        isFetchingLocation = false,
                        locationError = null
                    )
                }
            },
            onError = { errorMsg ->
                _formState.update {
                    it.copy(
                        isFetchingLocation = false,
                        locationError = errorMsg
                    )
                }
            }
        )
    }

    /**
     * Guarda la incidencia en la persistencia local y resetea el formulario.
     */
    fun saveReport(context: Context) {
        val currentForm = _formState.value
        if (currentForm.description.isBlank()) {
            _formState.update { it.copy(locationError = "Por favor ingresa una descripción") }
            return
        }

        _formState.update { it.copy(isSaving = true) }

        viewModelScope.launch(Dispatchers.IO) {
            val newReport = IncidentReport(
                category = currentForm.category,
                description = currentForm.description.trim(),
                photoUri = currentForm.capturedPhotoPath ?: currentForm.tempPhotoUri?.toString(),
                latitude = currentForm.latitude,
                longitude = currentForm.longitude,
                timestamp = System.currentTimeMillis()
            )

            repository.addReport(newReport)

            _listUiState.update {
                it.copy(userMessage = "¡Reporte registrado exitosamente!")
            }

            _formState.value = CreateReportFormState()
        }
    }

    fun deleteReport(id: String) {
        viewModelScope.launch {
            repository.deleteReport(id)
            _listUiState.update { it.copy(userMessage = "Reporte eliminado") }
        }
    }

    fun clearUserMessage() {
        _listUiState.update { it.copy(userMessage = null) }
    }
}
