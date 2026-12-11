package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.Invoice
import com.example.avenidodentalclinic.domain.model.Payment
import com.example.avenidodentalclinic.domain.model.PaymentStatus
import com.example.avenidodentalclinic.domain.model.TreatmentRecord
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.domain.repository.BillingRepository
import com.example.avenidodentalclinic.util.ValidationUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class BillingRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : BillingRepository {

    override fun getAllInvoices(): Flow<List<Invoice>> = callbackFlow {
        val listener = firestore.collection("invoices")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val invoices = snapshot?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(Invoice::class.java)?.copy(id = doc.id) }.getOrNull()
                }?.sortedByDescending { it.createdAt } ?: emptyList()
                trySend(invoices)
            }
        awaitClose { listener.remove() }
    }

    override fun getAllPayments(): Flow<List<Payment>> = callbackFlow {
        val listener = firestore.collection("payments")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val payments = snapshot?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(Payment::class.java)?.copy(id = doc.id) }.getOrNull()
                }?.sortedByDescending { it.createdAt } ?: emptyList()
                trySend(payments)
            }
        awaitClose { listener.remove() }
    }

    override fun getInvoicesByPatient(patientId: String): Flow<List<Invoice>> = callbackFlow {
        val listener = firestore.collection("invoices")
            .whereEqualTo("patientId", patientId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val invoices = snapshot?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(Invoice::class.java)?.copy(id = doc.id) }.getOrNull()
                }?.sortedByDescending { it.createdAt } ?: emptyList()
                trySend(invoices)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun createInvoice(invoice: Invoice, initialPayment: Payment?): Result<String> = try {
        val docRef = firestore.collection("invoices").document()
        val now = System.currentTimeMillis()
        val cleanAmount = ValidationUtils.roundToCents(invoice.amount.coerceAtLeast(0.0))
        val cleanDiscount = ValidationUtils.roundToCents(invoice.discount.coerceIn(0.0, cleanAmount))
        val cleanTotal = ValidationUtils.calculateNetTotal(cleanAmount, cleanDiscount)
        val cleanPaid = ValidationUtils.roundToCents(invoice.amountPaid.coerceIn(0.0, cleanTotal))
        val cleanBalance = ValidationUtils.calculateBalance(cleanTotal, cleanPaid)
        val computedStatus = ValidationUtils.determinePaymentStatus(cleanTotal, cleanPaid)

        val newInvoice = invoice.copy(
            id = docRef.id,
            amount = cleanAmount,
            discount = cleanDiscount,
            total = cleanTotal,
            amountPaid = cleanPaid,
            balance = cleanBalance,
            status = computedStatus,
            createdAt = now
        )

        firestore.runTransaction { transaction ->
            val patientRef = firestore.collection("patients").document(invoice.patientId)
            val patientSnap = transaction.get(patientRef)
            if (!patientSnap.exists()) {
                throw IllegalStateException("Patient record not found.")
            }

            transaction.set(docRef, newInvoice)

            if (cleanBalance > 0.0) {
                val currentBalance = patientSnap.getDouble("outstandingBalance") ?: 0.0
                val updatedBalance = ValidationUtils.roundToCents((currentBalance + cleanBalance).coerceAtLeast(0.0))
                transaction.update(patientRef, "outstandingBalance", updatedBalance)
            }

            if (initialPayment != null && cleanPaid > 0.0) {
                val paymentRef = if (initialPayment.id.isNotBlank()) {
                    firestore.collection("payments").document(initialPayment.id)
                } else {
                    firestore.collection("payments").document()
                }
                val savedPayment = initialPayment.copy(
                    id = paymentRef.id,
                    billingId = docRef.id,
                    paymentAmount = cleanPaid,
                    createdAt = now
                )
                transaction.set(paymentRef, savedPayment)
            }
        }.await()

        Result.success(docRef.id)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun createTreatmentRecordWithInvoice(
        record: TreatmentRecord,
        initialPayment: Payment?
    ): Result<String> = try {
        val now = System.currentTimeMillis()
        val trRef = firestore.collection("treatmentRecords").document()
        val invoiceRef = firestore.collection("invoices").document()

        val cleanOriginal = ValidationUtils.roundToCents(record.originalPrice.coerceAtLeast(0.0))
        val cleanDiscount = ValidationUtils.roundToCents(record.discount.coerceIn(0.0, cleanOriginal))
        val cleanTotal = ValidationUtils.calculateNetTotal(cleanOriginal, cleanDiscount)
        val cleanPaid = ValidationUtils.roundToCents(record.amountPaid.coerceIn(0.0, cleanTotal))
        val cleanBalance = ValidationUtils.calculateBalance(cleanTotal, cleanPaid)
        val invoiceStatus = ValidationUtils.determinePaymentStatus(cleanTotal, cleanPaid)
        val trDisplayStatus = ValidationUtils.toDisplayPaymentStatus(invoiceStatus)

        val savedRecord = record.copy(
            id = trRef.id,
            originalPrice = cleanOriginal,
            discount = cleanDiscount,
            cost = cleanTotal,
            amountPaid = cleanPaid,
            balance = cleanBalance,
            status = trDisplayStatus
        )

        val savedInvoice = Invoice(
            id = invoiceRef.id,
            patientId = record.patientId,
            patientName = record.patientName,
            treatmentId = record.treatmentId,
            treatmentName = record.treatmentName,
            amount = cleanOriginal,
            discount = cleanDiscount,
            total = cleanTotal,
            amountPaid = cleanPaid,
            balance = cleanBalance,
            status = invoiceStatus,
            date = record.date,
            treatmentRecordId = trRef.id,
            createdAt = now
        )

        firestore.runTransaction { transaction ->
            val patientRef = firestore.collection("patients").document(record.patientId)
            val patientSnap = transaction.get(patientRef)
            if (!patientSnap.exists()) {
                throw IllegalStateException("Patient record not found.")
            }

            transaction.set(trRef, savedRecord)
            transaction.set(invoiceRef, savedInvoice)

            if (cleanBalance > 0.0) {
                val currentBalance = patientSnap.getDouble("outstandingBalance") ?: 0.0
                val updatedBalance = ValidationUtils.roundToCents((currentBalance + cleanBalance).coerceAtLeast(0.0))
                transaction.update(patientRef, "outstandingBalance", updatedBalance)
            }

            if (initialPayment != null && cleanPaid > 0.0) {
                val paymentRef = firestore.collection("payments").document()
                val savedPayment = initialPayment.copy(
                    id = paymentRef.id,
                    billingId = invoiceRef.id,
                    paymentAmount = cleanPaid,
                    createdAt = now
                )
                transaction.set(paymentRef, savedPayment)
            }
        }.await()

        Result.success(trRef.id)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun recordPayment(payment: Payment): Result<Unit> = try {
        val cleanPaymentAmount = ValidationUtils.roundToCents(payment.paymentAmount)
        if (cleanPaymentAmount <= 0.0) {
            throw IllegalArgumentException("Payment amount must be greater than zero.")
        }

        val paymentRef = if (payment.id.isNotBlank()) {
            firestore.collection("payments").document(payment.id)
        } else {
            firestore.collection("payments").document()
        }
        val timestamp = System.currentTimeMillis()
        val newPayment = payment.copy(
            id = paymentRef.id,
            paymentAmount = cleanPaymentAmount,
            createdAt = timestamp
        )

        firestore.runTransaction { transaction ->
            // 1. READS FIRST: Check idempotency key to prevent duplicate payments
            val existingPaymentSnap = transaction.get(paymentRef)
            if (existingPaymentSnap.exists()) {
                throw IllegalStateException("This payment has already been recorded.")
            }

            val invoiceRef = firestore.collection("invoices").document(payment.billingId)
            val invoiceSnapshot = transaction.get(invoiceRef)
            if (!invoiceSnapshot.exists()) throw IllegalStateException("Invoice not found.")
            val invoice = invoiceSnapshot.toObject(Invoice::class.java)
                ?: throw IllegalStateException("Unable to read invoice data.")

            val currentInvoiceBalance = ValidationUtils.roundToCents(invoice.balance)
            if (invoice.status == PaymentStatus.PAID.name || currentInvoiceBalance <= 0.0) {
                throw IllegalStateException("This invoice is already fully paid.")
            }
            if (cleanPaymentAmount > currentInvoiceBalance + 0.009) {
                throw IllegalArgumentException("Payment amount cannot exceed remaining balance.")
            }

            val patientRef = firestore.collection("patients").document(payment.patientId)
            val patientSnapshot = transaction.get(patientRef)

            val trRef = if (invoice.treatmentRecordId.isNotEmpty()) {
                firestore.collection("treatmentRecords").document(invoice.treatmentRecordId)
            } else null
            val trSnapshot = trRef?.let { transaction.get(it) }

            // 2. Calculate New Totals with cent rounding
            val newAmountPaid = ValidationUtils.roundToCents(
                (invoice.amountPaid + cleanPaymentAmount).coerceAtMost(invoice.total)
            )
            val rawNewBalance = ValidationUtils.calculateBalance(invoice.total, newAmountPaid)
            val newStatus = when {
                rawNewBalance <= 0.009 -> PaymentStatus.PAID
                newAmountPaid > 0.0 -> PaymentStatus.PARTIALLY_PAID
                else -> PaymentStatus.UNPAID
            }
            val finalBalance = if (newStatus == PaymentStatus.PAID) 0.0 else rawNewBalance

            // 3. WRITES: Update Invoice
            transaction.update(
                invoiceRef,
                mapOf(
                    "amountPaid" to newAmountPaid,
                    "balance" to finalBalance,
                    "status" to newStatus.name
                )
            )

            // 4. Update Treatment Record (Optional Link)
            if (trRef != null && trSnapshot?.exists() == true) {
                val trStatus = ValidationUtils.toDisplayPaymentStatus(newStatus.name)
                transaction.update(
                    trRef,
                    mapOf(
                        "amountPaid" to newAmountPaid,
                        "balance" to finalBalance,
                        "status" to trStatus
                    )
                )
            }

            // 5. Update Patient Balance (floored at 0, rounded to cents)
            if (patientSnapshot.exists()) {
                val currentPatientBalance = patientSnapshot.getDouble("outstandingBalance") ?: 0.0
                val updatedPatientBalance = ValidationUtils.roundToCents(
                    (currentPatientBalance - cleanPaymentAmount).coerceAtLeast(0.0)
                )
                transaction.update(patientRef, "outstandingBalance", updatedPatientBalance)
            }

            // 6. Save Payment Record
            transaction.set(paymentRef, newPayment)
        }.await()

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteUnpaidTreatmentRecordAndInvoice(treatmentRecordId: String): Result<Unit> = try {
        val uid = auth.currentUser?.uid ?: throw SecurityException("Authentication required.")
        val userDoc = firestore.collection("users").document(uid).get().await()
        val role = userDoc.getString("role")
        val isActive = userDoc.getBoolean("isActive") ?: false
        if (!isActive || (role != UserRole.ADMIN.name && role != UserRole.DENTIST.name)) {
            throw SecurityException("Only active administrators or dentists can delete treatment records.")
        }

        val matchingInvoices = firestore.collection("invoices")
            .whereEqualTo("treatmentRecordId", treatmentRecordId)
            .get()
            .await()

        // Verify no payment history exists for any linked invoice before deleting
        for (invoiceDoc in matchingInvoices.documents) {
            val invoice = invoiceDoc.toObject(Invoice::class.java)
            if ((invoice?.amountPaid ?: 0.0) > 0.0) {
                throw IllegalStateException("Cannot delete a treatment record that already has recorded payments.")
            }
            val linkedPayments = firestore.collection("payments")
                .whereEqualTo("billingId", invoiceDoc.id)
                .limit(1)
                .get()
                .await()
            if (!linkedPayments.isEmpty) {
                throw IllegalStateException("Cannot delete a treatment record with payment history.")
            }
        }

        val trRef = firestore.collection("treatmentRecords").document(treatmentRecordId)
        val invoiceRefs = matchingInvoices.documents.map { it.reference }

        firestore.runTransaction { transaction ->
            val trSnap = transaction.get(trRef)
            val trObj = trSnap.toObject(TreatmentRecord::class.java)
            if ((trObj?.amountPaid ?: 0.0) > 0.0) {
                throw IllegalStateException("Cannot delete a treatment record that already has recorded payments.")
            }

            val loadedInvoices = invoiceRefs.mapNotNull { ref ->
                val snap = transaction.get(ref)
                snap.toObject(Invoice::class.java)?.let { ref to it }
            }

            // Validate again inside transaction
            if (loadedInvoices.any { it.second.amountPaid > 0.0 }) {
                throw IllegalStateException("Cannot delete a treatment record that already has recorded payments.")
            }

            val patientId = trObj?.patientId?.ifBlank { null }
                ?: loadedInvoices.firstOrNull()?.second?.patientId
            val totalBalanceToDeduct = ValidationUtils.roundToCents(
                loadedInvoices.sumOf { it.second.balance }
            )

            val patientRef = patientId?.let { firestore.collection("patients").document(it) }
            val patientSnap = patientRef?.let { transaction.get(it) }

            // Perform writes
            if (patientRef != null && patientSnap?.exists() == true && totalBalanceToDeduct > 0.0) {
                val currentBalance = patientSnap.getDouble("outstandingBalance") ?: 0.0
                val updatedBalance = ValidationUtils.roundToCents(
                    (currentBalance - totalBalanceToDeduct).coerceAtLeast(0.0)
                )
                transaction.update(patientRef, "outstandingBalance", updatedBalance)
            }

            loadedInvoices.forEach { (ref, _) ->
                transaction.delete(ref)
            }

            if (trSnap.exists()) {
                transaction.delete(trRef)
            }
        }.await()

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun getPaymentHistory(patientId: String): Flow<List<Payment>> = callbackFlow {
        val query = firestore.collection("payments")
            .whereEqualTo("patientId", patientId)

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }

            val payments = snapshot?.documents?.mapNotNull { doc ->
                runCatching { doc.toObject(Payment::class.java)?.copy(id = doc.id) }.getOrNull()
            }?.sortedByDescending { it.createdAt } ?: emptyList()

            trySend(payments)
        }
        awaitClose { listener.remove() }
    }
}
