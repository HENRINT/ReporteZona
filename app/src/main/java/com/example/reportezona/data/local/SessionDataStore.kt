package com.example.reportezona.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.reportezona.domain.model.UserRole
import com.example.reportezona.domain.model.UserSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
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

    @Volatile
    private var cachedToken: String? = null

    val sessionFlow: Flow<UserSession?> = context.dataStore.data.map { prefs ->
        val token = prefs[KEY_TOKEN]
        cachedToken = token
        val email = prefs[KEY_EMAIL] ?: ""
        val roleStr = prefs[KEY_ROLE] ?: UserRole.CIUDADANO.name
        val role = try { UserRole.valueOf(roleStr) } catch (e: Exception) { UserRole.CIUDADANO }

        if (token.isNullOrBlank()) null else UserSession(token = token, email = email, role = role)
    }

    suspend fun saveSession(session: UserSession) {
        cachedToken = session.token
        context.dataStore.edit { prefs ->
            prefs[KEY_TOKEN] = session.token
            prefs[KEY_EMAIL] = session.email
            prefs[KEY_ROLE] = session.role.name
        }
    }

    suspend fun clearSession() {
        cachedToken = null
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }

    suspend fun getToken(): String? {
        if (cachedToken != null) return cachedToken
        return try {
            sessionFlow.firstOrNull()?.token
        } catch (e: Exception) {
            null
        }
    }
}
