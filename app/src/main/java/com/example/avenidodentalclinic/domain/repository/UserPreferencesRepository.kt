package com.example.avenidodentalclinic.domain.repository

import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val darkModeFlow: Flow<Boolean>
    val emailNotificationsFlow: Flow<Boolean>
    val rememberedEmailFlow: Flow<String>

    suspend fun updateDarkMode(enabled: Boolean)
    suspend fun updateEmailNotifications(enabled: Boolean)
    suspend fun updateRememberedEmail(email: String)
}
