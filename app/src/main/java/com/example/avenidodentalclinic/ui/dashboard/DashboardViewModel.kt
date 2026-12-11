package com.example.avenidodentalclinic.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.domain.repository.BillingRepository
import com.example.avenidodentalclinic.domain.repository.ClinicRepository
import com.example.avenidodentalclinic.domain.repository.PatientRepository
import com.example.avenidodentalclinic.domain.repository.TreatmentRecordRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

data class DashboardState(
    val totalPatients: Int = 0,
    val activeTreatmentsCount: Int = 0,
    val totalCollectedRevenue: Double = 0.0,
    val totalOutstandingBalance: Double = 0.0,
    val unpaidInvoicesCount: Int = 0,
    val recentPatients: List<Patient> = emptyList(),
    val treatmentCounts: Map<String, Int> = emptyMap(),
    val clinicName: String = "Avenido Dental Clinic"
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    patientRepository: PatientRepository,
    treatmentRecordRepository: TreatmentRecordRepository,
    billingRepository: BillingRepository,
    clinicRepository: ClinicRepository
) : ViewModel() {

    val state: StateFlow<DashboardState> = combine(
        patientRepository.getPatients().catch { emit(emptyList()) },
        treatmentRecordRepository.getAllTreatmentRecords().catch { emit(emptyList()) },
        billingRepository.getAllInvoices().catch { emit(emptyList()) },
        clinicRepository.getClinicProfile().catch { emit(null) }
    ) { patients, treatmentRecords, invoices, clinicProfile ->
        val activeTreatments = treatmentRecords.count { it.status != "Paid" }
        val collected = invoices.sumOf { it.amountPaid }
        val outstanding = invoices.sumOf { it.balance }
        val unpaidInvoices = invoices.count { it.balance > 0.0 }

        val counts = treatmentRecords
            .groupBy { it.treatmentName }
            .mapValues { it.value.size }

        DashboardState(
            totalPatients = patients.size,
            activeTreatmentsCount = activeTreatments,
            totalCollectedRevenue = collected,
            totalOutstandingBalance = outstanding,
            unpaidInvoicesCount = unpaidInvoices,
            recentPatients = patients.reversed().take(5),
            treatmentCounts = counts,
            clinicName = clinicProfile?.name?.ifBlank { "Avenido Dental Clinic" } ?: "Avenido Dental Clinic"
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardState())
}
