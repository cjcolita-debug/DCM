package com.example.avenidodentalclinic.ui.patient

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.*
import com.example.avenidodentalclinic.domain.repository.*
import com.example.avenidodentalclinic.util.Resource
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
    private val smsRepository: SmsRepository,
    private val emailRepository: EmailRepository,
    private val clinicRepository: ClinicRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val patientId: String = checkNotNull(savedStateHandle["patientId"])

    private val _patient = MutableStateFlow<Patient?>(null)
    val patient: StateFlow<Patient?> = _patient.asStateFlow()

    private val _invoices = MutableStateFlow<List<Invoice>>(emptyList())
    val invoices: StateFlow<List<Invoice>> = _invoices.asStateFlow()

    private val _payments = MutableStateFlow<List<Payment>>(emptyList())
    val payments: StateFlow<List<Payment>> = _payments.asStateFlow()

    private val _treatmentRecords = MutableStateFlow<List<TreatmentRecord>>(emptyList())
    val treatmentRecords: StateFlow<List<TreatmentRecord>> = _treatmentRecords.asStateFlow()

    private val _files = MutableStateFlow<List<PatientFile>>(emptyList())
    val files: StateFlow<List<PatientFile>> = _files.asStateFlow()

    private val _operationState = MutableStateFlow<Resource<Unit>>(Resource.Idle())
    val operationState: StateFlow<Resource<Unit>> = _operationState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            patientRepository.getPatientById(patientId)
                .catch { _patient.value = null }
                .collect { _patient.value = it }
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
    }

    fun deletePatient() {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = patientRepository.deletePatient(patientId)
            if (result.isSuccess) {
                _operationState.value = Resource.Success(Unit)
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to delete patient")
            }
        }
    }

    fun recordPayment(payment: Payment) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = billingRepository.recordPayment(payment)
            if (result.isSuccess) {
                val currentPatient = _patient.value
                val invoice = _invoices.value.find { it.id == payment.billingId }

                if (currentPatient != null && invoice != null) {
                    val updatedTotalPaid = invoice.amountPaid + payment.paymentAmount
                    val remainingBalance = (invoice.total - updatedTotalPaid).coerceAtLeast(0.0)
                    val clinicName = clinicRepository.getClinicProfile().firstOrNull()?.name ?: "Avenido Dental Clinic"

                    val formattedAmount = String.format(Locale.getDefault(), "%,.2f", payment.paymentAmount)
                    val formattedTotalPaid = String.format(Locale.getDefault(), "%,.2f", updatedTotalPaid)
                    val formattedBalance = String.format(Locale.getDefault(), "%,.2f", remainingBalance)

                    val smsMessage = "Hello ${currentPatient.fullName}! Thank you for your payment at $clinicName.\n" +
                            "Payment received: ₱$formattedAmount\n" +
                            "Treatment: ${payment.treatmentName}\n" +
                            "Total Paid: ₱$formattedTotalPaid\n" +
                            "Remaining Balance: ₱$formattedBalance\n" +
                            "Payment Method: ${payment.paymentMethod}\n" +
                            "Date: ${payment.paymentDate}\n" +
                            "Thank you!"

                    var smsFailed = false
                    var smsError = ""
                    var emailFailed = false

                    // 1. Attempt SMS
                    if (currentPatient.contactNumber.isNotBlank()) {
                        val smsResult = smsRepository.sendSms(currentPatient.contactNumber, smsMessage)
                        if (smsResult.isFailure) {
                            smsFailed = true
                            smsError = smsResult.exceptionOrNull()?.message ?: "Unknown SMS error"
                        }
                    }

                    // 2. Attempt Email
                    if (currentPatient.email.isNotBlank()) {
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

                    // 3. Aggregate Results
                    when {
                        smsFailed && emailFailed -> {
                            _operationState.value = Resource.Error("Payment saved, but both SMS and email notifications failed.")
                        }
                        smsFailed -> {
                            _operationState.value = Resource.Error("Payment saved, but SMS failed: $smsError")
                        }
                        emailFailed -> {
                            _operationState.value = Resource.Error("Payment saved successfully, but email notification could not be sent.")
                        }
                        else -> {
                            _operationState.value = Resource.Success(Unit)
                        }
                    }
                } else {
                    _operationState.value = Resource.Success(Unit)
                }
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to record payment")
            }
        }
    }

    fun addTreatmentRecord(record: TreatmentRecord) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = treatmentRecordRepository.addTreatmentRecord(record)
            if (result.isSuccess) {
                val treatmentRecordId = result.getOrNull() ?: ""
                // Create a corresponding invoice
                val invoice = Invoice(
                    patientId = record.patientId,
                    patientName = record.patientName,
                    treatmentId = record.treatmentId,
                    treatmentName = record.treatmentName,
                    amount = record.originalPrice,
                    discount = record.discount,
                    total = record.cost,
                    amountPaid = record.amountPaid,
                    balance = record.balance,
                    status = when (record.status) {
                        "Paid" -> "PAID"
                        "Partially Paid" -> "PARTIALLY_PAID"
                        else -> "UNPAID"
                    },
                    date = record.date,
                    treatmentRecordId = treatmentRecordId
                )
                billingRepository.createInvoice(invoice)
                _operationState.value = Resource.Success(Unit)
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to add treatment record")
            }
        }
    }

    fun deleteTreatmentRecord(id: String) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = treatmentRecordRepository.deleteTreatmentRecord(id)
            if (result.isSuccess) {
                _operationState.value = Resource.Success(Unit)
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to delete treatment record")
            }
        }
    }

    fun uploadFile(fileName: String, fileData: ByteArray) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val uploadResult = patientFileRepository.uploadFile(patientId, fileName, fileData)
            if (uploadResult.isSuccess) {
                val downloadUrl = uploadResult.getOrThrow()
                val patientFile = PatientFile(
                    patientId = patientId,
                    fileName = fileName,
                    fileType = "Photo",
                    fileUrl = downloadUrl,
                    uploadDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                )
                val metadataResult = patientFileRepository.uploadFileMetadata(patientFile)
                if (metadataResult.isSuccess) {
                    _operationState.value = Resource.Success(Unit)
                } else {
                    _operationState.value = Resource.Error(metadataResult.exceptionOrNull()?.message ?: "Failed to save file metadata")
                }
            } else {
                _operationState.value = Resource.Error(uploadResult.exceptionOrNull()?.message ?: "Failed to upload file")
            }
        }
    }

    fun uploadFileMetadata(file: PatientFile) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = patientFileRepository.uploadFileMetadata(file)
            if (result.isSuccess) {
                _operationState.value = Resource.Success(Unit)
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to upload file metadata")
            }
        }
    }

    fun deleteFile(fileId: String, fileUrl: String) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = patientFileRepository.deleteFile(fileId, fileUrl)
            if (result.isSuccess) {
                _operationState.value = Resource.Success(Unit)
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to delete file")
            }
        }
    }

    fun resetOperationState() {
        _operationState.value = Resource.Idle()
    }
}
