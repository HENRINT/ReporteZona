package com.example.reportezona.presentation.screens.auth

import android.util.Log
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reportezona.domain.model.UserRole
import com.example.reportezona.domain.model.UserSession
import com.example.reportezona.domain.usecase.GetSessionUseCase
import com.example.reportezona.domain.usecase.LoginUseCase
import com.example.reportezona.domain.usecase.LogoutUseCase
import com.example.reportezona.domain.usecase.RegisterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val emailInput: String = "",
    val passwordInput: String = "",
    val selectedRole: UserRole = UserRole.CIUDADANO,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
    private val logoutUseCase: LogoutUseCase,
    getSessionUseCase: GetSessionUseCase
) : ViewModel() {

    val currentSession: StateFlow<UserSession?> = getSessionUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(emailInput = email, errorMessage = null) }
    }

    fun onPasswordChanged(password: String) {
        _uiState.update { it.copy(passwordInput = password, errorMessage = null) }
    }

    fun onRoleChanged(role: UserRole) {
        _uiState.update { it.copy(selectedRole = role) }
    }

    fun login(onSuccess: () -> Unit) {
        val email = _uiState.value.emailInput.trim()
        val pass = _uiState.value.passwordInput

        if (email.isBlank() || pass.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Por favor completa correo y contraseña") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            Log.d("ReporteZonaDebug", "AuthViewModel: Attempting login for $email")
            val result = loginUseCase(email, pass)
            result.onSuccess { session ->
                Log.d("ReporteZonaDebug", "AuthViewModel: Login success. Session saved for ${session.email}, role=${session.role}")
                _uiState.update { state -> state.copy(isLoading = false, successMessage = "¡Bienvenido $email!") }
                onSuccess()
            }.onFailure { err ->
                Log.e("ReporteZonaDebug", "AuthViewModel: Login failed", err)
                _uiState.update { state -> state.copy(isLoading = false, errorMessage = err.message ?: "Error al iniciar sesión") }
            }
        }
    }

    fun register(onSuccess: () -> Unit) {
        val email = _uiState.value.emailInput.trim()
        val pass = _uiState.value.passwordInput
        val role = _uiState.value.selectedRole

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.update { it.copy(errorMessage = "Correo electrónico inválido") }
            return
        }
        if (pass.length < 6) {
            _uiState.update { it.copy(errorMessage = "La contraseña debe tener al menos 6 caracteres") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            Log.d("ReporteZonaDebug", "AuthViewModel: Attempting register for $email with role $role")
            val result = registerUseCase(email, pass, role)
            result.onSuccess { session ->
                Log.d("ReporteZonaDebug", "AuthViewModel: Register success. Session saved for ${session.email}")
                _uiState.update { state -> state.copy(isLoading = false, successMessage = "¡Registro exitoso!") }
                onSuccess()
            }.onFailure { err ->
                Log.e("ReporteZonaDebug", "AuthViewModel: Register failed", err)
                _uiState.update { state -> state.copy(isLoading = false, errorMessage = err.message ?: "Error al registrarse") }
            }
        }
    }

    fun logout() {
        Log.d("ReporteZonaDebug", "AuthViewModel: Logout requested")
        viewModelScope.launch {
            logoutUseCase()
            _uiState.update { AuthUiState() }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
