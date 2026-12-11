package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.TreatmentRecord
import com.example.avenidodentalclinic.domain.repository.TreatmentRecordRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class TreatmentRecordRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : TreatmentRecordRepository {

    private val collection = firestore.collection("treatmentRecords")

    override fun getAllTreatmentRecords(): Flow<List<TreatmentRecord>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, error ->
            if (error != null) return@addSnapshotListener
            val records = snapshot?.documents?.mapNotNull { doc ->
                runCatching { doc.toObject(TreatmentRecord::class.java)?.copy(id = doc.id) }.getOrNull()
            }?.sortedByDescending { it.date } ?: emptyList()
            trySend(records)
        }
        awaitClose { listener.remove() }
    }

    override fun getTreatmentRecordsByPatient(patientId: String): Flow<List<TreatmentRecord>> = callbackFlow {
        val listener = collection.whereEqualTo("patientId", patientId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val records = snapshot?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(TreatmentRecord::class.java)?.copy(id = doc.id) }.getOrNull()
                }?.sortedByDescending { it.date } ?: emptyList()
                trySend(records)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun addTreatmentRecord(record: TreatmentRecord): Result<String> = try {
        val docRef = collection.document()
        val newRecord = record.copy(id = docRef.id)
        docRef.set(newRecord).await()
        Result.success(docRef.id)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateTreatmentRecord(record: TreatmentRecord): Result<Unit> = try {
        if (record.id.isBlank()) throw IllegalArgumentException("Treatment record ID is required.")
        collection.document(record.id).set(record).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteTreatmentRecord(id: String): Result<Unit> = try {
        collection.document(id).delete().await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
