package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.domain.repository.PatientRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class PatientRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : PatientRepository {

    private val patientsCollection = firestore.collection("patients")

    override fun getPatients(): Flow<List<Patient>> = callbackFlow {
        val listener = patientsCollection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                return@addSnapshotListener
            }
            val patients = snapshot?.documents?.mapNotNull { doc ->
                runCatching { doc.toObject(Patient::class.java)?.copy(id = doc.id) }.getOrNull()
            } ?: emptyList()
            trySend(patients)
        }
        awaitClose { listener.remove() }
    }

    override fun getPatientById(id: String): Flow<Patient?> = callbackFlow {
        val listener = patientsCollection.document(id).addSnapshotListener { snapshot, error ->
            if (error != null) {
                return@addSnapshotListener
            }
            val patient = runCatching { snapshot?.toObject(Patient::class.java)?.copy(id = snapshot.id) }.getOrNull()
            trySend(patient)
        }
        awaitClose { listener.remove() }
    }

    override suspend fun addPatient(patient: Patient): Result<Unit> = try {
        val docRef = patientsCollection.document()
        val newPatient = patient.copy(id = docRef.id)
        docRef.set(newPatient).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updatePatient(patient: Patient): Result<Unit> = try {
        patientsCollection.document(patient.id).set(patient).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deletePatient(id: String): Result<Unit> = try {
        val uid = auth.currentUser?.uid ?: throw SecurityException("Authentication required.")
        val userDoc = firestore.collection("users").document(uid).get().await()
        val isAdmin = userDoc.getString("role") == UserRole.ADMIN.name && (userDoc.getBoolean("isActive") ?: false)
        if (!isAdmin) {
            throw SecurityException("Only active administrators can delete patient records.")
        }

        // Preserve financial integrity: block deletion if patient has invoices, payments, or balance
        val patientSnap = patientsCollection.document(id).get().await()
        val balance = patientSnap.getDouble("outstandingBalance") ?: 0.0
        if (balance > 0.0) {
            throw IllegalStateException("Cannot delete a patient with an outstanding balance.")
        }
        val invoicesSnap = firestore.collection("invoices")
            .whereEqualTo("patientId", id)
            .limit(1)
            .get()
            .await()
        if (!invoicesSnap.isEmpty) {
            throw IllegalStateException("Cannot delete a patient who has existing invoices or billing history.")
        }
        val paymentsSnap = firestore.collection("payments")
            .whereEqualTo("patientId", id)
            .limit(1)
            .get()
            .await()
        if (!paymentsSnap.isEmpty) {
            throw IllegalStateException("Cannot delete a patient who has recorded payment history.")
        }

        patientsCollection.document(id).delete().await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun searchPatients(query: String): Flow<List<Patient>> = callbackFlow {
        val listener = patientsCollection
            .whereGreaterThanOrEqualTo("fullName", query)
            .whereLessThanOrEqualTo("fullName", query + "\uf8ff")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }
                val patients = snapshot?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(Patient::class.java)?.copy(id = doc.id) }.getOrNull()
                } ?: emptyList()
                trySend(patients)
            }
        awaitClose { listener.remove() }
    }
}
