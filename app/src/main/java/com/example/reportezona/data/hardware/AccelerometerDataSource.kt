package com.example.reportezona.data.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.reportezona.domain.model.AccelerometerData
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

@Singleton
class AccelerometerDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    fun observeAccelerometer(): Flow<AccelerometerData> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || accelerometer == null) {
            close()
            return@callbackFlow
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    val x = it.values[0]
                    val y = it.values[1]
                    val z = it.values[2]
                    val magnitude = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
                    val isImpact = magnitude > 18.0f // Umbral de impacto/movimiento brusco (m/s^2)

                    trySend(
                        AccelerometerData(
                            x = x,
                            y = y,
                            z = z,
                            magnitude = magnitude,
                            isImpactDetected = isImpact
                        )
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)

        // Liberación garantizada de recursos al cancelar el Flow/salir de la pantalla
        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}
