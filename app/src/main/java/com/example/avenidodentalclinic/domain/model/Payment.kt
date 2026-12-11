package com.example.avenidodentalclinic.domain.model

data class Payment(
    val id: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val billingId: String = "", // invoiceId
    val treatmentId: String = "",
    val treatmentName: String = "",
    val paymentAmount: Double = 0.0,
    val paymentDate: String = "",
    val paymentTime: String = "",
    val paymentMethod: String = "",
    val recordedBy: String = "",
    val referenceNumber: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
