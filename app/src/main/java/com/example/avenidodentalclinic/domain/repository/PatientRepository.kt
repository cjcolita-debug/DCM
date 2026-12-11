package com.example.avenidodentalclinic.domain.repository

import com.example.avenidodentalclinic.domain.model.Patient
import kotlinx.coroutines.flow.Flow

interface PatientRepository {
    fun getPatients(): Flow<List<Patient>>
    fun getPatientById(id: String): Flow<Patient?>
    suspend fun addPatient(patient: Patient): Result<Unit>
    suspend fun updatePatient(patient: Patient): Result<Unit>
    suspend fun deletePatient(id: String): Result<Unit>
    fun searchPatients(query: String): Flow<List<Patient>>
}
