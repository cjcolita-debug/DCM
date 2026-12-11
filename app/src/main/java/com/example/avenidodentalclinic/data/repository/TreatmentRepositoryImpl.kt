package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.Treatment
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.domain.repository.TreatmentRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class TreatmentRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : TreatmentRepository {

    private val treatmentsCollection = firestore.collection("treatments")

    private suspend fun getCallerRoleIfActive(): UserRole {
        val uid = auth.currentUser?.uid ?: throw SecurityException("Authentication required.")
        val userDoc = firestore.collection("users").document(uid).get().await()
        val isActive = userDoc.getBoolean("isActive") ?: false
        if (!isActive) throw SecurityException("Account is deactivated.")
        val roleStr = userDoc.getString("role") ?: throw SecurityException("User role not found.")
        return runCatching { UserRole.valueOf(roleStr) }.getOrNull()
            ?: throw SecurityException("Invalid user role.")
    }

    override fun getTreatments(): Flow<List<Treatment>> = callbackFlow {
        val listener = treatmentsCollection.addSnapshotListener { snapshot, error ->
            if (error != null) return@addSnapshotListener
            val treatments = snapshot?.documents?.mapNotNull { doc ->
                runCatching { doc.toObject(Treatment::class.java)?.copy(id = doc.id) }.getOrNull()
            } ?: emptyList()
            trySend(treatments)
        }
        awaitClose { listener.remove() }
    }

    override suspend fun addTreatment(treatment: Treatment): Result<Unit> = try {
        val role = getCallerRoleIfActive()
        if (role != UserRole.ADMIN && role != UserRole.DENTIST) {
            throw SecurityException("Only administrators or dentists can add clinic treatments.")
        }
        val docRef = treatmentsCollection.document()
        val newTreatment = treatment.copy(id = docRef.id)
        docRef.set(newTreatment).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateTreatment(treatment: Treatment): Result<Unit> = try {
        val role = getCallerRoleIfActive()
        if (role != UserRole.ADMIN && role != UserRole.DENTIST) {
            throw SecurityException("Only administrators or dentists can update clinic treatments.")
        }
        treatmentsCollection.document(treatment.id).set(treatment).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteTreatment(id: String): Result<Unit> = try {
        val role = getCallerRoleIfActive()
        if (role != UserRole.ADMIN) {
            throw SecurityException("Only administrators can delete clinic treatments.")
        }
        treatmentsCollection.document(id).delete().await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
