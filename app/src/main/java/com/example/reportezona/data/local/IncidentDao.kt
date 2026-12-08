package com.example.reportezona.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface IncidentDao {
    @Query("SELECT * FROM incidents ORDER BY timestamp DESC")
    fun getAllIncidents(): Flow<List<IncidentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncident(incident: IncidentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncidents(incidents: List<IncidentEntity>)

    @Query("UPDATE incidents SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("DELETE FROM incidents WHERE id = :id")
    suspend fun deleteIncident(id: String)

    @Query("SELECT * FROM incidents WHERE isPendingSync = 1")
    suspend fun getPendingIncidents(): List<IncidentEntity>

    @Query("DELETE FROM incidents WHERE isPendingSync = 0")
    suspend fun clearSyncedIncidents()

    @Query("DELETE FROM incidents WHERE isPendingSync = 0 AND id NOT IN (:serverIds)")
    suspend fun deleteSyncedNotIn(serverIds: List<String>)

    @Query("DELETE FROM incidents")
    suspend fun clearAll()
}
