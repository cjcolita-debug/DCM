package com.example.avenidodentalclinic.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.domain.repository.AuthRepository
import com.example.avenidodentalclinic.domain.repository.ClinicRepository
import com.example.avenidodentalclinic.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository,
    private val clinicRepository: ClinicRepository
) : ViewModel() {

    private val _authState = MutableStateFlow<Resource<Unit>>(Resource.Idle())
    val authState: StateFlow<Resource<Unit>> = _authState.asStateFlow()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    val clinicName: StateFlow<String> = clinicRepository.getClinicProfile()
        .map { it?.name ?: "Avenido Dental Clinic" }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "Avenido Dental Clinic"
        )

    init {
        viewModelScope.launch {
            repository.currentUser
                .catch { _currentUser.value = null }
                .collect { user ->
                    _currentUser.value = user
                }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authState.value = Resource.Loading()
            val result = repository.login(email, password)
            if (result.isSuccess) {
                _authState.value = Resource.Success(Unit)
            } else {
                _authState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Login failed")
            }
        }
    }

    fun register(name: String, email: String, password: String, role: UserRole) {
        viewModelScope.launch {
            _authState.value = Resource.Loading()
            val result = repository.register(name, email, password, role)
            if (result.isSuccess) {
                _authState.value = Resource.Success(Unit)
            } else {
                _authState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Registration failed")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
        }
    }
}
