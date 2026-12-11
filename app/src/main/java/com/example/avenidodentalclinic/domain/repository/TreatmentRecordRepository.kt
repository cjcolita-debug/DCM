package com.example.avenidodentalclinic.domain.repository

import com.example.avenidodentalclinic.domain.model.TreatmentRecord
import kotlinx.coroutines.flow.Flow

interface TreatmentRecordRepository {
    fun getAllTreatmentRecords(): Flow<List<TreatmentRecord>>
    fun getTreatmentRecordsByPatient(patientId: String): Flow<List<TreatmentRecord>>
    suspend fun addTreatmentRecord(record: TreatmentRecord): Result<String>
    suspend fun updateTreatmentRecord(record: TreatmentRecord): Result<Unit>
    suspend fun deleteTreatmentRecord(id: String): Result<Unit>
}
