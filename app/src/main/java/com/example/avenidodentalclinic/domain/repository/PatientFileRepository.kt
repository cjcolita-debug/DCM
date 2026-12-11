package com.example.avenidodentalclinic.domain.repository

import com.example.avenidodentalclinic.domain.model.PatientFile
import kotlinx.coroutines.flow.Flow

interface PatientFileRepository {
    fun getFilesByPatient(patientId: String): Flow<List<PatientFile>>
    suspend fun uploadFile(patientId: String, fileName: String, fileData: ByteArray): Result<String>
    suspend fun uploadFileMetadata(file: PatientFile): Result<Unit>
    suspend fun deleteFile(fileId: String, fileUrl: String): Result<Unit>
}
