package com.example.avenidodentalclinic.domain.model

data class PatientFile(
    val id: String = "",
    val patientId: String = "",
    val fileName: String = "",
    val fileType: String = "", // e.g., "X-ray", "Prescription", "Photo"
    val fileUrl: String = "",  // URL to the file in storage (or placeholder for now)
    val uploadDate: String = "",
    val description: String = ""
)
