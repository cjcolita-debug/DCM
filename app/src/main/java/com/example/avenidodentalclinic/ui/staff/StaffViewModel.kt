package com.example.avenidodentalclinic.ui.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.ActivityLog
import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.domain.repository.AuthRepository
import com.example.avenidodentalclinic.domain.repository.StaffRepository
import com.example.avenidodentalclinic.util.Resource
import com.example.avenidodentalclinic.util.ValidationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StaffViewModel @Inject constructor(
    private val staffRepository: StaffRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val staffAccounts: StateFlow<List<User>> = staffRepository.getStaffAccounts()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activityLogs: StateFlow<List<ActivityLog>> = staffRepository.getActivityLogs()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _operationState = MutableStateFlow<Resource<Unit>>(Resource.Idle())
    val operationState: StateFlow<Resource<Unit>> = _operationState.asStateFlow()

    fun createStaffAccount(
        name: String,
        email: String,
        password: String,
        phoneNumber: String,
        position: String,
        role: UserRole = UserRole.STAFF
    ) {
        if (name.isBlank()) {
            _operationState.value = Resource.Error("Full name is required.")
            return
        }
        if (!ValidationUtils.isValidEmail(email)) {
            _operationState.value = Resource.Error("Enter a valid email address.")
            return
        }
        if (!ValidationUtils.isValidPassword(password)) {
            _operationState.value = Resource.Error("Password must be at least 6 characters.")
            return
        }

        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = staffRepository.createStaffAccount(name, email, password, phoneNumber, position, role)
            if (result.isSuccess) {
                recordActorActivity("Created Staff Account", "Added ${name.trim()} (${role.name})")
                _operationState.value = Resource.Success(Unit, "Staff account created successfully.")
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to create staff account.")
            }
        }
    }

    fun updateStaffAccount(staff: User) {
        if (staff.name.isBlank()) {
            _operationState.value = Resource.Error("Full name is required.")
            return
        }
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = staffRepository.updateStaffAccount(staff)
            if (result.isSuccess) {
                recordActorActivity("Updated Staff Account", "Updated ${staff.name} (${staff.role.name})")
                _operationState.value = Resource.Success(Unit, "Staff account updated successfully.")
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to update staff account.")
            }
        }
    }

    fun toggleStaffStatus(staff: User) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val newStatus = !staff.isActive
            val result = staffRepository.toggleStaffStatus(staff.id, newStatus)
            if (result.isSuccess) {
                val actionLabel = if (newStatus) "Activated Staff Account" else "Deactivated Staff Account"
                recordActorActivity(actionLabel, "${staff.name} (${staff.email})")
                _operationState.value = Resource.Success(
                    Unit,
                    if (newStatus) "${staff.name} has been activated." else "${staff.name} has been deactivated."
                )
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to update status.")
            }
        }
    }

    private suspend fun recordActorActivity(action: String, details: String) {
        val actor = authRepository.currentUser.firstOrNull()
        staffRepository.logActivity(
            userId = actor?.id ?: "",
            userName = actor?.name?.ifBlank { actor.email } ?: "Admin",
            userRole = actor?.role?.name ?: UserRole.ADMIN.name,
            action = action,
            details = details
        )
    }

    fun resetOperationState() {
        _operationState.value = Resource.Idle()
    }
}
