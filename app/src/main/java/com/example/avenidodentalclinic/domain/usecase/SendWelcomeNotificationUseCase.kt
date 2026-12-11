package com.example.avenidodentalclinic.domain.usecase

import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.domain.repository.ClinicRepository
import com.example.avenidodentalclinic.domain.repository.EmailRepository
import com.example.avenidodentalclinic.domain.repository.SmsRepository
import com.example.avenidodentalclinic.domain.repository.SmsStatus
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

class SendWelcomeNotificationUseCase @Inject constructor(
    private val smsRepository: SmsRepository,
    private val emailRepository: EmailRepository,
    private val clinicRepository: ClinicRepository
) {
    suspend operator fun invoke(patient: Patient): Result<SmsStatus> {
        val clinic = clinicRepository.getClinicProfile().firstOrNull() ?: com.example.avenidodentalclinic.domain.model.ClinicProfile()
        
        var smsResult: Result<SmsStatus> = Result.failure(Exception("No contact number provided"))

        // 1. Send SMS
        if (patient.contactNumber.isNotBlank()) {
            val smsMessage = "Welcome to ${clinic.name}, ${patient.fullName}! Thank you for choosing us. " +
                    "We look forward to taking care of your dental needs."
            
            smsResult = smsRepository.sendSms(patient.contactNumber, smsMessage)
        }

        // 2. Send Email (Still background, but we track SMS result for the UI requirement)
        if (patient.email.isNotBlank()) {
            emailRepository.sendWelcomeEmail(
                recipientEmail = patient.email,
                patientName = patient.fullName,
                clinicName = clinic.name,
                clinicAddress = clinic.address,
                clinicContact = clinic.contactNumber
            )
        }
        
        return smsResult
    }
}
