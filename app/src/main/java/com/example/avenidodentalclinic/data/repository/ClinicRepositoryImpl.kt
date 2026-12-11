package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.ClinicProfile
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.domain.repository.ClinicRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class ClinicRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : ClinicRepository {

    private val clinicCollection = firestore.collection("clinic")
    private val clinicDocId = "profile"

    override fun getClinicProfile(): Flow<ClinicProfile?> = callbackFlow {
        val listener = clinicCollection.document(clinicDocId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                return@addSnapshotListener
            }
            val profile = snapshot?.toObject(ClinicProfile::class.java)
            trySend(profile)
        }
        awaitClose { listener.remove() }
    }

    override suspend fun updateClinicProfile(profile: ClinicProfile): Result<Unit> = try {
        val uid = auth.currentUser?.uid ?: throw SecurityException("Authentication required.")
        val userDoc = firestore.collection("users").document(uid).get().await()
        val isAdmin = userDoc.getString("role") == UserRole.ADMIN.name && (userDoc.getBoolean("isActive") ?: false)
        if (!isAdmin) {
            throw SecurityException("Only active administrators can update the clinic profile.")
        }
        clinicCollection.document(clinicDocId).set(profile).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
