package com.example.reportezona

import com.example.reportezona.domain.model.UserRole
import com.example.reportezona.domain.usecase.GetSessionUseCase
import com.example.reportezona.domain.usecase.LoginUseCase
import com.example.reportezona.domain.usecase.LogoutUseCase
import com.example.reportezona.domain.usecase.RegisterUseCase
import com.example.reportezona.presentation.screens.auth.AuthViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class AuthViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var fakeAuthRepository: FakeAuthRepository
    private lateinit var fakeSessionRepository: FakeSessionRepository
    private lateinit var viewModel: AuthViewModel

    @Before
    fun setUp() {
        fakeAuthRepository = FakeAuthRepository()
        fakeSessionRepository = FakeSessionRepository()

        viewModel = AuthViewModel(
            loginUseCase = LoginUseCase(fakeAuthRepository, fakeSessionRepository),
            registerUseCase = RegisterUseCase(fakeAuthRepository, fakeSessionRepository),
            logoutUseCase = LogoutUseCase(fakeSessionRepository),
            getSessionUseCase = GetSessionUseCase(fakeSessionRepository)
        )
    }

    @Test
    fun `login con campos vacios muestra error y no navega`() = runTest {
        var navigated = false

        viewModel.login { navigated = true }

        assertFalse(navigated)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNotNull(viewModel.uiState.value.errorMessage)
        assertNull(fakeSessionRepository.getSession().first())
    }

    @Test
    fun `login exitoso guarda sesion con rol correcto e invoca onSuccess`() = runTest {
        var navigated = false
        viewModel.onEmailChanged("operador@zona.mx")
        viewModel.onPasswordChanged("12345678")

        viewModel.login { navigated = true }

        assertTrue(navigated)
        assertNull(viewModel.uiState.value.errorMessage)
        val savedSession = fakeSessionRepository.getSession().first()
        assertNotNull(savedSession)
        assertEquals(UserRole.OPERADOR, savedSession?.role)
        assertEquals("fake-jwt-token-123", savedSession?.token)
    }

    @Test
    fun `login fallido del servidor actualiza errorMessage y no guarda sesion`() = runTest {
        fakeAuthRepository.shouldFailAuth = true
        var navigated = false
        viewModel.onEmailChanged("ciudadano@zona.mx")
        viewModel.onPasswordChanged("claveIncorrecta")

        viewModel.login { navigated = true }

        assertFalse(navigated)
        assertEquals("Credenciales inválidas", viewModel.uiState.value.errorMessage)
        assertNull(fakeSessionRepository.getSession().first())
    }

    @Test
    fun `register persiste rol elegido y logout limpia la sesion`() = runTest {
        var navigated = false
        viewModel.onEmailChanged("nuevo@zona.mx")
        viewModel.onPasswordChanged("ClaveSegura1")
        viewModel.onRoleChanged(UserRole.OPERADOR)

        viewModel.register { navigated = true }

        assertTrue(navigated)
        assertEquals(UserRole.OPERADOR, fakeSessionRepository.getSession().first()?.role)

        viewModel.logout()

        assertNull(fakeSessionRepository.getSession().first())
        assertEquals("", viewModel.uiState.value.emailInput)
    }
}