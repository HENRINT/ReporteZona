package com.example.reportezona.data.hardware

import android.content.Context
import com.example.reportezona.util.LocationUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class LocationDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    suspend fun getCurrentLocation(): Result<Pair<Double, Double>> = suspendCancellableCoroutine { continuation ->
        LocationUtils.fetchCurrentLocation(
            context = context,
            onSuccess = { lat, lng ->
                if (continuation.isActive) continuation.resume(Result.success(Pair(lat, lng)))
            },
            onError = { error ->
                if (continuation.isActive) continuation.resume(Result.failure(Exception(error)))
            }
        )
    }
}
