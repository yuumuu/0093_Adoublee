package com.example.adoublee.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.adoublee.BuildConfig
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.ServerEndpointManager
import com.example.adoublee.data.repository.AuthRepository
import com.example.adoublee.data.storage.AppPreferencesStore
import com.example.adoublee.data.storage.ServerMode
import com.example.adoublee.data.storage.SessionManager
import com.example.adoublee.data.storage.SessionState
import com.example.adoublee.data.storage.UserSession
import com.example.adoublee.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository,
    sessionManager: SessionManager,
    private val appPreferences: AppPreferencesStore? = null,
    private val serverEndpointManager: ServerEndpointManager? = null
) : ViewModel() {

    val sessionState: StateFlow<SessionState> = sessionManager.sessionState

    val serverMode: StateFlow<ServerMode> = (appPreferences?.serverMode ?: flowOf(ServerMode.AUTO))
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ServerMode.AUTO
        )

    val activeBaseUrl: StateFlow<String> = serverEndpointManager?.activeBaseUrl
        ?: MutableStateFlow(BuildConfig.CLOUD_BASE_URL).asStateFlow()

    val isLocalServer: StateFlow<Boolean> = serverEndpointManager?.isLocalActive
        ?: MutableStateFlow(false).asStateFlow()

    private val _authActionState = MutableStateFlow<UiState<UserSession>?>(null)
    val authActionState: StateFlow<UiState<UserSession>?> = _authActionState.asStateFlow()

    init {
        restoreSession()
    }

    fun restoreSession() {
        viewModelScope.launch {
            val mode = appPreferences?.serverMode?.first() ?: ServerMode.AUTO
            serverEndpointManager?.resolve(mode)
            authRepository.restoreSession()
        }
    }

    fun setServerMode(mode: ServerMode) {
        viewModelScope.launch {
            appPreferences?.setServerMode(mode)
            serverEndpointManager?.resolve(mode)
            clearError()
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authActionState.value = UiState.Loading
            when (val result = authRepository.login(email = email, password = password)) {
                is ApiResult.Success -> _authActionState.value = UiState.Success(result.data)
                is ApiResult.Error -> _authActionState.value = UiState.Error(result.message)
            }
        }
    }

    fun register(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String
    ) {
        viewModelScope.launch {
            _authActionState.value = UiState.Loading
            val result = authRepository.register(
                name = name,
                email = email,
                password = password,
                passwordConfirmation = passwordConfirmation
            )
            when (result) {
                is ApiResult.Success -> _authActionState.value = UiState.Success(result.data)
                is ApiResult.Error -> _authActionState.value = UiState.Error(result.message)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _authActionState.value = UiState.Loading
            authRepository.logout()
            _authActionState.value = null
        }
    }

    fun clearError() {
        if (_authActionState.value is UiState.Error) {
            _authActionState.value = null
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AuthViewModel(
                        authRepository = container.authRepository,
                        sessionManager = container.sessionManager,
                        appPreferences = container.appPreferences,
                        serverEndpointManager = container.serverEndpointManager
                    ) as T
                }
            }
        }
    }
}
