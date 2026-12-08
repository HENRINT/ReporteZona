package com.example.reportezona.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.reportezona.data.local.IncidentDao
import com.example.reportezona.data.remote.ApiService
import com.example.reportezona.data.remote.dto.UpdateStatusDto
import com.example.reportezona.data.remote.toDomain
import com.example.reportezona.data.remote.toDto
import com.example.reportezona.data.remote.toEntity
import com.example.reportezona.data.worker.SyncIncidentsWorker
import com.example.reportezona.domain.model.IncidentReport
import com.example.reportezona.domain.model.IncidentStatus
import com.example.reportezona.domain.repository.IncidentRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IncidentRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val incidentDao: IncidentDao,
    @ApplicationContext private val context: Context
) : IncidentRepository {

    override fun getIncidents(): Flow<List<IncidentReport>> {
        return incidentDao.getAllIncidents().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun refreshIncidents(): Result<Unit> {
        return try {
            val response = apiService.getIncidents()
            if (response.isSuccessful && response.body() != null) {
                val dtos = response.body()!!
                val entities = dtos.map { it.toDomain().toEntity() }
                incidentDao.insertIncidents(entities)

                val serverIds = entities.map { it.id }
                if (serverIds.isEmpty()) {
                    incidentDao.clearSyncedIncidents()
                } else {
                    incidentDao.deleteSyncedNotIn(serverIds)
                }

                Result.success(Unit)
            } else if (response.code() == 401) {
                Result.failure(IllegalStateException("UNAUTHORIZED"))
            } else {
                Result.failure(Exception("Error servidor: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun findNearbyDuplicates(lat: Double, lng: Double, category: String): List<IncidentReport> {
        Log.d("ReporteZonaDebug", "findNearbyDuplicates: Consulting AWS for lat=$lat, lng=$lng, category=$category")
        return try {
            val response = apiService.getNearbyIncidents(lat = lat, lng = lng, category = category, radiusMeters = 50.0)
            Log.d("ReporteZonaDebug", "findNearbyDuplicates: AWS HTTP Response Code = ${response.code()}, isSuccessful = ${response.isSuccessful}")
            if (response.isSuccessful && response.body() != null) {
                val dtos = response.body()!!
                Log.d("ReporteZonaDebug", "findNearbyDuplicates: Remote duplicates received from AWS = ${dtos.size}")
                dtos.map { it.toDomain() }
            } else {
                Log.w("ReporteZonaDebug", "findNearbyDuplicates: AWS returned non-successful response ${response.code()} - Falling back to Room local.")
                findLocalNearbyDuplicates(lat, lng, category)
            }
        } catch (e: Exception) {
            Log.e("ReporteZonaDebug", "findNearbyDuplicates: Exception calling AWS nearby endpoint. Falling back to Room local.", e)
            findLocalNearbyDuplicates(lat, lng, category)
        }
    }

    private suspend fun findLocalNearbyDuplicates(lat: Double, lng: Double, category: String): List<IncidentReport> {
        val allEntities = incidentDao.getAllIncidents().firstOrNull() ?: emptyList()
        val results = FloatArray(1)
        val duplicates = allEntities.map { it.toDomain() }.filter { incident ->
            incident.status != IncidentStatus.RESUELTO &&
            incident.category.name == category &&
            incident.latitude != null && incident.longitude != null &&
            run {
                android.location.Location.distanceBetween(lat, lng, incident.latitude, incident.longitude, results)
                results[0] <= 50.0f
            }
        }
        Log.d("ReporteZonaDebug", "IncidentRepositoryImpl: Local nearby duplicates found = ${duplicates.size}")
        return duplicates
    }

    override suspend fun createIncident(incident: IncidentReport): Result<Unit> {
        return try {
            // 1. Subir la foto vía multipart a /incidents/upload si es una ruta local
            val remotePhotoUrl = uploadPhotoIfNeeded(incident.photoUri)
            if (!incident.photoUri.isNullOrBlank() && remotePhotoUrl == null && !incident.photoUri.startsWith("http")) {
                // Sin conexión o fallo al subir foto: guardar como pendiente de sincronización
                val pendingIncident = incident.copy(isPendingSync = true)
                incidentDao.insertIncident(pendingIncident.toEntity())
                scheduleSyncWork()
                return Result.success(Unit)
            }

            val incidentToSubmit = incident.copy(photoUri = remotePhotoUrl ?: incident.photoUri)
            val response = apiService.createIncident(incidentToSubmit.toDto())
            if (response.isSuccessful && response.body() != null) {
                val savedIncident = response.body()!!.toDomain()
                incidentDao.insertIncident(savedIncident.toEntity())
                Result.success(Unit)
            } else {
                val pendingIncident = incidentToSubmit.copy(isPendingSync = true)
                incidentDao.insertIncident(pendingIncident.toEntity())
                scheduleSyncWork()
                Result.success(Unit)
            }
        } catch (e: Exception) {
            val pendingIncident = incident.copy(isPendingSync = true)
            incidentDao.insertIncident(pendingIncident.toEntity())
            scheduleSyncWork()
            Result.success(Unit)
        }
    }

    override suspend fun updateIncidentStatus(id: String, status: IncidentStatus): Result<Unit> {
        return try {
            val response = apiService.updateIncidentStatus(id, UpdateStatusDto(status.name))
            if (response.isSuccessful) {
                incidentDao.updateStatus(id, status.name)
                Result.success(Unit)
            } else {
                incidentDao.updateStatus(id, status.name)
                Result.success(Unit)
            }
        } catch (e: Exception) {
            incidentDao.updateStatus(id, status.name)
            Result.success(Unit)
        }
    }

    override suspend fun deleteIncident(id: String): Result<Unit> {
        return try {
            val response = apiService.deleteIncident(id)
            if (response.isSuccessful || response.code() == 204) {
                incidentDao.deleteIncident(id)
                Result.success(Unit)
            } else if (response.code() == 404) {
                incidentDao.deleteIncident(id)
                Result.success(Unit)
            } else {
                val errorMsg = when (response.code()) {
                    401 -> "Sesión de operador expirada"
                    403 -> "No tienes permisos de Operador para eliminar esta incidencia"
                    else -> "Error del servidor en AWS (${response.code()})"
                }
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Log.e("ReporteZonaDebug", "Error de red al eliminar incidencia", e)
            Result.failure(Exception("Error de conexión: No se pudo eliminar la incidencia de la nube."))
        }
    }

    override suspend fun syncPendingIncidents(): Result<Unit> {
        return try {
            val pending = incidentDao.getPendingIncidents()
            for (entity in pending) {
                val domain = entity.toDomain()
                val remotePhotoUrl = uploadPhotoIfNeeded(domain.photoUri)
                val incidentToSubmit = domain.copy(photoUri = remotePhotoUrl ?: domain.photoUri)

                val response = apiService.createIncident(incidentToSubmit.toDto())
                if (response.isSuccessful) {
                    val saved = response.body()?.toDomain() ?: incidentToSubmit
                    // Eliminar la entidad pendiente original para evitar duplicados en Room
                    incidentDao.deleteIncident(entity.id)
                    incidentDao.insertIncident(saved.copy(isPendingSync = false).toEntity())
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun uploadPhotoIfNeeded(photoUri: String?): String? {
        if (photoUri.isNullOrBlank()) return null
        if (photoUri.startsWith("http://") || photoUri.startsWith("https://")) {
            return photoUri
        }
        return try {
            val file = if (photoUri.startsWith("content://")) {
                val uri = Uri.parse(photoUri)
                val inputStream = context.contentResolver.openInputStream(uri) ?: return null
                val tempFile = File(context.cacheDir, "upload_${System.currentTimeMillis()}.jpg")
                tempFile.outputStream().use { output -> inputStream.copyTo(output) }
                tempFile
            } else {
                File(photoUri)
            }

            if (!file.exists()) return null

            val requestFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
            val body = MultipartBody.Part.createFormData("file", file.name, requestFile)

            val response = apiService.uploadPhoto(body)
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!
                val rawUrl = dto.url ?: dto.photoUrl ?: dto.imageUrl
                if (!rawUrl.isNullOrBlank() && rawUrl.startsWith("/")) {
                    "https://44.195.199.114.nip.io$rawUrl"
                } else {
                    rawUrl
                }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("ReporteZonaDebug", "Error uploading photo multipart", e)
            null
        }
    }

    private fun scheduleSyncWork() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncIncidentsWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "SyncPendingIncidentsWork",
            ExistingWorkPolicy.KEEP,
            request
        )
    }
}
