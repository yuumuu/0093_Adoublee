package com.example.adoublee.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.repository.AuthRepository
import com.example.adoublee.data.storage.AppPreferencesStore
import com.example.adoublee.data.storage.SessionManager
import com.example.adoublee.data.storage.SessionState
import com.example.adoublee.data.storage.ThemeMode
import com.example.adoublee.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ProfileSuccessType {
    NAME_UPDATED,
    PASSWORD_UPDATED,
    ACCOUNT_DELETED
}

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val appPreferences: AppPreferencesStore,
    sessionManager: SessionManager
) : ViewModel() {

    val sessionState: StateFlow<SessionState> = sessionManager.sessionState

    val themeMode: StateFlow<ThemeMode> = appPreferences.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ThemeMode.SYSTEM
    )

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successEvent = MutableStateFlow<ProfileSuccessType?>(null)
    val successEvent: StateFlow<ProfileSuccessType?> = _successEvent.asStateFlow()

    fun updateName(name: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            when (val result = authRepository.updateProfile(name)) {
                is ApiResult.Success -> _successEvent.value = ProfileSuccessType.NAME_UPDATED
                is ApiResult.Error -> _errorMessage.value = result.message
            }
            _isLoading.value = false
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            when (val result = authRepository.changePassword(currentPassword, newPassword, confirmPassword)) {
                is ApiResult.Success -> _successEvent.value = ProfileSuccessType.PASSWORD_UPDATED
                is ApiResult.Error -> _errorMessage.value = result.message
            }
            _isLoading.value = false
        }
    }

    fun deleteAccount(password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            when (val result = authRepository.deleteAccount(password)) {
                is ApiResult.Success -> _successEvent.value = ProfileSuccessType.ACCOUNT_DELETED
                is ApiResult.Error -> _errorMessage.value = result.message
            }
            _isLoading.value = false
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            appPreferences.setThemeMode(mode)
        }
    }

    fun logout() {
        viewModelScope.launch {
            _isLoading.value = true
            authRepository.logout()
            _isLoading.value = false
        }
    }

    fun clearFeedback() {
        _errorMessage.value = null
        _successEvent.value = null
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ProfileViewModel(
                        authRepository = container.authRepository,
                        appPreferences = container.appPreferences,
                        sessionManager = container.sessionManager
                    ) as T
                }
            }
        }
    }
}
