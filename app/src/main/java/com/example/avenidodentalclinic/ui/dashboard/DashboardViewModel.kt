package com.example.avenidodentalclinic.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.domain.model.TreatmentRecord
import com.example.avenidodentalclinic.domain.repository.ClinicRepository
import com.example.avenidodentalclinic.domain.repository.PatientRepository
import com.example.avenidodentalclinic.domain.repository.TreatmentRecordRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class DashboardState(
    val totalPatients: Int = 0,
    val activeTreatmentsCount: Int = 0,
    val recentPatients: List<Patient> = emptyList(),
    val treatmentCounts: Map<String, Int> = emptyMap(),
    val clinicName: String = "Avenido Dental Clinic"
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val patientRepository: PatientRepository,
    private val treatmentRecordRepository: TreatmentRecordRepository,
    private val clinicRepository: ClinicRepository
) : ViewModel() {

    val state: StateFlow<DashboardState> = combine(
        patientRepository.getPatients(),
        treatmentRecordRepository.getAllTreatmentRecords(),
        clinicRepository.getClinicProfile()
    ) { patients, treatmentRecords, clinicProfile ->
        val activeTreatments = treatmentRecords.count { it.status != "Paid" }
        
        // Group treatments by name for the overview
        val counts = treatmentRecords.groupBy { it.treatmentName }
            .mapValues { it.value.size }

        DashboardState(
            totalPatients = patients.size,
            activeTreatmentsCount = activeTreatments,
            recentPatients = patients.reversed().take(5),
            treatmentCounts = counts,
            clinicName = clinicProfile?.name ?: "Avenido Dental Clinic"
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardState())
}
