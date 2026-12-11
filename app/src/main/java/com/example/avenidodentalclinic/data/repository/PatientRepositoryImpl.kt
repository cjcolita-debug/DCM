package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.domain.repository.PatientRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class PatientRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : PatientRepository {

    private val patientsCollection = firestore.collection("patients")

    override fun getPatients(): Flow<List<Patient>> = callbackFlow {
        val listener = patientsCollection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                return@addSnapshotListener
            }
            val patients = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(Patient::class.java)?.copy(id = doc.id)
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
            val patient = snapshot?.toObject(Patient::class.java)?.copy(id = snapshot.id)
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
                    doc.toObject(Patient::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(patients)
            }
        awaitClose { listener.remove() }
    }
}
