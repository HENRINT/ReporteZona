package com.example.reportezona.data.remote

import com.example.reportezona.data.local.IncidentEntity
import com.example.reportezona.data.remote.dto.AuthResponseDto
import com.example.reportezona.data.remote.dto.IncidentDto
import com.example.reportezona.domain.model.IncidentCategory
import com.example.reportezona.domain.model.IncidentReport
import com.example.reportezona.domain.model.IncidentStatus
import com.example.reportezona.domain.model.UserRole
import com.example.reportezona.domain.model.UserSession

fun IncidentDto.toDomain(): IncidentReport {
    return IncidentReport(
        id = id,
        category = try { IncidentCategory.valueOf(category) } catch (e: Exception) { IncidentCategory.OTRO },
        description = description,
        photoUri = photoUrl,
        latitude = latitude,
        longitude = longitude,
        status = try { IncidentStatus.valueOf(status) } catch (e: Exception) { IncidentStatus.PENDIENTE },
        timestamp = timestamp,
        isPendingSync = false
    )
}

fun IncidentReport.toDto(): IncidentDto {
    return IncidentDto(
        id = id,
        category = category.name,
        description = description,
        photoUrl = photoUri,
        latitude = latitude,
        longitude = longitude,
        status = status.name,
        timestamp = timestamp
    )
}

fun IncidentEntity.toDomain(): IncidentReport {
    return IncidentReport(
        id = id,
        category = try { IncidentCategory.valueOf(category) } catch (e: Exception) { IncidentCategory.OTRO },
        description = description,
        photoUri = photoUri,
        latitude = latitude,
        longitude = longitude,
        status = try { IncidentStatus.valueOf(status) } catch (e: Exception) { IncidentStatus.PENDIENTE },
        timestamp = timestamp,
        isPendingSync = isPendingSync
    )
}

fun IncidentReport.toEntity(): IncidentEntity {
    return IncidentEntity(
        id = id,
        category = category.name,
        description = description,
        photoUri = photoUri,
        latitude = latitude,
        longitude = longitude,
        status = status.name,
        timestamp = timestamp,
        isPendingSync = isPendingSync
    )
}

fun AuthResponseDto.toDomain(): UserSession {
    return UserSession(
        token = token,
        email = email,
        role = try { UserRole.valueOf(role) } catch (e: Exception) { UserRole.CIUDADANO }
    )
}
