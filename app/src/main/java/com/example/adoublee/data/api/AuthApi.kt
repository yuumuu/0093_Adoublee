package com.example.adoublee.data.api

import com.example.adoublee.data.dto.ChangePasswordRequestDto
import com.example.adoublee.data.dto.DataEnvelope
import com.example.adoublee.data.dto.DeleteAccountRequestDto
import com.example.adoublee.data.dto.LoginRequestDto
import com.example.adoublee.data.dto.RefreshRequestDto
import com.example.adoublee.data.dto.RegisterRequestDto
import com.example.adoublee.data.dto.RegisterResponseDto
import com.example.adoublee.data.dto.TokenResponseDto
import com.example.adoublee.data.dto.UpdateProfileRequestDto
import com.example.adoublee.data.dto.UserDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST

interface AuthApi {
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequestDto): RegisterResponseDto

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): TokenResponseDto

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequestDto): TokenResponseDto

    @POST("auth/logout")
    suspend fun logout(): Response<Unit>

    @GET("me")
    suspend fun getMe(): DataEnvelope<UserDto>

    @PATCH("me")
    suspend fun updateMe(@Body body: UpdateProfileRequestDto): DataEnvelope<UserDto>

    @POST("me/password")
    suspend fun changePassword(@Body body: ChangePasswordRequestDto): Response<Unit>

    @HTTP(method = "DELETE", path = "me", hasBody = true)
    suspend fun deleteAccount(@Body body: DeleteAccountRequestDto): Response<Unit>
}
