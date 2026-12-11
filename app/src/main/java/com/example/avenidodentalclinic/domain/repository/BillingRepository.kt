package com.example.avenidodentalclinic.domain.repository

import com.example.avenidodentalclinic.domain.model.Invoice
import com.example.avenidodentalclinic.domain.model.Payment
import com.example.avenidodentalclinic.domain.model.TreatmentRecord
import kotlinx.coroutines.flow.Flow

interface BillingRepository {
    fun getAllInvoices(): Flow<List<Invoice>>
    fun getAllPayments(): Flow<List<Payment>>
    fun getInvoicesByPatient(patientId: String): Flow<List<Invoice>>
    suspend fun createInvoice(invoice: Invoice, initialPayment: Payment? = null): Result<String>
    suspend fun createTreatmentRecordWithInvoice(
        record: TreatmentRecord,
        initialPayment: Payment? = null
    ): Result<String>
    suspend fun recordPayment(payment: Payment): Result<Unit>
    suspend fun deleteUnpaidTreatmentRecordAndInvoice(treatmentRecordId: String): Result<Unit>
    fun getPaymentHistory(patientId: String): Flow<List<Payment>>
}
