package com.example.avenidodentalclinic.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.Invoice
import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.domain.model.Payment
import com.example.avenidodentalclinic.domain.model.TreatmentRecord
import com.example.avenidodentalclinic.domain.repository.BillingRepository
import com.example.avenidodentalclinic.domain.repository.PatientRepository
import com.example.avenidodentalclinic.domain.repository.TreatmentRecordRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

enum class ReportPeriod(val label: String) {
    ALL_TIME("All Time"),
    THIS_MONTH("This Month"),
    TODAY("Today")
}

data class TreatmentReportSummary(
    val treatmentName: String,
    val count: Int,
    val totalRevenue: Double
)

data class ReportsState(
    val period: ReportPeriod = ReportPeriod.ALL_TIME,
    val totalPatients: Int = 0,
    val totalInvoices: Int = 0,
    val totalBilled: Double = 0.0,
    val totalCollected: Double = 0.0,
    val totalOutstanding: Double = 0.0,
    val collectionRatePercent: Int = 0,
    val paymentMethodTotals: Map<String, Double> = emptyMap(),
    val topTreatments: List<TreatmentReportSummary> = emptyList(),
    val patientsWithBalance: List<Patient> = emptyList()
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    patientRepository: PatientRepository,
    billingRepository: BillingRepository,
    treatmentRecordRepository: TreatmentRecordRepository
) : ViewModel() {

    private val _selectedPeriod = MutableStateFlow(ReportPeriod.ALL_TIME)
    val selectedPeriod: StateFlow<ReportPeriod> = _selectedPeriod.asStateFlow()

    val state: StateFlow<ReportsState> = combine(
        _selectedPeriod,
        patientRepository.getPatients().catch { emit(emptyList()) },
        billingRepository.getAllInvoices().catch { emit(emptyList()) },
        billingRepository.getAllPayments().catch { emit(emptyList()) },
        treatmentRecordRepository.getAllTreatmentRecords().catch { emit(emptyList()) }
    ) { period, patients, invoices, payments, records ->
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val monthPrefix = todayStr.take(7) // yyyy-MM

        val filteredInvoices = invoices.filter { matchesPeriod(it.date, period, todayStr, monthPrefix) }
        val filteredPayments = payments.filter { matchesPeriod(it.paymentDate, period, todayStr, monthPrefix) }
        val filteredRecords = records.filter { matchesPeriod(it.date, period, todayStr, monthPrefix) }

        val totalBilled = filteredInvoices.sumOf { it.total }
        val totalCollected = filteredPayments.sumOf { it.paymentAmount }
            .takeIf { it > 0.0 || filteredInvoices.all { inv -> inv.amountPaid == 0.0 } }
            ?: filteredInvoices.sumOf { it.amountPaid }
        val totalOutstanding = filteredInvoices.sumOf { it.balance }
        val collectionRate = if (totalBilled > 0.0) {
            ((totalCollected / totalBilled) * 100.0).toInt().coerceIn(0, 100)
        } else 0

        val paymentByMethod = filteredPayments
            .groupBy { it.paymentMethod.ifBlank { "Other" } }
            .mapValues { entry -> entry.value.sumOf { it.paymentAmount } }
            .entries
            .sortedByDescending { it.value }
            .associate { it.key to it.value }

        val topTreatments = filteredRecords
            .groupBy { it.treatmentName.ifBlank { "General Treatment" } }
            .map { (name, list) ->
                TreatmentReportSummary(
                    treatmentName = name,
                    count = list.size,
                    totalRevenue = list.sumOf { it.cost }
                )
            }
            .sortedByDescending { it.totalRevenue }
            .take(8)

        val patientsWithBalance = patients
            .filter { it.outstandingBalance > 0.0 }
            .sortedByDescending { it.outstandingBalance }

        ReportsState(
            period = period,
            totalPatients = patients.size,
            totalInvoices = filteredInvoices.size,
            totalBilled = totalBilled,
            totalCollected = totalCollected,
            totalOutstanding = totalOutstanding,
            collectionRatePercent = collectionRate,
            paymentMethodTotals = paymentByMethod,
            topTreatments = topTreatments,
            patientsWithBalance = patientsWithBalance
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportsState())

    fun selectPeriod(period: ReportPeriod) {
        _selectedPeriod.value = period
    }

    private fun matchesPeriod(
        dateStr: String,
        period: ReportPeriod,
        todayStr: String,
        monthPrefix: String
    ): Boolean = when (period) {
        ReportPeriod.ALL_TIME -> true
        ReportPeriod.THIS_MONTH -> dateStr.startsWith(monthPrefix)
        ReportPeriod.TODAY -> dateStr == todayStr
    }
}
