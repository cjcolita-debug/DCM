package com.example.avenidodentalclinic.domain.repository

import com.example.avenidodentalclinic.domain.model.DentalChart
import kotlinx.coroutines.flow.Flow

interface DentalChartRepository {
    fun getDentalChart(patientId: String): Flow<DentalChart?>
    suspend fun updateDentalChart(dentalChart: DentalChart): Result<Unit>
}
