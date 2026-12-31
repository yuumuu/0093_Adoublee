package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.repository.AuthRepository
import com.example.adoublee.data.storage.AppPreferencesStore
import com.example.adoublee.data.storage.ServerMode
import com.example.adoublee.data.storage.SessionManager
import com.example.adoublee.data.storage.SessionState
import com.example.adoublee.data.storage.ThemeMode
import com.example.adoublee.data.storage.UserSession
import com.example.adoublee.viewmodel.ProfileSuccessType
import com.example.adoublee.viewmodel.ProfileViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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

private class InMemoryAppPreferences : AppPreferencesStore {
    override val themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    override val serverMode = MutableStateFlow(ServerMode.AUTO)

    override suspend fun setThemeMode(mode: ThemeMode) {
        themeMode.value = mode
    }

    override suspend fun setServerMode(mode: ServerMode) {
        serverMode.value = mode
    }
}

private class FakeProfileAuthRepository(
    private val sessionManager: SessionManager
) : AuthRepository {
    var deleteResult: ApiResult<Unit> = ApiResult.Success(Unit)

    override suspend fun login(email: String, password: String): ApiResult<UserSession> =
        ApiResult.Error("Unused")

    override suspend fun register(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String
    ): ApiResult<UserSession> = ApiResult.Error("Unused")

    override suspend fun restoreSession(): ApiResult<UserSession?> = ApiResult.Success(null)

    override suspend fun logout(): ApiResult<Unit> {
        sessionManager.setUnauthenticated()
        return ApiResult.Success(Unit)
    }

    override suspend fun updateProfile(name: String): ApiResult<UserSession> {
        val updated = UserSession(id = 1L, name = name, email = "haidar@example.com")
        sessionManager.setAuthenticated(updated)
        return ApiResult.Success(updated)
    }

    override suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): ApiResult<Unit> = ApiResult.Success(Unit)

    override suspend fun deleteAccount(password: String): ApiResult<Unit> {
        if (deleteResult is ApiResult.Success) {
            sessionManager.setUnauthenticated()
        }
        return deleteResult
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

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
    fun updateName_updatesSessionAndEmitsSuccessEvent() = runTest {
        val sessionManager = SessionManager().apply {
            setAuthenticated(UserSession(id = 1L, name = "Lama", email = "haidar@example.com"))
        }
        val vm = ProfileViewModel(
            FakeProfileAuthRepository(sessionManager),
            InMemoryAppPreferences(),
            sessionManager
        )

        vm.updateName("Haidar Baru")
        advanceUntilIdle()

        assertEquals(ProfileSuccessType.NAME_UPDATED, vm.successEvent.value)
        assertEquals("Haidar Baru", (vm.sessionState.value as SessionState.Authenticated).user.name)
    }

    @Test
    fun changePassword_emitsPasswordUpdatedEvent() = runTest {
        val sessionManager = SessionManager().apply {
            setAuthenticated(UserSession(id = 1L, name = "Haidar", email = "haidar@example.com"))
        }
        val vm = ProfileViewModel(
            FakeProfileAuthRepository(sessionManager),
            InMemoryAppPreferences(),
            sessionManager
        )

        vm.changePassword("oldPass123", "newPass123", "newPass123")
        advanceUntilIdle()

        assertEquals(ProfileSuccessType.PASSWORD_UPDATED, vm.successEvent.value)
        assertNull(vm.errorMessage.value)
    }

    @Test
    fun deleteAccount_handlesConflictAndSuccess() = runTest {
        val sessionManager = SessionManager().apply {
            setAuthenticated(UserSession(id = 1L, name = "Haidar", email = "haidar@example.com"))
        }
        val repo = FakeProfileAuthRepository(sessionManager).apply {
            deleteResult = ApiResult.Error("Masih ada analisis berjalan.", httpStatus = 409)
        }
        val vm = ProfileViewModel(repo, InMemoryAppPreferences(), sessionManager)

        vm.deleteAccount("secret123")
        advanceUntilIdle()
        assertEquals("Masih ada analisis berjalan.", vm.errorMessage.value)
        assertTrue(vm.sessionState.value is SessionState.Authenticated)

        repo.deleteResult = ApiResult.Success(Unit)
        vm.deleteAccount("secret123")
        advanceUntilIdle()
        assertEquals(ProfileSuccessType.ACCOUNT_DELETED, vm.successEvent.value)
        assertTrue(vm.sessionState.value is SessionState.Unauthenticated)
    }

    @Test
    fun setThemeMode_updatesPreferenceStore() = runTest {
        val sessionManager = SessionManager()
        val prefs = InMemoryAppPreferences()
        val vm = ProfileViewModel(FakeProfileAuthRepository(sessionManager), prefs, sessionManager)

        vm.setThemeMode(ThemeMode.DARK)
        advanceUntilIdle()

        assertEquals(ThemeMode.DARK, prefs.themeMode.first())
    }
}
