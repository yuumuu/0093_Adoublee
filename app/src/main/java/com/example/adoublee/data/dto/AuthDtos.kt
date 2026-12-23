package com.example.adoublee.data.dto

import com.example.adoublee.data.storage.UserSession
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    val id: Long,
    val name: String,
    val email: String,
    val role: String = "user",
    @SerialName("is_active") val isActive: Boolean = true
) {
    fun toUserSession(): UserSession = UserSession(
        id = id,
        name = name,
        email = email,
        role = role,
        isActive = isActive
    )
}

@Serializable
data class RegisterRequestDto(
    val name: String,
    val email: String,
    val password: String,
    @SerialName("password_confirmation") val passwordConfirmation: String
)

@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String
)

@Serializable
data class RefreshRequestDto(
    @SerialName("refresh_token") val refreshToken: String
)

@Serializable
data class TokenResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_in") val expiresIn: Int = 900,
    @SerialName("token_type") val tokenType: String = "Bearer"
)

@Serializable
data class RegisterResponseDto(
    val user: UserDto,
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_in") val expiresIn: Int = 900,
    @SerialName("token_type") val tokenType: String = "Bearer"
)

@Serializable
data class UpdateProfileRequestDto(
    val name: String
)

@Serializable
data class ChangePasswordRequestDto(
    @SerialName("current_password") val currentPassword: String,
    val password: String,
    @SerialName("password_confirmation") val passwordConfirmation: String,
    @SerialName("current_refresh_token") val currentRefreshToken: String? = null
)

@Serializable
data class DeleteAccountRequestDto(
    val password: String
)
