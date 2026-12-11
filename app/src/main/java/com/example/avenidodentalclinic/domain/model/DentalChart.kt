package com.example.avenidodentalclinic.domain.model

enum class ToothStatus {
    HEALTHY,
    CAVITY,
    FILLED,
    MISSING,
    EXTRACTED,
    ROOT_CANAL,
    CROWN,
    OTHER
}

data class Tooth(
    val number: Int = 0,
    val status: ToothStatus = ToothStatus.HEALTHY,
    val notes: String = ""
)

data class DentalChart(
    val patientId: String = "",
    val teeth: List<Tooth> = emptyList()
)
