package com.example.avenidodentalclinic.domain.model

data class Patient(
    val id: String = "",
    val fullName: String = "",
    val dateOfBirth: String = "",
    val age: Int? = null,
    val gender: String = "",
    val contactNumber: String = "",
    val address: String = "",
    val email: String = "",
    val emergencyContact: String = "",
    val medicalHistory: String = "",
    val allergies: String = "",
    val currentMedications: String = "",
    val dentalHistory: String = "",
    val notes: String = "",
    val outstandingBalance: Double = 0.0
)
