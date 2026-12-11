package com.example.avenidodentalclinic.domain.repository

interface EmailRepository {
    suspend fun sendPaymentEmail(
        recipientEmail: String,
        patientName: String,
        treatmentName: String,
        paymentAmount: String,
        totalPaid: String,
        remainingBalance: String,
        paymentMethod: String,
        date: String
    ): Result<Unit>

    suspend fun sendWelcomeEmail(
        recipientEmail: String,
        patientName: String,
        clinicName: String,
        clinicAddress: String,
        clinicContact: String
    ): Result<Unit>
}
