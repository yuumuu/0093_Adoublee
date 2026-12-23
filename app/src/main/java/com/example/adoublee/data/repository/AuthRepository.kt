package com.example.adoublee.data.repository

import com.example.adoublee.data.api.ApiClient
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.AuthApi
import com.example.adoublee.data.api.safeApiCall
import com.example.adoublee.data.api.safeVoidApiCall
import com.example.adoublee.data.dto.ChangePasswordRequestDto
import com.example.adoublee.data.dto.DeleteAccountRequestDto
import com.example.adoublee.data.dto.LoginRequestDto
import com.example.adoublee.data.dto.RegisterRequestDto
import com.example.adoublee.data.dto.UpdateProfileRequestDto
import com.example.adoublee.data.storage.SessionManager
import com.example.adoublee.data.storage.TokenStore
import com.example.adoublee.data.storage.UserSession
import kotlinx.serialization.json.Json

interface AuthRepository {
    suspend fun login(email: String, password: String): ApiResult<UserSession>
    suspend fun register(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String
    ): ApiResult<UserSession>

    suspend fun restoreSession(): ApiResult<UserSession?>
    suspend fun logout(): ApiResult<Unit>
    suspend fun updateProfile(name: String): ApiResult<UserSession>
    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): ApiResult<Unit>

    suspend fun deleteAccount(password: String): ApiResult<Unit>
}

class DefaultAuthRepository(
    private val authApi: AuthApi,
    private val tokenStore: TokenStore,
    private val sessionManager: SessionManager,
    private val json: Json = ApiClient.defaultJson
) : AuthRepository {

    override suspend fun login(email: String, password: String): ApiResult<UserSession> {
        val tokenResult = safeApiCall(json) {
            authApi.login(LoginRequestDto(email = email, password = password))
        }
        val tokens = when (tokenResult) {
            is ApiResult.Success -> tokenResult.data
            is ApiResult.Error -> return tokenResult
        }

        tokenStore.saveTokens(
            accessToken = tokens.accessToken,
            refreshToken = tokens.refreshToken
        )

        val meResult = safeApiCall(json) { authApi.getMe().data.toUserSession() }
        return when (meResult) {
            is ApiResult.Success -> {
                sessionManager.setAuthenticated(meResult.data)
                meResult
            }
            is ApiResult.Error -> {
                tokenStore.clearTokens()
                meResult
            }
        }
    }

    override suspend fun register(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String
    ): ApiResult<UserSession> {
        val registerResult = safeApiCall(json) {
            authApi.register(
                RegisterRequestDto(
                    name = name,
                    email = email,
                    password = password,
                    passwordConfirmation = passwordConfirmation
                )
            )
        }

        return when (registerResult) {
            is ApiResult.Success -> {
                val payload = registerResult.data
                tokenStore.saveTokens(
                    accessToken = payload.accessToken,
                    refreshToken = payload.refreshToken
                )
                val user = payload.user.toUserSession()
                sessionManager.setAuthenticated(user)
                ApiResult.Success(user)
            }
            is ApiResult.Error -> registerResult
        }
    }

    override suspend fun restoreSession(): ApiResult<UserSession?> {
        val accessToken = tokenStore.getAccessToken()
        val refreshToken = tokenStore.getRefreshToken()
        if (accessToken.isNullOrBlank() && refreshToken.isNullOrBlank()) {
            sessionManager.setUnauthenticated()
            return ApiResult.Success(null)
        }

        val meResult = safeApiCall(json) { authApi.getMe().data.toUserSession() }
        return when (meResult) {
            is ApiResult.Success -> {
                sessionManager.setAuthenticated(meResult.data)
                ApiResult.Success(meResult.data)
            }
            is ApiResult.Error -> {
                if (meResult.httpStatus == 401) {
                    tokenStore.clearTokens()
                    sessionManager.setUnauthenticated()
                    ApiResult.Success(null)
                } else {
                    sessionManager.setUnauthenticated(meResult.message)
                    meResult
                }
            }
        }
    }

    override suspend fun logout(): ApiResult<Unit> {
        // Tetap hapus token lokal meskipun request logout ke server gagal (mis. offline).
        runCatching { authApi.logout() }
        tokenStore.clearTokens()
        sessionManager.setUnauthenticated()
        return ApiResult.Success(Unit)
    }

    override suspend fun updateProfile(name: String): ApiResult<UserSession> {
        val result = safeApiCall(json) {
            authApi.updateMe(UpdateProfileRequestDto(name = name.trim())).data.toUserSession()
        }
        if (result is ApiResult.Success) {
            sessionManager.setAuthenticated(result.data)
        }
        return result
    }

    override suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): ApiResult<Unit> {
        val currentRefreshToken = tokenStore.getRefreshToken()
        return safeVoidApiCall(json) {
            authApi.changePassword(
                ChangePasswordRequestDto(
                    currentPassword = currentPassword,
                    password = newPassword,
                    passwordConfirmation = confirmPassword,
                    currentRefreshToken = currentRefreshToken
                )
            )
        }
    }

    override suspend fun deleteAccount(password: String): ApiResult<Unit> {
        val result = safeVoidApiCall(json) {
            authApi.deleteAccount(DeleteAccountRequestDto(password = password))
        }
        if (result is ApiResult.Success) {
            tokenStore.clearTokens()
            sessionManager.setUnauthenticated()
        }
        return result
    }
}
