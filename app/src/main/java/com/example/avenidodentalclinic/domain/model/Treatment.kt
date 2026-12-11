package com.example.avenidodentalclinic.domain.model

data class Treatment(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val standardPrice: Double = 0.0,
    val estimatedDuration: String = "" // e.g., "30 mins"
)
