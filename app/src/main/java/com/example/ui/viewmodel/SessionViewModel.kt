package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountStatus
import com.example.data.local.MihogoDatabase
import com.example.data.local.StaffRole
import com.example.data.local.UserRole
import com.example.data.repository.ActiveUserSession
import com.example.data.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SessionUiState {
    data object SplashLoading : SessionUiState
    data object Unauthenticated : SessionUiState
    data class Customer(val session: ActiveUserSession) : SessionUiState
    data class PendingOrBlockedStaff(val session: ActiveUserSession) : SessionUiState
    data class StaffWorkspace(val session: ActiveUserSession) : SessionUiState
    data class Admin(val session: ActiveUserSession) : SessionUiState
}

class SessionViewModel(
    private val db: MihogoDatabase,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _splashReady = MutableStateFlow(false)
    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    init {
        viewModelScope.launch {
            MihogoDatabase.seedIfNeeded(db)
            delay(900)
            _splashReady.value = true
        }
    }

    val sessionState: StateFlow<SessionUiState> = combine(
        _splashReady,
        authRepository.activeSessionFlow
    ) { ready, session ->
        if (!ready) return@combine SessionUiState.SplashLoading
        if (session == null) return@combine SessionUiState.Unauthenticated

        when (session.user.role) {
            UserRole.CUSTOMER -> SessionUiState.Customer(session)
            UserRole.ADMIN -> {
                if (session.user.accountStatus == AccountStatus.ACTIVE) {
                    SessionUiState.Admin(session)
                } else {
                    SessionUiState.Unauthenticated
                }
            }
            UserRole.STAFF -> {
                if (session.user.accountStatus == AccountStatus.ACTIVE) {
                    SessionUiState.StaffWorkspace(session)
                } else {
                    SessionUiState.PendingOrBlockedStaff(session)
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SessionUiState.SplashLoading
    )

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showMessage(msg: String) {
        _feedbackMessage.value = msg
    }

    fun login(phone: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = authRepository.login(phone, password)
            _isBusy.value = false
            res.onFailure { _feedbackMessage.value = it.message ?: "Login failed" }
        }
    }

    fun registerCustomer(
        fullName: String,
        phone: String,
        address: String,
        directions: String,
        password: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = authRepository.registerCustomer(fullName, phone, address, directions, password)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Welcome to Mihogo Point, ${it.user.fullName}!"
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Registration failed"
            }
        }
    }

    fun registerStaff(
        fullName: String,
        phone: String,
        staffRole: StaffRole,
        password: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = authRepository.registerStaff(fullName, phone, staffRole, password)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Staff application submitted. Awaiting approval from Payar."
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Staff registration failed"
            }
        }
    }

    fun changePassword(userId: Long, currentPassword: String, newPassword: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = authRepository.changePassword(userId, currentPassword, newPassword)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Password updated securely."
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Unable to update password"
            }
        }
    }

    fun updateProfileName(userId: Long, fullName: String) {
        viewModelScope.launch {
            val res = authRepository.updateProfileName(userId, fullName)
            res.onSuccess {
                _feedbackMessage.value = "Profile updated."
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Failed to update profile"
            }
        }
    }

    fun logout(userId: Long?) {
        viewModelScope.launch {
            authRepository.logout(userId)
        }
    }

    class Factory(
        private val db: MihogoDatabase,
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SessionViewModel(db, authRepository) as T
        }
    }
}
