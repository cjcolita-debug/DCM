package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.PatientFile
import com.example.avenidodentalclinic.domain.repository.PatientFileRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class PatientFileRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage
) : PatientFileRepository {

    private val collection = firestore.collection("patientFiles")
    private val storageRef = storage.reference.child("patient_files")

    override fun getFilesByPatient(patientId: String): Flow<List<PatientFile>> = callbackFlow {
        val listener = collection.whereEqualTo("patientId", patientId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val files = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(PatientFile::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(files)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun uploadFile(patientId: String, fileName: String, fileData: ByteArray): Result<String> = try {
        val fileRef = storageRef.child(patientId).child("${System.currentTimeMillis()}_$fileName")
        fileRef.putBytes(fileData).await()
        val downloadUrl = fileRef.downloadUrl.await().toString()
        Result.success(downloadUrl)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun uploadFileMetadata(file: PatientFile): Result<Unit> = try {
        val docRef = collection.document()
        val newFile = file.copy(id = docRef.id)
        docRef.set(newFile).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteFile(fileId: String, fileUrl: String): Result<Unit> = try {
        // Delete from Firestore
        collection.document(fileId).delete().await()
        // Delete from Storage
        storage.getReferenceFromUrl(fileUrl).delete().await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
