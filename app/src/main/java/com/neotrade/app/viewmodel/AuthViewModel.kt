package com.neotrade.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neotrade.app.data.api.AuthManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class AuthEvent {
    data class Success(val message: String) : AuthEvent()
    data class Error(val message: String) : AuthEvent()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authManager: AuthManager
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _events = MutableSharedFlow<AuthEvent>()
    val events: SharedFlow<AuthEvent> = _events.asSharedFlow()

    val isLoggedIn: Boolean get() = authManager.isLoggedIn
    val userName: String? get() = authManager.userName

    fun register(name: String, email: String, password: String, phone: String, onSuccess: () -> Unit) {
        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            viewModelScope.launch { _events.emit(AuthEvent.Error("All fields required")) }
            return
        }
        if (!email.contains("@")) {
            viewModelScope.launch { _events.emit(AuthEvent.Error("Invalid email")) }
            return
        }
        if (password.length < 6) {
            viewModelScope.launch { _events.emit(AuthEvent.Error("Password must be 6+ chars")) }
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            authManager.register(name, email, password, phone)
                .onSuccess {
                    _events.emit(AuthEvent.Success("Welcome ${it.name}!"))
                    onSuccess()
                }
                .onFailure { _events.emit(AuthEvent.Error(it.message ?: "Registration failed")) }
            _isLoading.value = false
        }
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        if (email.isBlank() || password.isBlank()) {
            viewModelScope.launch { _events.emit(AuthEvent.Error("Email and password required")) }
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            authManager.login(email, password)
                .onSuccess {
                    _events.emit(AuthEvent.Success("Welcome back ${it.name}!"))
                    onSuccess()
                }
                .onFailure { _events.emit(AuthEvent.Error(it.message ?: "Login failed")) }
            _isLoading.value = false
        }
    }

    fun logout() {
        authManager.logout()
    }
}