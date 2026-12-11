package com.example.avenidodentalclinic.domain.model

enum class PaymentStatus {
    PAID,
    PARTIALLY_PAID,
    UNPAID
}

data class Invoice(
    val id: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val treatmentId: String = "",
    val treatmentName: String = "",
    val amount: Double = 0.0,
    val discount: Double = 0.0,
    val total: Double = 0.0,
    val amountPaid: Double = 0.0,
    val balance: Double = 0.0,
    val status: String = "UNPAID",
    val date: String = "",
    val treatmentRecordId: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
