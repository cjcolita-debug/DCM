package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.Invoice
import com.example.avenidodentalclinic.domain.model.Payment
import com.example.avenidodentalclinic.domain.model.PaymentStatus
import com.example.avenidodentalclinic.domain.repository.BillingRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class BillingRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : BillingRepository {

    override fun getAllInvoices(): Flow<List<Invoice>> = callbackFlow {
        val listener = firestore.collection("invoices")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val invoices = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Invoice::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(invoices)
            }
        awaitClose { listener.remove() }
    }

    override fun getInvoicesByPatient(patientId: String): Flow<List<Invoice>> = callbackFlow {
        val listener = firestore.collection("invoices")
            .whereEqualTo("patientId", patientId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val invoices = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Invoice::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(invoices)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun createInvoice(invoice: Invoice): Result<Unit> = try {
        val docRef = firestore.collection("invoices").document()
        val newInvoice = invoice.copy(id = docRef.id, createdAt = System.currentTimeMillis())
        
        firestore.runTransaction { transaction ->
            transaction.set(docRef, newInvoice)
            // Update patient's outstanding balance
            val patientRef = firestore.collection("patients").document(invoice.patientId)
            transaction.update(patientRef, "outstandingBalance", FieldValue.increment(invoice.balance))
        }.await()
        
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun recordPayment(payment: Payment): Result<Unit> = try {
        val paymentRef = firestore.collection("payments").document()
        val timestamp = System.currentTimeMillis()
        val newPayment = payment.copy(id = paymentRef.id, createdAt = timestamp)
        
        firestore.runTransaction { transaction ->
            // 1. Get and Validate all required documents (READS FIRST)
            val invoiceRef = firestore.collection("invoices").document(payment.billingId)
            val invoiceSnapshot = transaction.get(invoiceRef)
            if (!invoiceSnapshot.exists()) throw Exception("Invoice ${payment.billingId} not found")
            val invoice = invoiceSnapshot.toObject(Invoice::class.java)!!

            val patientRef = firestore.collection("patients").document(payment.patientId)
            val patientSnapshot = transaction.get(patientRef)

            // 2. Calculate New Totals
            val newAmountPaid = invoice.amountPaid + payment.paymentAmount
            val newBalance = (invoice.total - newAmountPaid).coerceAtLeast(0.0)
            val newStatus = when {
                newBalance <= 0.0 -> PaymentStatus.PAID
                newAmountPaid > 0.0 -> PaymentStatus.PARTIALLY_PAID
                else -> PaymentStatus.UNPAID
            }
            
            // 3. Update Invoice (WRITES)
            transaction.update(invoiceRef, mapOf(
                "amountPaid" to newAmountPaid,
                "balance" to newBalance,
                "status" to newStatus.name
            ))

            // 4. Update Treatment Record (Optional Link)
            if (invoice.treatmentRecordId.isNotEmpty()) {
                val trRef = firestore.collection("treatmentRecords").document(invoice.treatmentRecordId)
                val trStatus = when(newStatus) {
                    PaymentStatus.PAID -> "Paid"
                    PaymentStatus.PARTIALLY_PAID -> "Partially Paid"
                    PaymentStatus.UNPAID -> "Unpaid"
                }
                transaction.update(trRef, mapOf(
                    "amountPaid" to newAmountPaid,
                    "balance" to newBalance,
                    "status" to trStatus
                ))
            }
            
            // 5. Update Patient Balance
            if (patientSnapshot.exists()) {
                val currentPatientBalance = patientSnapshot.getDouble("outstandingBalance") ?: 0.0
                transaction.update(patientRef, "outstandingBalance", currentPatientBalance - payment.paymentAmount)
            }
            
            // 6. Save Payment Record
            transaction.set(paymentRef, newPayment)
        }.await()
        
        Result.success(Unit)
    } catch (e: Exception) {
        android.util.Log.e("BillingRepo", "Payment Failed: ${e.message}", e)
        Result.failure(e)
    }

    override fun getPaymentHistory(patientId: String): Flow<List<Payment>> = callbackFlow {
        // Use a simple query first to avoid index issues initially
        val query = firestore.collection("payments")
            .whereEqualTo("patientId", patientId)
            
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                android.util.Log.e("BillingRepo", "History Fetch Error", error)
                trySend(emptyList())
                return@addSnapshotListener
            }
            
            val payments = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(Payment::class.java)?.copy(id = doc.id)
            }?.sortedByDescending { it.createdAt } ?: emptyList()
            
            trySend(payments)
        }
        awaitClose { listener.remove() }
    }
}
