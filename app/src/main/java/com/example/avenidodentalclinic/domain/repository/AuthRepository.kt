package com.example.avenidodentalclinic.domain.repository

import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: Flow<User?>
    suspend fun login(email: String, password: String): Result<Unit>
    suspend fun register(name: String, email: String, password: String, role: UserRole): Result<Unit>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    suspend fun logout()
    suspend fun getCurrentUserRole(): UserRole?
}
