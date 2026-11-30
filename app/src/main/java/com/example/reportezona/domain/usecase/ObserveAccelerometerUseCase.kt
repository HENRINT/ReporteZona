package com.example.reportezona.domain.usecase

import android.content.Context
import com.example.reportezona.domain.model.AccelerometerData
import com.example.reportezona.domain.repository.HardwareRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveAccelerometerUseCase @Inject constructor(
    private val hardwareRepository: HardwareRepository
) {
    operator fun invoke(context: Context): Flow<AccelerometerData> {
        return hardwareRepository.observeAccelerometer(context)
    }
}
