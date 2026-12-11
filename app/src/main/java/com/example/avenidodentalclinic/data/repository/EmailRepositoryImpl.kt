package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.repository.EmailRepository
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class EmailRepositoryImpl @Inject constructor(
    private val functions: FirebaseFunctions
) : EmailRepository {

    override suspend fun sendPaymentEmail(
        recipientEmail: String,
        patientName: String,
        treatmentName: String,
        paymentAmount: String,
        totalPaid: String,
        remainingBalance: String,
        paymentMethod: String,
        date: String
    ): Result<Unit> = try {
        val data = mapOf(
            "recipientEmail" to recipientEmail,
            "patientName" to patientName,
            "treatmentName" to treatmentName,
            "paymentAmount" to paymentAmount,
            "totalPaid" to totalPaid,
            "remainingBalance" to remainingBalance,
            "paymentMethod" to paymentMethod,
            "date" to date
        )

        functions
            .getHttpsCallable("sendPaymentEmail")
            .call(data)
            .await()

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun sendWelcomeEmail(
        recipientEmail: String,
        patientName: String,
        clinicName: String,
        clinicAddress: String,
        clinicContact: String
    ): Result<Unit> = try {
        val data = mapOf(
            "recipientEmail" to recipientEmail,
            "patientName" to patientName,
            "clinicName" to clinicName,
            "clinicAddress" to clinicAddress,
            "clinicContact" to clinicContact
        )

        functions
            .getHttpsCallable("sendWelcomeEmail")
            .call(data)
            .await()

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
