package com.example.reportezona.presentation.screens.incidents

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reportezona.data.hardware.CameraDataSource
import com.example.reportezona.domain.model.AccelerometerData
import com.example.reportezona.domain.model.IncidentCategory
import com.example.reportezona.domain.model.IncidentReport
import com.example.reportezona.domain.model.IncidentStatus
import com.example.reportezona.domain.model.UserSession
import com.example.reportezona.domain.repository.IncidentRepository
import com.example.reportezona.domain.usecase.CaptureLocationUseCase
import com.example.reportezona.domain.usecase.CreateIncidentUseCase
import com.example.reportezona.domain.usecase.GetIncidentsUseCase
import com.example.reportezona.domain.usecase.GetSessionUseCase
import com.example.reportezona.domain.usecase.LogoutUseCase
import com.example.reportezona.domain.usecase.ObserveAccelerometerUseCase
import com.example.reportezona.domain.usecase.UpdateIncidentStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class IncidentsUiState(
    val incidents: List<IncidentReport> = emptyList(),
    val selectedFilter: IncidentStatus? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

data class CreateIncidentFormState(
    val category: IncidentCategory = IncidentCategory.BACHE,
    val description: String = "",
    val tempPhotoUri: Uri? = null,
    val savedPhotoPath: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isFetchingLocation: Boolean = false,
    val locationError: String? = null,
    val isSaving: Boolean = false,
    val showDialog: Boolean = false,
    val currentAccelerometer: AccelerometerData = AccelerometerData(),
    val impactWarning: Boolean = false,
    val potentialDuplicates: List<IncidentReport> = emptyList(),
    val userAcknowledgedDuplicate: Boolean = false
) {
    val isValid: Boolean
        get() = description.isNotBlank() &&
                (savedPhotoPath != null || tempPhotoUri != null) &&
                latitude != null && longitude != null
}

@HiltViewModel
class IncidentsViewModel @Inject constructor(
    private val getIncidentsUseCase: GetIncidentsUseCase,
    private val createIncidentUseCase: CreateIncidentUseCase,
    private val updateIncidentStatusUseCase: UpdateIncidentStatusUseCase,
    private val captureLocationUseCase: CaptureLocationUseCase,
    private val observeAccelerometerUseCase: ObserveAccelerometerUseCase,
    private val cameraDataSource: CameraDataSource,
    getSessionUseCase: GetSessionUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val incidentRepository: IncidentRepository
) : ViewModel() {

    val currentUserSession: StateFlow<UserSession?> = getSessionUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val _hasSessionLoaded = MutableStateFlow(false)
    val hasSessionLoaded: StateFlow<Boolean> = _hasSessionLoaded.asStateFlow()

    private val _uiState = MutableStateFlow(IncidentsUiState())
    val uiState: StateFlow<IncidentsUiState> = _uiState.asStateFlow()

    private val _formState = MutableStateFlow(CreateIncidentFormState())
    val formState: StateFlow<CreateIncidentFormState> = _formState.asStateFlow()

    init {
        observeIncidents()
        refreshFromServer()
        viewModelScope.launch {
            getSessionUseCase().collect {
                _hasSessionLoaded.value = true
            }
        }
    }

    private fun observeIncidents() {
        viewModelScope.launch {
            getIncidentsUseCase().collect { list ->
                _uiState.update { it.copy(incidents = list) }
                checkPotentialDuplicates()
            }
        }
    }

    fun setFilter(status: IncidentStatus?) {
        _uiState.update { it.copy(selectedFilter = status) }
    }

    fun refreshFromServer() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = getIncidentsUseCase.refresh()
            result.onFailure {
                _uiState.update { it.copy(errorMessage = "Modo Offline: Mostrando datos locales almacenados en Room") }
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun openCreateDialog(context: Context) {
        _formState.update { CreateIncidentFormState(showDialog = true) }
        startObservingAccelerometer(context)
    }

    fun dismissCreateDialog() {
        _formState.update { CreateIncidentFormState() }
    }

    private fun startObservingAccelerometer(context: Context) {
        viewModelScope.launch {
            observeAccelerometerUseCase(context).collect { accel ->
                _formState.update {
                    it.copy(
                        currentAccelerometer = accel,
                        impactWarning = accel.isImpactDetected || it.impactWarning
                    )
                }
            }
        }
    }

    fun updateCategory(category: IncidentCategory) {
        _formState.update { it.copy(category = category, userAcknowledgedDuplicate = false) }
        checkPotentialDuplicates()
    }

    fun updateDescription(description: String) {
        _formState.update { it.copy(description = description) }
    }

    fun acknowledgeDuplicate() {
        _formState.update { it.copy(userAcknowledgedDuplicate = true) }
    }

    private fun checkPotentialDuplicates() {
        val form = _formState.value
        val lat = form.latitude
        val lng = form.longitude
        if (lat == null || lng == null || (lat == 0.0 && lng == 0.0)) {
            _formState.update { it.copy(potentialDuplicates = emptyList()) }
            return
        }

        viewModelScope.launch {
            val duplicates = incidentRepository.findNearbyDuplicates(lat, lng, form.category.name)
            _formState.update { it.copy(potentialDuplicates = duplicates) }
        }
    }

    fun prepareCameraUri(context: Context): Uri {
        val uri = cameraDataSource.createTempUri()
        _formState.update { it.copy(tempPhotoUri = uri) }
        return uri
    }

    fun onPhotoCaptured(context: Context) {
        val tempUri = _formState.value.tempPhotoUri ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val savedPath = cameraDataSource.processAndSaveImage(tempUri)
            if (savedPath != null) {
                _formState.update { it.copy(savedPhotoPath = savedPath) }
            }
        }
    }

    fun fetchLocation(context: Context) {
        viewModelScope.launch {
            _formState.update { it.copy(isFetchingLocation = true, locationError = null) }
            val result = captureLocationUseCase(context)
            result.onSuccess { (lat, lng) ->
                _formState.update { it.copy(latitude = lat, longitude = lng, isFetchingLocation = false, userAcknowledgedDuplicate = false) }
                checkPotentialDuplicates()
            }.onFailure { err ->
                _formState.update { it.copy(locationError = err.localizedMessage, isFetchingLocation = false) }
            }
        }
    }

    fun saveIncident() {
        val form = _formState.value
        if (!form.isValid) return

        viewModelScope.launch {
            _formState.update { it.copy(isSaving = true) }
            val newReport = IncidentReport(
                category = form.category,
                description = form.description.trim(),
                photoUri = form.savedPhotoPath ?: form.tempPhotoUri?.toString(),
                latitude = form.latitude,
                longitude = form.longitude,
                status = IncidentStatus.PENDIENTE,
                timestamp = System.currentTimeMillis()
            )
            val result = createIncidentUseCase(newReport)
            result.onSuccess {
                _formState.update { CreateIncidentFormState() }
                _uiState.update { it.copy(successMessage = "¡Incidencia reportada con éxito!") }
            }.onFailure { err ->
                _formState.update { it.copy(isSaving = false) }
                _uiState.update { it.copy(errorMessage = err.message) }
            }
        }
    }

    fun updateStatus(id: String, status: IncidentStatus) {
        viewModelScope.launch {
            updateIncidentStatusUseCase(id, status)
        }
    }

    fun deleteIncident(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = updateIncidentStatusUseCase.delete(id)
            result.onSuccess {
                _uiState.update { it.copy(isLoading = false, successMessage = "Incidencia eliminada exitosamente de la nube") }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Error al eliminar la incidencia") }
            }
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            logoutUseCase()
            onLoggedOut()
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
