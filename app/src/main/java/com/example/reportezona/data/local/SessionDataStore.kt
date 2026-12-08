package com.example.reportezona.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.reportezona.domain.model.UserRole
import com.example.reportezona.domain.model.UserSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "user_session")

@Singleton
class SessionDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val KEY_TOKEN = stringPreferencesKey("auth_token")
        private val KEY_EMAIL = stringPreferencesKey("user_email")
        private val KEY_ROLE = stringPreferencesKey("user_role")
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Inicialización síncrona segura del estado de sesión en memoria para evitar emisiones nulas iniciales
    private val initialSession: UserSession? = runBlocking(Dispatchers.IO) {
        try {
            val prefs = context.dataStore.data.firstOrNull()
            val token = prefs?.get(KEY_TOKEN)
            val email = prefs?.get(KEY_EMAIL) ?: ""
            val roleStr = prefs?.get(KEY_ROLE) ?: UserRole.CIUDADANO.name
            val role = try { UserRole.valueOf(roleStr) } catch (e: Exception) { UserRole.CIUDADANO }
            val session = if (!token.isNullOrBlank()) UserSession(token = token, email = email, role = role) else null
            Log.d("ReporteZonaDebug", "SessionDataStore: Initial synchronous session loaded = $session")
            session
        } catch (e: Exception) {
            Log.e("ReporteZonaDebug", "SessionDataStore: Error loading initial session", e)
            null
        }
    }

    private val _currentSessionState = MutableStateFlow<UserSession?>(initialSession)
    val sessionFlow: Flow<UserSession?> = _currentSessionState.asStateFlow()

    init {
        scope.launch {
            try {
                context.dataStore.data.collect { prefs ->
                    val token = prefs[KEY_TOKEN]
                    val email = prefs[KEY_EMAIL] ?: ""
                    val roleStr = prefs[KEY_ROLE] ?: UserRole.CIUDADANO.name
                    val role = try { UserRole.valueOf(roleStr) } catch (e: Exception) { UserRole.CIUDADANO }

                    val session = if (token.isNullOrBlank()) null else UserSession(token = token, email = email, role = role)
                    if (session != null && _currentSessionState.value == null) {
                        _currentSessionState.value = session
                    }
                    Log.d("ReporteZonaDebug", "SessionDataStore: Collected session from DataStore data flow: $session")
                }
            } catch (e: Exception) {
                Log.e("ReporteZonaDebug", "SessionDataStore: Error collecting DataStore", e)
            }
        }
    }

    suspend fun saveSession(session: UserSession) {
        Log.d("ReporteZonaDebug", "SessionDataStore: Saving session instantly in memory and disk for email=${session.email}, token=${session.token}")
        _currentSessionState.value = session
        context.dataStore.edit { prefs ->
            prefs[KEY_TOKEN] = session.token
            prefs[KEY_EMAIL] = session.email
            prefs[KEY_ROLE] = session.role.name
        }
    }

    suspend fun clearSession() {
        Log.d("ReporteZonaDebug", "SessionDataStore: Clearing session")
        _currentSessionState.value = null
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }

    suspend fun getToken(): String? {
        val token = _currentSessionState.value?.token ?: sessionFlow.firstOrNull()?.token
        Log.d("ReporteZonaDebug", "SessionDataStore: getToken() returning = $token")
        return token
    }
}
