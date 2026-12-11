package com.example.avenidodentalclinic.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.ClinicProfile
import com.example.avenidodentalclinic.domain.repository.ClinicRepository
import com.example.avenidodentalclinic.domain.repository.UserPreferencesRepository
import com.example.avenidodentalclinic.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val clinicRepository: ClinicRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _clinicProfile = MutableStateFlow<ClinicProfile>(ClinicProfile())
    val clinicProfile: StateFlow<ClinicProfile> = clinicRepository.getClinicProfile()
        .map { it ?: ClinicProfile() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ClinicProfile()
        )

    val smsEnabled: StateFlow<Boolean> = userPreferencesRepository.smsNotificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val emailEnabled: StateFlow<Boolean> = userPreferencesRepository.emailNotificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _updateResult = MutableSharedFlow<Resource<Unit>>()
    val updateResult = _updateResult.asSharedFlow()

    fun updateClinicProfile(name: String, address: String, contact: String) {
        viewModelScope.launch {
            _updateResult.emit(Resource.Loading())
            val profile = ClinicProfile(name, address, contact)
            val result = clinicRepository.updateClinicProfile(profile)
            if (result.isSuccess) {
                _updateResult.emit(Resource.Success(Unit))
            } else {
                _updateResult.emit(Resource.Error(result.exceptionOrNull()?.message ?: "Failed to update profile"))
            }
        }
    }

    fun toggleSmsNotifications(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.updateSmsNotifications(enabled)
        }
    }

    fun toggleEmailNotifications(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.updateEmailNotifications(enabled)
        }
    }
}
