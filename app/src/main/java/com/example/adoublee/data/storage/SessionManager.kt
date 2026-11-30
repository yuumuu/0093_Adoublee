package com.example.adoublee.data.storage

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSession(
    val id: Long,
    val name: String,
    val email: String,
    val role: String = "user",
    val isActive: Boolean = true
)

sealed interface SessionState {
    data object Checking : SessionState
    data class Unauthenticated(val message: String? = null) : SessionState
    data class Authenticated(val user: UserSession) : SessionState
}

/** Penyimpan status sesi aktif agar UI dapat bereaksi saat login, logout, atau sesi kedaluwarsa. */
class SessionManager {
    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Checking)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    fun setAuthenticated(user: UserSession) {
        _sessionState.value = SessionState.Authenticated(user)
    }

    fun setUnauthenticated(message: String? = null) {
        _sessionState.value = SessionState.Unauthenticated(message)
    }

    fun onSessionExpired(message: String = DEFAULT_EXPIRED_MESSAGE) {
        _sessionState.value = SessionState.Unauthenticated(message)
    }

    companion object {
        const val DEFAULT_EXPIRED_MESSAGE = "Sesi Anda telah berakhir. Silakan masuk kembali."
    }
}
