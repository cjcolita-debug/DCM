package com.example.avenidodentalclinic.domain.repository

import com.example.avenidodentalclinic.domain.model.ActivityLog
import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface StaffRepository {
    fun getStaffAccounts(): Flow<List<User>>
    suspend fun createStaffAccount(
        name: String,
        email: String,
        password: String,
        phoneNumber: String,
        position: String,
        role: UserRole = UserRole.STAFF
    ): Result<Unit>
    suspend fun updateStaffAccount(staff: User): Result<Unit>
    suspend fun toggleStaffStatus(staffId: String, isActive: Boolean): Result<Unit>
    suspend fun logActivity(
        userId: String,
        userName: String,
        userRole: String,
        action: String,
        details: String
    ): Result<Unit>
    fun getActivityLogs(): Flow<List<ActivityLog>>
}
