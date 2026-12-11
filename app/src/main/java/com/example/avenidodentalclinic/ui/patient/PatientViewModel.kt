package com.example.avenidodentalclinic.ui.patient

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.domain.repository.PatientRepository
import com.example.avenidodentalclinic.domain.repository.SmsStatus
import com.example.avenidodentalclinic.domain.usecase.SendWelcomeNotificationUseCase
import com.example.avenidodentalclinic.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PatientViewModel @Inject constructor(
    private val repository: PatientRepository,
    private val sendWelcomeNotificationUseCase: SendWelcomeNotificationUseCase
) : ViewModel() {

    val patients: StateFlow<List<Patient>> = repository.getPatients()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _patientOperationState = MutableStateFlow<Resource<Unit>>(Resource.Idle())
    val patientOperationState: StateFlow<Resource<Unit>> = _patientOperationState.asStateFlow()

    fun getPatientById(id: String): Flow<Patient?> = repository.getPatientById(id)

    fun addPatient(patient: Patient) {
        viewModelScope.launch {
            _patientOperationState.value = Resource.Loading()
            val result = repository.addPatient(patient)
            if (result.isSuccess) {
                // Send welcome notifications and wait for result for the UI
                val smsResult = sendWelcomeNotificationUseCase(patient)
                
                val statusMessage = when {
                    smsResult.isSuccess -> {
                        when (smsResult.getOrNull()) {
                            SmsStatus.QUEUED -> 
                                "Patient saved successfully. Welcome SMS is queued."
                            else -> 
                                "Patient saved successfully. Welcome SMS sent."
                        }
                    }
                    else -> "Patient saved successfully, but the welcome SMS could not be sent."
                }
                
                _patientOperationState.value = Resource.Success(Unit, statusMessage)
            } else {
                _patientOperationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to add patient")
            }
        }
    }

    fun updatePatient(patient: Patient) {
        viewModelScope.launch {
            _patientOperationState.value = Resource.Loading()
            val result = repository.updatePatient(patient)
            if (result.isSuccess) {
                _patientOperationState.value = Resource.Success(Unit)
            } else {
                _patientOperationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to update patient")
            }
        }
    }

    fun deletePatient(id: String) {
        viewModelScope.launch {
            _patientOperationState.value = Resource.Loading()
            val result = repository.deletePatient(id)
            if (result.isSuccess) {
                _patientOperationState.value = Resource.Success(Unit)
            } else {
                _patientOperationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to delete patient")
            }
        }
    }
}
