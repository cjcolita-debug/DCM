package com.example.avenidodentalclinic.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.domain.repository.AuthRepository
import com.example.avenidodentalclinic.domain.repository.ClinicRepository
import com.example.avenidodentalclinic.domain.repository.UserPreferencesRepository
import com.example.avenidodentalclinic.util.Resource
import com.example.avenidodentalclinic.util.ValidationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository,
    private val clinicRepository: ClinicRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _authState = MutableStateFlow<Resource<Unit>>(Resource.Idle())
    val authState: StateFlow<Resource<Unit>> = _authState.asStateFlow()

    private val _resetPasswordState = MutableStateFlow<Resource<Unit>>(Resource.Idle())
    val resetPasswordState: StateFlow<Resource<Unit>> = _resetPasswordState.asStateFlow()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _isAuthResolved = MutableStateFlow(false)
    val isAuthResolved: StateFlow<Boolean> = _isAuthResolved.asStateFlow()

    val clinicName: StateFlow<String> = clinicRepository.getClinicProfile()
        .map { it?.name?.ifBlank { "Avenido Dental Clinic" } ?: "Avenido Dental Clinic" }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "Avenido Dental Clinic"
        )

    val rememberedEmail: StateFlow<String> = userPreferencesRepository.rememberedEmailFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ""
        )

    init {
        viewModelScope.launch {
            repository.currentUser
                .catch {
                    _currentUser.value = null
                    _isAuthResolved.value = true
                }
                .collect { user ->
                    _currentUser.value = user
                    _isAuthResolved.value = true
                }
        }
    }

    fun login(email: String, password: String, rememberMe: Boolean = false) {
        val cleanEmail = email.trim()
        if (!ValidationUtils.isValidEmail(cleanEmail)) {
            _authState.value = Resource.Error("Please enter a valid email address.")
            return
        }
        if (password.isBlank()) {
            _authState.value = Resource.Error("Please enter your password.")
            return
        }

        viewModelScope.launch {
            _authState.value = Resource.Loading()
            val result = repository.login(cleanEmail, password)
            if (result.isSuccess) {
                userPreferencesRepository.updateRememberedEmail(if (rememberMe) cleanEmail else "")
                _authState.value = Resource.Success(Unit)
            } else {
                _authState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Login failed")
            }
        }
    }

    fun register(name: String, email: String, password: String, role: UserRole) {
        if (!com.example.avenidodentalclinic.domain.model.RolePermissions.canSelfRegisterAs(role)) {
            _authState.value = Resource.Error("Administrator accounts cannot be self-registered.")
            return
        }
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        if (cleanName.isBlank()) {
            _authState.value = Resource.Error("Please enter your full name.")
            return
        }
        if (!ValidationUtils.isValidEmail(cleanEmail)) {
            _authState.value = Resource.Error("Please enter a valid email address.")
            return
        }
        if (!ValidationUtils.isValidPassword(password)) {
            _authState.value = Resource.Error("Password must be at least 6 characters.")
            return
        }

        viewModelScope.launch {
            _authState.value = Resource.Loading()
            val result = repository.register(cleanName, cleanEmail, password, role)
            if (result.isSuccess) {
                _authState.value = Resource.Success(Unit)
            } else {
                _authState.value = Resource.Error(result.exceptionOrNull()?.message ?: "Registration failed")
            }
        }
    }

    fun sendPasswordResetEmail(email: String) {
        val cleanEmail = email.trim()
        if (!ValidationUtils.isValidEmail(cleanEmail)) {
            _resetPasswordState.value = Resource.Error("Please enter a valid email address.")
            return
        }
        viewModelScope.launch {
            _resetPasswordState.value = Resource.Loading()
            val result = repository.sendPasswordResetEmail(cleanEmail)
            if (result.isSuccess) {
                _resetPasswordState.value = Resource.Success(
                    Unit,
                    "Password reset instructions sent to $cleanEmail."
                )
            } else {
                _resetPasswordState.value = Resource.Error(
                    result.exceptionOrNull()?.message ?: "Failed to send reset email."
                )
            }
        }
    }

    fun resetAuthState() {
        _authState.value = Resource.Idle()
    }

    fun resetPasswordResetState() {
        _resetPasswordState.value = Resource.Idle()
    }

    fun logout() {
        viewModelScope.launch {
            _authState.value = Resource.Idle()
            repository.logout()
        }
    }
}
