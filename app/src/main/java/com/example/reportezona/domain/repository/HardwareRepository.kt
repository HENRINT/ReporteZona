package com.example.reportezona.domain.repository

import android.content.Context
import android.net.Uri
import com.example.reportezona.domain.model.AccelerometerData
import kotlinx.coroutines.flow.Flow

interface HardwareRepository {
    suspend fun getCurrentLocation(context: Context): Result<Pair<Double, Double>>
    fun createTempCameraUri(context: Context): Uri
    suspend fun processAndSaveCapturedPhoto(context: Context, sourceUri: Uri): String?
    fun observeAccelerometer(context: Context): Flow<AccelerometerData>
}
