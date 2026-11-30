package com.example.reportezona.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "incidents")
data class IncidentEntity(
    @PrimaryKey val id: String,
    val category: String,
    val description: String,
    val photoUri: String?,
    val latitude: Double?,
    val longitude: Double?,
    val status: String,
    val timestamp: Long,
    val isPendingSync: Boolean = false
)
