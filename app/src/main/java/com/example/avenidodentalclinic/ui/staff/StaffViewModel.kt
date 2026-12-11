package com.example.avenidodentalclinic.ui.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.ActivityLog
import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.domain.repository.StaffRepository
import com.example.avenidodentalclinic.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StaffViewModel @Inject constructor(
    private val staffRepository: StaffRepository
) : ViewModel() {

    val staffAccounts: StateFlow<List<User>> = staffRepository.getStaffAccounts()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activityLogs: StateFlow<List<ActivityLog>> = staffRepository.getActivityLogs()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _operationState = MutableStateFlow<Resource<Unit>>(Resource.Idle())
    val operationState: StateFlow<Resource<Unit>> = _operationState.asStateFlow()

    fun createStaffAccount(name: String, email: String, password: String, phoneNumber: String, position: String) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = staffRepository.createStaffAccount(name, email, password, phoneNumber, position)
            if (result.isSuccess) {
                _operationState.value = Resource.Success(Unit, "Staff account created successfully.")
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to create staff account.")
            }
        }
    }

    fun updateStaffAccount(staff: User) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = staffRepository.updateStaffAccount(staff)
            if (result.isSuccess) {
                _operationState.value = Resource.Success(Unit, "Staff account updated successfully.")
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to update staff account.")
            }
        }
    }

    fun toggleStaffStatus(staffId: String, currentStatus: Boolean) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val newStatus = !currentStatus
            val result = staffRepository.toggleStaffStatus(staffId, newStatus)
            if (result.isSuccess) {
                _operationState.value = Resource.Success(Unit, "Staff account status updated.")
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to update status.")
            }
        }
    }

    fun logActivity(userId: String, userName: String, userRole: String, action: String, details: String) {
        viewModelScope.launch {
            staffRepository.logActivity(userId, userName, userRole, action, details)
        }
    }

    fun resetOperationState() {
        _operationState.value = Resource.Idle()
    }
}
