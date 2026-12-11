package com.example.avenidodentalclinic.domain.model

data class TreatmentRecord(
    val id: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val treatmentId: String = "",
    val treatmentName: String = "",
    val toothNumber: Int? = null,
    val diagnosis: String = "",
    val notes: String = "",
    val dentistName: String = "",
    val date: String = "",
    val cost: Double = 0.0, // This will be the total after discount
    val originalPrice: Double = 0.0,
    val discount: Double = 0.0,
    val amountPaid: Double = 0.0,
    val balance: Double = 0.0,
    val status: String = "Unpaid"
)
