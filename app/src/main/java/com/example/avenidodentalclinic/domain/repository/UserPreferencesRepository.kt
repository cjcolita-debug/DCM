package com.example.avenidodentalclinic.domain.repository

import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val darkModeFlow: Flow<Boolean>
    val smsNotificationsFlow: Flow<Boolean>
    val emailNotificationsFlow: Flow<Boolean>
    
    suspend fun updateDarkMode(enabled: Boolean)
    suspend fun updateSmsNotifications(enabled: Boolean)
    suspend fun updateEmailNotifications(enabled: Boolean)
}
