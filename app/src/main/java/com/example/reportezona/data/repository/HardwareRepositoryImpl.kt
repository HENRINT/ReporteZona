package com.example.reportezona.data.repository

import android.content.Context
import android.net.Uri
import com.example.reportezona.data.hardware.AccelerometerDataSource
import com.example.reportezona.data.hardware.CameraDataSource
import com.example.reportezona.data.hardware.LocationDataSource
import com.example.reportezona.domain.model.AccelerometerData
import com.example.reportezona.domain.repository.HardwareRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HardwareRepositoryImpl @Inject constructor(
    private val locationDataSource: LocationDataSource,
    private val cameraDataSource: CameraDataSource,
    private val accelerometerDataSource: AccelerometerDataSource
) : HardwareRepository {

    override suspend fun getCurrentLocation(context: Context): Result<Pair<Double, Double>> {
        return locationDataSource.getCurrentLocation()
    }

    override fun createTempCameraUri(context: Context): Uri {
        return cameraDataSource.createTempUri()
    }

    override suspend fun processAndSaveCapturedPhoto(context: Context, sourceUri: Uri): String? {
        return cameraDataSource.processAndSaveImage(sourceUri)
    }

    override fun observeAccelerometer(context: Context): Flow<AccelerometerData> {
        return accelerometerDataSource.observeAccelerometer()
    }
}
