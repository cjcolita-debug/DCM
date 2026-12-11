package com.example.avenidodentalclinic.domain.model

import com.google.firebase.Timestamp

data class Notification(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val timestamp: Timestamp = Timestamp.now(),
    val read: Boolean = false,
    val type: NotificationType = NotificationType.GENERAL,
    val patientId: String? = null,
    val relatedId: String? = null // For paymentId, treatmentId, etc.
)

enum class NotificationType {
    PAYMENT_RECEIVED,
    NEW_PATIENT,
    OUTSTANDING_BALANCE,
    TREATMENT_UPDATE,
    PATIENT_NOTIFICATION,
    GENERAL
}
