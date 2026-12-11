package com.example.avenidodentalclinic.di

import com.example.avenidodentalclinic.data.repository.AuthRepositoryImpl
import com.example.avenidodentalclinic.data.repository.BillingRepositoryImpl
import com.example.avenidodentalclinic.data.repository.ClinicRepositoryImpl
import com.example.avenidodentalclinic.data.repository.DentalChartRepositoryImpl
import com.example.avenidodentalclinic.data.repository.NotificationRepositoryImpl
import com.example.avenidodentalclinic.data.repository.PatientFileRepositoryImpl
import com.example.avenidodentalclinic.data.repository.PatientRepositoryImpl
import com.example.avenidodentalclinic.data.repository.SmsRepositoryImpl
import com.example.avenidodentalclinic.data.repository.StaffRepositoryImpl
import com.example.avenidodentalclinic.data.repository.TreatmentRecordRepositoryImpl
import com.example.avenidodentalclinic.data.repository.TreatmentRepositoryImpl
import com.example.avenidodentalclinic.data.repository.UserPreferencesRepositoryImpl
import com.example.avenidodentalclinic.domain.repository.*
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authRepositoryImpl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindPatientRepository(
        patientRepositoryImpl: PatientRepositoryImpl
    ): PatientRepository

    @Binds
    @Singleton
    abstract fun bindDentalChartRepository(
        dentalChartRepositoryImpl: DentalChartRepositoryImpl
    ): DentalChartRepository

    @Binds
    @Singleton
    abstract fun bindBillingRepository(
        billingRepositoryImpl: BillingRepositoryImpl
    ): BillingRepository

    @Binds
    @Singleton
    abstract fun bindTreatmentRepository(
        treatmentRepositoryImpl: TreatmentRepositoryImpl
    ): TreatmentRepository

    @Binds
    @Singleton
    abstract fun bindTreatmentRecordRepository(
        treatmentRecordRepositoryImpl: TreatmentRecordRepositoryImpl
    ): TreatmentRecordRepository

    @Binds
    @Singleton
    abstract fun bindPatientFileRepository(
        patientFileRepositoryImpl: PatientFileRepositoryImpl
    ): PatientFileRepository

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(
        userPreferencesRepositoryImpl: UserPreferencesRepositoryImpl
    ): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(
        notificationRepositoryImpl: NotificationRepositoryImpl
    ): NotificationRepository

    @Binds
    @Singleton
    abstract fun bindClinicRepository(
        clinicRepositoryImpl: ClinicRepositoryImpl
    ): ClinicRepository

    @Binds
    @Singleton
    abstract fun bindSmsRepository(
        smsRepositoryImpl: SmsRepositoryImpl
    ): SmsRepository

    @Binds
    @Singleton
    abstract fun bindStaffRepository(
        staffRepositoryImpl: StaffRepositoryImpl
    ): StaffRepository
}
