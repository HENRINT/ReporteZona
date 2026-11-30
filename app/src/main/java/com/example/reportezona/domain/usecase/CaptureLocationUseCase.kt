package com.example.reportezona.domain.usecase

import android.content.Context
import com.example.reportezona.domain.repository.HardwareRepository
import javax.inject.Inject

class CaptureLocationUseCase @Inject constructor(
    private val hardwareRepository: HardwareRepository
) {
    suspend operator fun invoke(context: Context): Result<Pair<Double, Double>> {
        return hardwareRepository.getCurrentLocation(context)
    }
}
