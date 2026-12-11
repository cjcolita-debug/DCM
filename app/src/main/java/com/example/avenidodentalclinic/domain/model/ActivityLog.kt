package com.example.avenidodentalclinic.domain.model

data class ActivityLog(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userRole: String = "",
    val action: String = "",
    val details: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
