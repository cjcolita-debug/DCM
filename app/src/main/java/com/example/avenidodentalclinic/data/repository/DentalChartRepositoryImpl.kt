package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.DentalChart
import com.example.avenidodentalclinic.domain.repository.DentalChartRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class DentalChartRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : DentalChartRepository {

    override fun getDentalChart(patientId: String): Flow<DentalChart?> = callbackFlow {
        val listener = firestore.collection("dentalCharts").document(patientId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                val chart = if (snapshot != null && snapshot.exists()) {
                    runCatching { snapshot.toObject(DentalChart::class.java) }.getOrNull()
                } else {
                    null
                }
                trySend(chart)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun updateDentalChart(dentalChart: DentalChart): Result<Unit> = try {
        if (dentalChart.patientId.isBlank()) {
            throw IllegalArgumentException("Patient ID is required to save dental chart.")
        }
        // Write ONLY FDI fields with mergeFields so:
        // 1. Existing legacy Universal `teeth` field in Firestore is NEVER overwritten or deleted.
        // 2. The `fdiTeeth` map is replaced atomically, so erasing a surface or resetting a tooth
        //    cleanly removes stale keys instead of keeping them via recursive deep-merge.
        val payload = mapOf(
            "patientId" to dentalChart.patientId,
            "notation" to dentalChart.notation,
            "dentitionMode" to dentalChart.dentitionMode,
            "fdiTeeth" to dentalChart.fdiTeeth,
            "updatedAt" to dentalChart.updatedAt
        )
        firestore.collection("dentalCharts").document(dentalChart.patientId)
            .set(
                payload,
                SetOptions.mergeFields("patientId", "notation", "dentitionMode", "fdiTeeth", "updatedAt")
            ).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
