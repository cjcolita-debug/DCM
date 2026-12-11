package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.Treatment
import com.example.avenidodentalclinic.domain.repository.TreatmentRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class TreatmentRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : TreatmentRepository {

    private val treatmentsCollection = firestore.collection("treatments")

    override fun getTreatments(): Flow<List<Treatment>> = callbackFlow {
        val listener = treatmentsCollection.addSnapshotListener { snapshot, error ->
            if (error != null) return@addSnapshotListener
            val treatments = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(Treatment::class.java)?.copy(id = doc.id)
            } ?: emptyList()
            trySend(treatments)
        }
        awaitClose { listener.remove() }
    }

    override suspend fun addTreatment(treatment: Treatment): Result<Unit> = try {
        val docRef = treatmentsCollection.document()
        val newTreatment = treatment.copy(id = docRef.id)
        docRef.set(newTreatment).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateTreatment(treatment: Treatment): Result<Unit> = try {
        treatmentsCollection.document(treatment.id).set(treatment).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteTreatment(id: String): Result<Unit> = try {
        treatmentsCollection.document(id).delete().await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
