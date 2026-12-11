package com.example.avenidodentalclinic.domain.model

data class StaffAccount(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val position: String = "",
    val role: UserRole = UserRole.RECEPTIONIST,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
