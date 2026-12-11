package com.example.avenidodentalclinic.domain.repository

import com.example.avenidodentalclinic.domain.model.Invoice
import com.example.avenidodentalclinic.domain.model.Payment
import kotlinx.coroutines.flow.Flow

interface BillingRepository {
    fun getAllInvoices(): Flow<List<Invoice>>
    fun getInvoicesByPatient(patientId: String): Flow<List<Invoice>>
    suspend fun createInvoice(invoice: Invoice): Result<Unit>
    suspend fun recordPayment(payment: Payment): Result<Unit>
    fun getPaymentHistory(patientId: String): Flow<List<Payment>>
}
