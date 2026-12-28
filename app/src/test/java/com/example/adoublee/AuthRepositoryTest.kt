package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.AuthApi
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
import com.example.adoublee.data.repository.DefaultAuthRepository
import com.example.adoublee.data.storage.SessionManager
import com.example.adoublee.data.storage.SessionState
import com.example.adoublee.data.storage.TokenStore
import com.example.adoublee.data.storage.UserSession
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

private class InMemoryTokenStore(
    var access: String? = null,
    var refresh: String? = null
) : TokenStore {
    override suspend fun getAccessToken(): String? = access
    override suspend fun getRefreshToken(): String? = refresh
    override suspend fun saveTokens(accessToken: String, refreshToken: String) {
        access = accessToken
        refresh = refreshToken
    }

    override suspend fun clearTokens() {
        access = null
        refresh = null
    }
}

private class FakeAuthApi : AuthApi {
    var meResponse: () -> DataEnvelope<UserDto> = {
        DataEnvelope(UserDto(id = 1, name = "Budi", email = "budi@example.com"))
    }
    var logoutFailure: Throwable? = null
    var lastChangePasswordBody: ChangePasswordRequestDto? = null

    override suspend fun register(body: RegisterRequestDto): RegisterResponseDto {
        return RegisterResponseDto(
            user = UserDto(id = 2, name = body.name, email = body.email),
            accessToken = "reg-access",
            refreshToken = "reg-refresh"
        )
    }

    override suspend fun login(body: LoginRequestDto): TokenResponseDto {
        return TokenResponseDto(accessToken = "login-access", refreshToken = "login-refresh")
    }

    override suspend fun refresh(body: RefreshRequestDto): TokenResponseDto {
        return TokenResponseDto(accessToken = "new-access", refreshToken = "new-refresh")
    }

    override suspend fun logout(): Response<Unit> {
        logoutFailure?.let { throw it }
        return Response.success(Unit)
    }

    override suspend fun getMe(): DataEnvelope<UserDto> = meResponse()

    override suspend fun updateMe(body: UpdateProfileRequestDto): DataEnvelope<UserDto> {
        return DataEnvelope(UserDto(id = 1, name = body.name, email = "budi@example.com"))
    }

    override suspend fun changePassword(body: ChangePasswordRequestDto): Response<Unit> {
        lastChangePasswordBody = body
        return Response.success(Unit)
    }

    override suspend fun deleteAccount(body: DeleteAccountRequestDto): Response<Unit> {
        return Response.success(Unit)
    }
}

class AuthRepositoryTest {

    @Test
    fun login_savesTokensFetchesMeAndSetsAuthenticated() = runTest {
        val tokenStore = InMemoryTokenStore()
        val sessionManager = SessionManager()
        val repository = DefaultAuthRepository(FakeAuthApi(), tokenStore, sessionManager)

        val result = repository.login("budi@example.com", "password123")

        assertTrue(result is ApiResult.Success)
        assertEquals("login-access", tokenStore.access)
        assertEquals("login-refresh", tokenStore.refresh)
        val state = sessionManager.sessionState.value
        assertTrue(state is SessionState.Authenticated)
        assertEquals("Budi", (state as SessionState.Authenticated).user.name)
    }

    @Test
    fun register_savesTokensAndUserFromFlatResponse() = runTest {
        val tokenStore = InMemoryTokenStore()
        val sessionManager = SessionManager()
        val repository = DefaultAuthRepository(FakeAuthApi(), tokenStore, sessionManager)

        val result = repository.register("Siti", "siti@example.com", "password123", "password123")

        assertTrue(result is ApiResult.Success)
        assertEquals("reg-access", tokenStore.access)
        assertEquals("reg-refresh", tokenStore.refresh)
        val state = sessionManager.sessionState.value as SessionState.Authenticated
        assertEquals("Siti", state.user.name)
    }

    @Test
    fun restoreSession_withoutTokensSetsUnauthenticated() = runTest {
        val tokenStore = InMemoryTokenStore()
        val sessionManager = SessionManager()
        val repository = DefaultAuthRepository(FakeAuthApi(), tokenStore, sessionManager)

        val result = repository.restoreSession()

        assertTrue(result is ApiResult.Success)
        assertNull((result as ApiResult.Success).data)
        assertTrue(sessionManager.sessionState.value is SessionState.Unauthenticated)
    }

    @Test
    fun restoreSession_on401ClearsTokens() = runTest {
        val tokenStore = InMemoryTokenStore(access = "bad", refresh = "bad")
        val sessionManager = SessionManager()
        val api = FakeAuthApi().apply {
            meResponse = {
                val errorBody = """{"status":401,"detail":"Token tidak valid"}"""
                    .toResponseBody("application/problem+json".toMediaType())
                throw HttpException(Response.error<DataEnvelope<UserDto>>(401, errorBody))
            }
        }
        val repository = DefaultAuthRepository(api, tokenStore, sessionManager)

        val result = repository.restoreSession()

        assertTrue(result is ApiResult.Success)
        assertNull(tokenStore.access)
        assertNull(tokenStore.refresh)
        assertTrue(sessionManager.sessionState.value is SessionState.Unauthenticated)
    }

    @Test
    fun logout_clearsTokensEvenWhenServerFails() = runTest {
        val tokenStore = InMemoryTokenStore(access = "acc", refresh = "ref")
        val sessionManager = SessionManager()
        val api = FakeAuthApi().apply {
            logoutFailure = IOException("offline")
        }
        val repository = DefaultAuthRepository(api, tokenStore, sessionManager)

        val result = repository.logout()

        assertTrue(result is ApiResult.Success)
        assertNull(tokenStore.access)
        assertNull(tokenStore.refresh)
        assertTrue(sessionManager.sessionState.value is SessionState.Unauthenticated)
    }

    @Test
    fun changePassword_sendsCurrentRefreshToken() = runTest {
        val tokenStore = InMemoryTokenStore(access = "acc", refresh = "current-refresh-xyz")
        val sessionManager = SessionManager()
        val api = FakeAuthApi()
        val repository = DefaultAuthRepository(api, tokenStore, sessionManager)

        val result = repository.changePassword("oldPass123", "newPass123", "newPass123")

        assertTrue(result is ApiResult.Success)
        assertEquals("current-refresh-xyz", api.lastChangePasswordBody?.currentRefreshToken)
    }

    @Test
    fun deleteAccount_clearsTokensAndSessionOnSuccess() = runTest {
        val tokenStore = InMemoryTokenStore(access = "acc", refresh = "ref")
        val sessionManager = SessionManager().apply {
            setAuthenticated(UserSession(1L, "Budi", "budi@example.com"))
        }
        val repository = DefaultAuthRepository(FakeAuthApi(), tokenStore, sessionManager)

        val result = repository.deleteAccount("password123")

        assertTrue(result is ApiResult.Success)
        assertNull(tokenStore.access)
        assertNull(tokenStore.refresh)
        assertTrue(sessionManager.sessionState.value is SessionState.Unauthenticated)
    }
}
