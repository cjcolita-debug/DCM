package com.example.avenidodentalclinic.ui.patient

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.*
import com.example.avenidodentalclinic.domain.repository.*
import com.example.avenidodentalclinic.util.DentalChartMapper
import com.example.avenidodentalclinic.util.Resource
import com.example.avenidodentalclinic.util.ValidationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@HiltViewModel
class PatientProfileViewModel @Inject constructor(
    private val patientRepository: PatientRepository,
    private val billingRepository: BillingRepository,
    private val treatmentRecordRepository: TreatmentRecordRepository,
    private val patientFileRepository: PatientFileRepository,
    private val dentalChartRepository: DentalChartRepository,
    private val emailRepository: EmailRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val notificationRepository: NotificationRepository,
    private val staffRepository: StaffRepository,
    private val authRepository: AuthRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val patientId: String = checkNotNull(savedStateHandle["patientId"])

    private val _patient = MutableStateFlow<Patient?>(null)
    val patient: StateFlow<Patient?> = _patient.asStateFlow()

    private val _isLoadingPatient = MutableStateFlow(true)
    val isLoadingPatient: StateFlow<Boolean> = _isLoadingPatient.asStateFlow()

    private val _patientDeleted = MutableStateFlow(false)
    val patientDeleted: StateFlow<Boolean> = _patientDeleted.asStateFlow()

    private val _invoices = MutableStateFlow<List<Invoice>>(emptyList())
    val invoices: StateFlow<List<Invoice>> = _invoices.asStateFlow()

    private val _payments = MutableStateFlow<List<Payment>>(emptyList())
    val payments: StateFlow<List<Payment>> = _payments.asStateFlow()

    private val _treatmentRecords = MutableStateFlow<List<TreatmentRecord>>(emptyList())
    val treatmentRecords: StateFlow<List<TreatmentRecord>> = _treatmentRecords.asStateFlow()

    private val _files = MutableStateFlow<List<PatientFile>>(emptyList())
    val files: StateFlow<List<PatientFile>> = _files.asStateFlow()

    private val _legacyUniversalTeeth = MutableStateFlow<List<Tooth>>(emptyList())
    private val _isDentalChartLoaded = MutableStateFlow(false)
    private var hasUserChangedDentitionMode = false

    private val _fdiTeeth = MutableStateFlow<Map<Int, FdiToothRecord>>(DentalChartMapper.resolveFdiTeeth(null))
    val fdiTeeth: StateFlow<Map<Int, FdiToothRecord>> = _fdiTeeth.asStateFlow()

    private val _dentitionMode = MutableStateFlow(DentitionMode.PERMANENT)
    val dentitionMode: StateFlow<DentitionMode> = _dentitionMode.asStateFlow()

    private val _operationState = MutableStateFlow<Resource<Unit>>(Resource.Idle())
    val operationState: StateFlow<Resource<Unit>> = _operationState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            patientRepository.getPatientById(patientId)
                .catch {
                    _patient.value = null
                    _isLoadingPatient.value = false
                }
                .collect {
                    _patient.value = it
                    _isLoadingPatient.value = false
                }
        }
        viewModelScope.launch {
            billingRepository.getInvoicesByPatient(patientId)
                .catch { _invoices.value = emptyList() }
                .collect { _invoices.value = it }
        }
        viewModelScope.launch {
            billingRepository.getPaymentHistory(patientId)
                .catch { _payments.value = emptyList() }
                .collect { _payments.value = it }
        }
        viewModelScope.launch {
            treatmentRecordRepository.getTreatmentRecordsByPatient(patientId)
                .catch { _treatmentRecords.value = emptyList() }
                .collect { _treatmentRecords.value = it }
        }
        viewModelScope.launch {
            patientFileRepository.getFilesByPatient(patientId)
                .catch { _files.value = emptyList() }
                .collect { _files.value = it }
        }
        viewModelScope.launch {
            dentalChartRepository.getDentalChart(patientId)
                .catch { _isDentalChartLoaded.value = true }
                .collect { chart ->
                    // Never overwrite legacy Universal teeth on read; resolve FDI non-destructively in memory
                    _legacyUniversalTeeth.value = chart?.teeth ?: emptyList()
                    _fdiTeeth.value = DentalChartMapper.resolveFdiTeeth(chart)
                    val savedMode = chart?.dentitionMode?.let {
                        runCatching { DentitionMode.valueOf(it) }.getOrNull()
                    }
                    if (savedMode != null && !hasUserChangedDentitionMode) {
                        _dentitionMode.value = savedMode
                    }
                    _isDentalChartLoaded.value = true
                }
        }
    }

    fun selectDentitionMode(mode: DentitionMode) {
        hasUserChangedDentitionMode = true
        _dentitionMode.value = mode
    }

    fun updateFdiTeeth(
        updates: Map<Int, FdiToothRecord>,
        dentitionMode: DentitionMode = _dentitionMode.value,
        successMessage: String? = null
    ) {
        if (_operationState.value is Resource.Loading || !_isDentalChartLoaded.value) return
        val validUpdates = updates.filterKeys { DentalChartMapper.isValidFdiNumber(it) }
        if (validUpdates.isEmpty()) return

        viewModelScope.launch {
            val actor = authRepository.currentUser.firstOrNull()
            if (!RolePermissions.canEditDentalChart(actor)) {
                _operationState.value = Resource.Error("You do not have permission to edit dental charts.")
                return@launch
            }
            _operationState.value = Resource.Loading()
            val now = System.currentTimeMillis()
            val merged = _fdiTeeth.value.toMutableMap()
            validUpdates.forEach { (fdi, record) ->
                merged[fdi] = record.copy(fdiNumber = fdi, updatedAt = now)
            }

            // Preserve explicit UNCHARTED overrides for any tooth that had a legacy Universal record
            val legacyOverrides = DentalChartMapper.legacyChartedFdiNumbers(_legacyUniversalTeeth.value)
                .filter { fdi -> merged[fdi]?.isCharted() != true }
                .toSet()

            val chartToSave = DentalChart(
                patientId = patientId,
                teeth = _legacyUniversalTeeth.value,
                notation = "FDI",
                dentitionMode = dentitionMode.name,
                fdiTeeth = DentalChartMapper.toFirestoreFdiMap(merged, legacyOverrides),
                updatedAt = now
            )

            val result = dentalChartRepository.updateDentalChart(chartToSave)
            if (result.isSuccess) {
                _fdiTeeth.value = merged
                _dentitionMode.value = dentitionMode
                val toothLabel = if (validUpdates.size == 1) {
                    "Tooth #${validUpdates.keys.first()}"
                } else {
                    "${validUpdates.size} teeth (${validUpdates.keys.sorted().joinToString(", ")})"
                }
                logCurrentUserActivity(
                    action = "Updated Dental Chart",
                    details = "${_patient.value?.fullName ?: "Patient"} • $toothLabel"
                )
                _operationState.value = Resource.Success(
                    Unit,
                    successMessage ?: "Dental chart saved ($toothLabel)."
                )
            } else {
                _operationState.value = Resource.Error(
                    result.exceptionOrNull()?.message ?: "Failed to update dental chart"
                )
            }
        }
    }

    fun markUnchartedSound(mode: DentitionMode = _dentitionMode.value) {
        if (_operationState.value is Resource.Loading) return
        val before = _fdiTeeth.value
        val after = DentalChartMapper.markUnchartedAsSound(before, mode)
        val changed = after.filter { (fdi, rec) -> before[fdi] != rec }
        if (changed.isEmpty()) {
            _operationState.value = Resource.Success(Unit, "All teeth in ${mode.label} dentition are already charted.")
            return
        }
        updateFdiTeeth(
            updates = changed,
            dentitionMode = mode,
            successMessage = "Marked ${changed.size} uncharted teeth as Sound."
        )
    }

    fun deletePatient() {
        if (_operationState.value is Resource.Loading) return
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val patientName = _patient.value?.fullName ?: patientId
            val result = patientRepository.deletePatient(patientId)
            if (result.isSuccess) {
                logCurrentUserActivity(
                    action = "Deleted Patient",
                    details = "Deleted patient record for $patientName"
                )
                _patientDeleted.value = true
                _operationState.value = Resource.Success(Unit, "Patient deleted.")
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to delete patient")
            }
        }
    }

    fun recordPayment(payment: Payment) {
        if (_operationState.value is Resource.Loading) return
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val invoiceBefore = _invoices.value.find { it.id == payment.billingId }
            val result = billingRepository.recordPayment(payment)
            if (result.isSuccess) {
                val currentPatient = _patient.value

                // Record in-app notification & activity log
                notificationRepository.addNotification(
                    Notification(
                        title = "Payment Received",
                        message = "${ValidationUtils.formatCurrency(payment.paymentAmount)} from ${payment.patientName} (${payment.treatmentName})",
                        type = NotificationType.PAYMENT_RECEIVED,
                        patientId = payment.patientId,
                        relatedId = payment.billingId
                    )
                )
                logCurrentUserActivity(
                    action = "Recorded Payment",
                    details = "${ValidationUtils.formatCurrency(payment.paymentAmount)} (${payment.paymentMethod}) for ${payment.patientName} - ${payment.treatmentName}"
                )

                if (currentPatient != null && invoiceBefore != null) {
                    val emailEnabled = userPreferencesRepository.emailNotificationsFlow.first()

                    val updatedTotalPaid = (invoiceBefore.amountPaid + payment.paymentAmount).coerceAtMost(invoiceBefore.total)
                    val remainingBalance = (invoiceBefore.total - updatedTotalPaid).coerceAtLeast(0.0)

                    val formattedAmount = String.format(Locale.getDefault(), "%,.2f", payment.paymentAmount)
                    val formattedTotalPaid = String.format(Locale.getDefault(), "%,.2f", updatedTotalPaid)
                    val formattedBalance = String.format(Locale.getDefault(), "%,.2f", remainingBalance)

                    var emailFailed = false

                    if (emailEnabled && currentPatient.email.isNotBlank()) {
                        val emailResult = emailRepository.sendPaymentEmail(
                            recipientEmail = currentPatient.email,
                            patientName = currentPatient.fullName,
                            treatmentName = payment.treatmentName,
                            paymentAmount = formattedAmount,
                            totalPaid = formattedTotalPaid,
                            remainingBalance = formattedBalance,
                            paymentMethod = payment.paymentMethod,
                            date = "${payment.paymentDate} ${payment.paymentTime}"
                        )
                        if (emailResult.isFailure) {
                            emailFailed = true
                        }
                    }

                    val notice = if (emailFailed) {
                        "Payment saved, but email notification could not be sent."
                    } else {
                        "Payment recorded successfully."
                    }
                    _operationState.value = Resource.Success(Unit, notice)
                } else {
                    _operationState.value = Resource.Success(Unit, "Payment recorded successfully.")
                }
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to record payment")
            }
        }
    }

    fun addTreatmentRecord(record: TreatmentRecord, initialPaymentMethod: String = "Cash") {
        if (_operationState.value is Resource.Loading) return
        viewModelScope.launch {
            val actor = authRepository.currentUser.firstOrNull()
            if (!RolePermissions.canManageTreatmentRecords(actor)) {
                _operationState.value = Resource.Error("You do not have permission to add treatment records.")
                return@launch
            }
            _operationState.value = Resource.Loading()
            val now = Calendar.getInstance().time

            val initialPayment = if (record.amountPaid > 0.0) {
                Payment(
                    patientId = record.patientId,
                    patientName = record.patientName,
                    treatmentId = record.treatmentId,
                    treatmentName = record.treatmentName,
                    paymentAmount = record.amountPaid,
                    paymentDate = record.date.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now) },
                    paymentTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(now),
                    paymentMethod = initialPaymentMethod,
                    recordedBy = actor?.name?.ifBlank { actor.email } ?: "Staff",
                    referenceNumber = "Initial Payment"
                )
            } else null

            // Atomically create TreatmentRecord + linked Invoice + optional initial Payment + update balance
            val result = billingRepository.createTreatmentRecordWithInvoice(record, initialPayment)
            if (result.isSuccess) {
                val treatmentRecordId = result.getOrNull() ?: ""
                notificationRepository.addNotification(
                    Notification(
                        title = "Treatment Recorded",
                        message = "${record.treatmentName} recorded for ${record.patientName}.",
                        type = NotificationType.TREATMENT_UPDATE,
                        patientId = record.patientId,
                        relatedId = treatmentRecordId
                    )
                )
                logCurrentUserActivity(
                    action = "Added Treatment Record",
                    details = "${record.treatmentName} for ${record.patientName} (${ValidationUtils.formatCurrency(record.cost)})"
                )
                _operationState.value = Resource.Success(Unit, "Treatment record saved.")
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to add treatment record")
            }
        }
    }

    fun updateTreatmentRecord(record: TreatmentRecord) {
        if (_operationState.value is Resource.Loading) return
        viewModelScope.launch {
            val actor = authRepository.currentUser.firstOrNull()
            if (!RolePermissions.canManageTreatmentRecords(actor)) {
                _operationState.value = Resource.Error("You do not have permission to edit treatment records.")
                return@launch
            }
            _operationState.value = Resource.Loading()
            val result = treatmentRecordRepository.updateTreatmentRecord(record)
            if (result.isSuccess) {
                logCurrentUserActivity(
                    action = "Updated Treatment Record",
                    details = "Updated ${record.treatmentName} for ${record.patientName}"
                )
                _operationState.value = Resource.Success(Unit, "Treatment record updated.")
            } else {
                _operationState.value = Resource.Error(
                    result.exceptionOrNull()?.message ?: "Failed to update treatment record"
                )
            }
        }
    }

    fun deleteTreatmentRecord(record: TreatmentRecord) {
        if (_operationState.value is Resource.Loading) return
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = billingRepository.deleteUnpaidTreatmentRecordAndInvoice(record.id)
            if (result.isSuccess) {
                logCurrentUserActivity(
                    action = "Deleted Treatment Record",
                    details = "Removed ${record.treatmentName} for ${record.patientName}"
                )
                _operationState.value = Resource.Success(Unit, "Treatment record deleted.")
            } else {
                _operationState.value = Resource.Error(
                    result.exceptionOrNull()?.message ?: "Failed to delete treatment record"
                )
            }
        }
    }

    fun uploadFile(fileName: String, fileData: ByteArray, fileType: String = "Photo") {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val uploadResult = patientFileRepository.uploadFile(patientId, fileName, fileData)
            if (uploadResult.isSuccess) {
                val downloadUrl = uploadResult.getOrThrow()
                val patientFile = PatientFile(
                    patientId = patientId,
                    fileName = fileName,
                    fileType = fileType,
                    fileUrl = downloadUrl,
                    uploadDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                )
                val metadataResult = patientFileRepository.uploadFileMetadata(patientFile)
                if (metadataResult.isSuccess) {
                    logCurrentUserActivity(
                        action = "Uploaded Patient File",
                        details = "$fileName for ${_patient.value?.fullName ?: patientId}"
                    )
                    _operationState.value = Resource.Success(Unit, "File uploaded successfully.")
                } else {
                    _operationState.value = Resource.Error(metadataResult.exceptionOrNull()?.message ?: "Failed to save file metadata")
                }
            } else {
                _operationState.value = Resource.Error(uploadResult.exceptionOrNull()?.message ?: "Failed to upload file")
            }
        }
    }

    fun deleteFile(fileId: String, fileUrl: String) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = patientFileRepository.deleteFile(fileId, fileUrl)
            if (result.isSuccess) {
                logCurrentUserActivity(
                    action = "Deleted Patient File",
                    details = "Removed file from ${_patient.value?.fullName ?: patientId}"
                )
                _operationState.value = Resource.Success(Unit, "File deleted.")
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to delete file")
            }
        }
    }

    fun resetOperationState() {
        _operationState.value = Resource.Idle()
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
