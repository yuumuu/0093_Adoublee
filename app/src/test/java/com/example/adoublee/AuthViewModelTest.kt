package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.repository.AuthRepository
import com.example.adoublee.data.storage.SessionManager
import com.example.adoublee.data.storage.SessionState
import com.example.adoublee.data.storage.UserSession
import com.example.adoublee.viewmodel.AuthViewModel
import com.example.adoublee.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeAuthRepository(
    private val sessionManager: SessionManager
) : AuthRepository {
    var nextLoginResult: ApiResult<UserSession> = ApiResult.Success(
        UserSession(id = 1, name = "Rina", email = "rina@example.com")
    )
    var nextRegisterResult: ApiResult<UserSession> = ApiResult.Success(
        UserSession(id = 2, name = "Dina", email = "dina@example.com")
    )

    override suspend fun login(email: String, password: String): ApiResult<UserSession> {
        if (nextLoginResult is ApiResult.Success) {
            sessionManager.setAuthenticated((nextLoginResult as ApiResult.Success).data)
        }
        return nextLoginResult
    }

    override suspend fun register(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String
    ): ApiResult<UserSession> {
        if (nextRegisterResult is ApiResult.Success) {
            sessionManager.setAuthenticated((nextRegisterResult as ApiResult.Success).data)
        }
        return nextRegisterResult
    }

    override suspend fun restoreSession(): ApiResult<UserSession?> {
        sessionManager.setUnauthenticated()
        return ApiResult.Success(null)
    }

    override suspend fun logout(): ApiResult<Unit> {
        sessionManager.setUnauthenticated()
        return ApiResult.Success(Unit)
    }

    override suspend fun updateProfile(name: String): ApiResult<UserSession> {
        val updated = UserSession(id = 1, name = name, email = "rina@example.com")
        sessionManager.setAuthenticated(updated)
        return ApiResult.Success(updated)
    }

    override suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): ApiResult<Unit> = ApiResult.Success(Unit)

    override suspend fun deleteAccount(password: String): ApiResult<Unit> {
        sessionManager.setUnauthenticated()
        return ApiResult.Success(Unit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun init_restoresSessionToUnauthenticatedWhenEmpty() = runTest {
        val sessionManager = SessionManager()
        val viewModel = AuthViewModel(FakeAuthRepository(sessionManager), sessionManager)

        advanceUntilIdle()

        assertTrue(viewModel.sessionState.value is SessionState.Unauthenticated)
    }

    @Test
    fun loginSuccess_updatesActionAndSessionState() = runTest {
        val sessionManager = SessionManager()
        val viewModel = AuthViewModel(FakeAuthRepository(sessionManager), sessionManager)
        advanceUntilIdle()

        viewModel.login("rina@example.com", "password123")
        advanceUntilIdle()

        assertTrue(viewModel.authActionState.value is UiState.Success)
        assertTrue(viewModel.sessionState.value is SessionState.Authenticated)
        assertEquals("Rina", (viewModel.sessionState.value as SessionState.Authenticated).user.name)
    }

    @Test
    fun loginError_exposesErrorMessageAndClearErrorResetsIt() = runTest {
        val sessionManager = SessionManager()
        val repo = FakeAuthRepository(sessionManager).apply {
            nextLoginResult = ApiResult.Error("Email atau kata sandi salah.", httpStatus = 401)
        }
        val viewModel = AuthViewModel(repo, sessionManager)
        advanceUntilIdle()

        viewModel.login("rina@example.com", "salah123")
        advanceUntilIdle()

        val state = viewModel.authActionState.value
        assertTrue(state is UiState.Error)
        assertEquals("Email atau kata sandi salah.", (state as UiState.Error).message)

        viewModel.clearError()
        assertNull(viewModel.authActionState.value)
    }

    @Test
    fun logout_resetsSessionToUnauthenticated() = runTest {
        val sessionManager = SessionManager()
        val viewModel = AuthViewModel(FakeAuthRepository(sessionManager), sessionManager)
        advanceUntilIdle()

        viewModel.register("Dina", "dina@example.com", "password123", "password123")
        advanceUntilIdle()
        assertTrue(viewModel.sessionState.value is SessionState.Authenticated)

        viewModel.logout()
        advanceUntilIdle()
        assertTrue(viewModel.sessionState.value is SessionState.Unauthenticated)
        assertNull(viewModel.authActionState.value)
    }
}
