package com.example.avenidodentalclinic.ui.patient

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.Notification
import com.example.avenidodentalclinic.domain.model.NotificationType
import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.domain.repository.AuthRepository
import com.example.avenidodentalclinic.domain.repository.NotificationRepository
import com.example.avenidodentalclinic.domain.repository.PatientRepository
import com.example.avenidodentalclinic.domain.repository.StaffRepository
import com.example.avenidodentalclinic.domain.usecase.SendWelcomeNotificationUseCase
import com.example.avenidodentalclinic.domain.usecase.WelcomeDeliveryOutcome
import com.example.avenidodentalclinic.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PatientViewModel @Inject constructor(
    private val repository: PatientRepository,
    private val sendWelcomeNotificationUseCase: SendWelcomeNotificationUseCase,
    private val notificationRepository: NotificationRepository,
    private val staffRepository: StaffRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val patients: StateFlow<List<Patient>> = repository.getPatients()
        .map { list -> list.sortedBy { it.fullName.lowercase() } }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _patientOperationState = MutableStateFlow<Resource<Unit>>(Resource.Idle())
    val patientOperationState: StateFlow<Resource<Unit>> = _patientOperationState.asStateFlow()

    fun getPatientById(id: String): Flow<Patient?> = repository.getPatientById(id)

    fun addPatient(patient: Patient) {
        if (_patientOperationState.value is Resource.Loading) return
        viewModelScope.launch {
            _patientOperationState.value = Resource.Loading()
            val result = repository.addPatient(patient)
            if (result.isSuccess) {
                val outcome = sendWelcomeNotificationUseCase(patient)
                val statusMessage = when (outcome) {
                    WelcomeDeliveryOutcome.EMAIL_SENT -> "Patient saved. Welcome email sent."
                    WelcomeDeliveryOutcome.EMAIL_DISABLED -> "Patient saved successfully."
                    WelcomeDeliveryOutcome.NO_EMAIL -> "Patient saved successfully."
                    WelcomeDeliveryOutcome.EMAIL_FAILED -> "Patient saved, but welcome email could not be sent."
                }

                // Create in-app notification & activity log
                notificationRepository.addNotification(
                    Notification(
                        title = "New Patient Registered",
                        message = "${patient.fullName} has been added to patient records.",
                        type = NotificationType.NEW_PATIENT
                    )
                )
                logCurrentUserActivity(
                    action = "Added Patient",
                    details = "Registered ${patient.fullName} (${patient.contactNumber})"
                )

                _patientOperationState.value = Resource.Success(Unit, statusMessage)
            } else {
                _patientOperationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to add patient")
            }
        }
    }

    fun updatePatient(patient: Patient) {
        if (_patientOperationState.value is Resource.Loading) return
        viewModelScope.launch {
            _patientOperationState.value = Resource.Loading()
            val result = repository.updatePatient(patient)
            if (result.isSuccess) {
                logCurrentUserActivity(
                    action = "Updated Patient",
                    details = "Updated profile for ${patient.fullName}"
                )
                _patientOperationState.value = Resource.Success(Unit, "Patient information updated successfully.")
            } else {
                _patientOperationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to update patient")
            }
        }
    }

    fun deletePatient(id: String) {
        if (_patientOperationState.value is Resource.Loading) return
        viewModelScope.launch {
            _patientOperationState.value = Resource.Loading()
            val result = repository.deletePatient(id)
            if (result.isSuccess) {
                logCurrentUserActivity(
                    action = "Deleted Patient",
                    details = "Removed patient record (ID: $id)"
                )
                _patientOperationState.value = Resource.Success(Unit, "Patient record deleted.")
            } else {
                _patientOperationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to delete patient")
            }
        }
    }

    fun resetOperationState() {
        _patientOperationState.value = Resource.Idle()
    }

    private suspend fun logCurrentUserActivity(action: String, details: String) {
        val actor = authRepository.currentUser.firstOrNull()
        staffRepository.logActivity(
            userId = actor?.id ?: "",
            userName = actor?.name?.ifBlank { actor.email } ?: "Clinic Staff",
            userRole = actor?.role?.name ?: "STAFF",
            action = action,
            details = details
        )
    }
}
