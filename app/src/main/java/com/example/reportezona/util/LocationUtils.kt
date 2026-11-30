package com.example.reportezona.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

object LocationUtils {

    /**
     * Comprueba si la aplicación tiene permiso de ubicación precisa o aproximada.
     */
    fun hasLocationPermission(context: Context): Boolean {
        val fineLocationGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocationGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineLocationGranted || coarseLocationGranted
    }

    /**
     * Solicita la ubicación actual puntual usando FusedLocationProviderClient.
     * No deja un rastreo continuo para evitar consumo innecesario de batería.
     */
    fun fetchCurrentLocation(
        context: Context,
        onSuccess: (latitude: Double, longitude: Double) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!hasLocationPermission(context)) {
            onError("Permiso de ubicación no concedido")
            return
        }

        try {
            val fusedLocationClient: FusedLocationProviderClient =
                LocationServices.getFusedLocationProviderClient(context)

            val cancellationTokenSource = CancellationTokenSource()

            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cancellationTokenSource.token
            ).addOnSuccessListener { location ->
                if (location != null) {
                    onSuccess(location.latitude, location.longitude)
                } else {
                    // Fallback a última ubicación conocida si getCurrentLocation retorna null (ej. emulador)
                    fusedLocationClient.lastLocation.addOnSuccessListener { lastLoc ->
                        if (lastLoc != null) {
                            onSuccess(lastLoc.latitude, lastLoc.longitude)
                        } else {
                            onError("No se pudo obtener la ubicación actual. Verifica que el GPS esté activo.")
                        }
                    }.addOnFailureListener { e ->
                        onError("Error al obtener ubicación: ${e.localizedMessage}")
                    }
                }
            }.addOnFailureListener { e ->
                onError("Error al obtener la ubicación actual: ${e.localizedMessage}")
            }
        } catch (e: SecurityException) {
            onError("Permiso denegado: ${e.localizedMessage}")
        } catch (e: Exception) {
            onError("Error de GPS: ${e.localizedMessage}")
        }
    }
}
