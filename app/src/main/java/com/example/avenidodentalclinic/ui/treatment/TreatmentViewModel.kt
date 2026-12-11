package com.example.avenidodentalclinic.ui.treatment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.Treatment
import com.example.avenidodentalclinic.domain.repository.TreatmentRepository
import com.example.avenidodentalclinic.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TreatmentViewModel @Inject constructor(
    private val repository: TreatmentRepository
) : ViewModel() {

    val treatments: StateFlow<List<Treatment>> = repository.getTreatments()
        .onEach { list ->
            if (list.isEmpty()) {
                seedTreatments()
            }
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun seedTreatments() {
        viewModelScope.launch {
            val defaultTreatments = listOf(
                Treatment(name = "Oral Consultation", standardPrice = 500.0),
                Treatment(name = "Oral Prophylaxis (Cleaning)", standardPrice = 1500.0),
                Treatment(name = "Tooth Extraction", standardPrice = 1000.0),
                Treatment(name = "Surgical Extraction", standardPrice = 5000.0),
                Treatment(name = "Dental Filling", standardPrice = 1200.0),
                Treatment(name = "Temporary Filling", standardPrice = 500.0),
                Treatment(name = "Root Canal Treatment", standardPrice = 8000.0),
                Treatment(name = "Braces Installation", standardPrice = 35000.0),
                Treatment(name = "Braces Adjustment", standardPrice = 1500.0),
                Treatment(name = "Retainer", standardPrice = 5000.0),
                Treatment(name = "Teeth Whitening", standardPrice = 10000.0),
                Treatment(name = "Dental Crown", standardPrice = 12000.0),
                Treatment(name = "Jacket Crown", standardPrice = 8000.0),
                Treatment(name = "Fixed Bridge", standardPrice = 25000.0),
                Treatment(name = "Partial Denture", standardPrice = 7000.0),
                Treatment(name = "Complete Denture", standardPrice = 15000.0),
                Treatment(name = "Veneers", standardPrice = 15000.0),
                Treatment(name = "Periapical X-Ray", standardPrice = 500.0),
                Treatment(name = "Panoramic X-Ray", standardPrice = 1200.0),
                Treatment(name = "Fluoride Treatment", standardPrice = 1000.0),
                Treatment(name = "Sealants", standardPrice = 800.0)
            )
            defaultTreatments.forEach { repository.addTreatment(it) }
        }
    }

    private val _operationState = MutableStateFlow<Resource<Unit>>(Resource.Idle())
    val operationState: StateFlow<Resource<Unit>> = _operationState.asStateFlow()

    fun addTreatment(treatment: Treatment) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = repository.addTreatment(treatment)
            if (result.isSuccess) {
                _operationState.value = Resource.Success(Unit, "Treatment added successfully")
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to add treatment")
            }
        }
    }

    fun updateTreatment(treatment: Treatment) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = repository.updateTreatment(treatment)
            if (result.isSuccess) {
                _operationState.value = Resource.Success(Unit, "Treatment updated successfully")
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to update treatment")
            }
        }
    }

    fun deleteTreatment(id: String) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = repository.deleteTreatment(id)
            if (result.isSuccess) {
                _operationState.value = Resource.Success(Unit, "Treatment deleted successfully")
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to delete treatment")
            }
        }
    }
}
