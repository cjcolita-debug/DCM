package com.example.avenidodentalclinic.domain.usecase

import com.example.avenidodentalclinic.domain.model.ClinicProfile
import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.domain.repository.ClinicRepository
import com.example.avenidodentalclinic.domain.repository.EmailRepository
import com.example.avenidodentalclinic.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

enum class WelcomeDeliveryOutcome {
    EMAIL_SENT,
    EMAIL_DISABLED,
    NO_EMAIL,
    EMAIL_FAILED
}

class SendWelcomeNotificationUseCase @Inject constructor(
    private val emailRepository: EmailRepository,
    private val clinicRepository: ClinicRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) {
    suspend operator fun invoke(patient: Patient): WelcomeDeliveryOutcome {
        val emailEnabled = userPreferencesRepository.emailNotificationsFlow.first()
        if (!emailEnabled) {
            return WelcomeDeliveryOutcome.EMAIL_DISABLED
        }
        if (patient.email.isBlank()) {
            return WelcomeDeliveryOutcome.NO_EMAIL
        }

        val clinic = clinicRepository.getClinicProfile().firstOrNull() ?: ClinicProfile()
        val emailResult = emailRepository.sendWelcomeEmail(
            recipientEmail = patient.email,
            patientName = patient.fullName,
            clinicName = clinic.name,
            clinicAddress = clinic.address,
            clinicContact = clinic.contactNumber
        )
        return if (emailResult.isSuccess) {
            WelcomeDeliveryOutcome.EMAIL_SENT
        } else {
            WelcomeDeliveryOutcome.EMAIL_FAILED
        }
    }
}
