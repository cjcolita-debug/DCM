package com.example.avenidodentalclinic.ui.billing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.Invoice
import com.example.avenidodentalclinic.domain.model.Payment
import com.example.avenidodentalclinic.domain.repository.BillingRepository
import com.example.avenidodentalclinic.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BillingViewModel @Inject constructor(
    private val repository: BillingRepository
) : ViewModel() {

    val invoices: StateFlow<List<Invoice>> = repository.getAllInvoices()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _operationState = MutableStateFlow<Resource<Unit>>(Resource.Idle())
    val operationState: StateFlow<Resource<Unit>> = _operationState.asStateFlow()

    fun createInvoice(invoice: Invoice) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = repository.createInvoice(invoice)
            if (result.isSuccess) {
                _operationState.value = Resource.Success(Unit)
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to create invoice")
            }
        }
    }

    fun recordPayment(payment: Payment) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading()
            val result = repository.recordPayment(payment)
            if (result.isSuccess) {
                _operationState.value = Resource.Success(Unit)
            } else {
                _operationState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Failed to record payment")
            }
        }
    }

    fun resetOperationState() {
        _operationState.value = Resource.Idle()
    }
}
