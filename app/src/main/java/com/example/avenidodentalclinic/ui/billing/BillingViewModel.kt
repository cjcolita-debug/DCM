package com.example.avenidodentalclinic.ui.billing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.Invoice
import com.example.avenidodentalclinic.domain.model.Notification
import com.example.avenidodentalclinic.domain.model.NotificationType
import com.example.avenidodentalclinic.domain.model.Payment
import com.example.avenidodentalclinic.domain.repository.*
import com.example.avenidodentalclinic.util.Resource
import com.example.avenidodentalclinic.util.ValidationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class BillingViewModel @Inject constructor(
    private val repository: BillingRepository,
    private val patientRepository: PatientRepository,
    private val emailRepository: EmailRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val notificationRepository: NotificationRepository,
    private val staffRepository: StaffRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val invoices: StateFlow<List<Invoice>> = repository.getAllInvoices()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _operationState = MutableStateFlow<Resource<Unit>>(Resource.Idle())
    val operationState: StateFlow<Resource<Unit>> = _operationState.asStateFlow()

    fun createInvoice(invoice: Invoice) {
        if (_operationState.value is Resource.Loading) return
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = repository.createInvoice(invoice)
            if (result.isSuccess) {
                logCurrentUserActivity(
                    action = "Created Invoice",
                    details = "${invoice.treatmentName} for ${invoice.patientName} (${ValidationUtils.formatCurrency(invoice.total)})"
                )
                _operationState.value = Resource.Success(Unit, "Invoice created successfully.")
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to create invoice")
            }
        }
    }

    fun recordPayment(payment: Payment) {
        if (_operationState.value is Resource.Loading) return
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val invoiceBefore = invoices.value.find { it.id == payment.billingId }
            val result = repository.recordPayment(payment)
            if (result.isSuccess) {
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
                    details = "${ValidationUtils.formatCurrency(payment.paymentAmount)} (${payment.paymentMethod}) for ${payment.patientName}"
                )

                // Send patient Email confirmation if enabled in settings
                val patient = patientRepository.getPatientById(payment.patientId).firstOrNull()
                if (patient != null && invoiceBefore != null) {
                    val emailEnabled = userPreferencesRepository.emailNotificationsFlow.first()

                    val updatedTotalPaid = (invoiceBefore.amountPaid + payment.paymentAmount).coerceAtMost(invoiceBefore.total)
                    val remainingBalance = (invoiceBefore.total - updatedTotalPaid).coerceAtLeast(0.0)
                    val formattedAmount = String.format(Locale.getDefault(), "%,.2f", payment.paymentAmount)
                    val formattedTotalPaid = String.format(Locale.getDefault(), "%,.2f", updatedTotalPaid)
                    val formattedBalance = String.format(Locale.getDefault(), "%,.2f", remainingBalance)

                    if (emailEnabled && patient.email.isNotBlank()) {
                        emailRepository.sendPaymentEmail(
                            recipientEmail = patient.email,
                            patientName = patient.fullName,
                            treatmentName = payment.treatmentName,
                            paymentAmount = formattedAmount,
                            totalPaid = formattedTotalPaid,
                            remainingBalance = formattedBalance,
                            paymentMethod = payment.paymentMethod,
                            date = "${payment.paymentDate} ${payment.paymentTime}"
                        )
                    }
                }

                _operationState.value = Resource.Success(Unit, "Payment recorded successfully.")
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to record payment")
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
