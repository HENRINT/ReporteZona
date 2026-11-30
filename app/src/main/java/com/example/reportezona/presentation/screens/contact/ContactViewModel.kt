package com.example.reportezona.presentation.screens.contact

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reportezona.domain.usecase.SendContactUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContactUiState(
    val name: String = "",
    val email: String = "",
    val message: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class ContactViewModel @Inject constructor(
    private val sendContactUseCase: SendContactUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContactUiState())
    val uiState: StateFlow<ContactUiState> = _uiState.asStateFlow()

    fun onNameChanged(name: String) { _uiState.update { it.copy(name = name) } }
    fun onEmailChanged(email: String) { _uiState.update { it.copy(email = email) } }
    fun onMessageChanged(msg: String) { _uiState.update { it.copy(message = msg) } }

    fun submitContact() {
        val state = _uiState.value
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = sendContactUseCase(state.name, state.email, state.message)
            result.onSuccess {
                _uiState.update { ContactUiState(successMessage = "¡Mensaje enviado con éxito! Gracias por contactarnos.") }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
            }
        }
    }
}
