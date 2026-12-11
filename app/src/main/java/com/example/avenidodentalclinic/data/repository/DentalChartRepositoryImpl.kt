package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.DentalChart
import com.example.avenidodentalclinic.domain.repository.DentalChartRepository
import com.google.firebase.firestore.FirebaseFirestore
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
                    close(error)
                    return@addSnapshotListener
                }
                val chart = snapshot?.toObject(DentalChart::class.java)
                trySend(chart)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun updateDentalChart(dentalChart: DentalChart): Result<Unit> = try {
        firestore.collection("dentalCharts").document(dentalChart.patientId)
            .set(dentalChart).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
