package com.example.avenidodentalclinic.domain.repository

import com.example.avenidodentalclinic.domain.model.Treatment
import kotlinx.coroutines.flow.Flow

interface TreatmentRepository {
    fun getTreatments(): Flow<List<Treatment>>
    suspend fun addTreatment(treatment: Treatment): Result<Unit>
    suspend fun updateTreatment(treatment: Treatment): Result<Unit>
    suspend fun deleteTreatment(id: String): Result<Unit>
}
