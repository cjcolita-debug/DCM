package com.example.avenidodentalclinic.domain.model

enum class UserRole {
    ADMIN,
    STAFF,
    DENTIST,
    RECEPTIONIST
}

data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val position: String = "",
    val role: UserRole = UserRole.STAFF,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
