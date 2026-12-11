package com.example.avenidodentalclinic.domain.repository

import com.example.avenidodentalclinic.domain.model.ClinicProfile
import kotlinx.coroutines.flow.Flow

interface ClinicRepository {
    fun getClinicProfile(): Flow<ClinicProfile?>
    suspend fun updateClinicProfile(profile: ClinicProfile): Result<Unit>
}
