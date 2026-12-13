package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.ConfigDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.data.repository.ConfigRepository
import com.example.adoublee.data.repository.SourceRepository
import com.example.adoublee.ui.auth.isValidGuestTokenInput
import com.example.adoublee.viewmodel.ConfigsViewModel
import com.example.adoublee.viewmodel.SourcesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MultipartBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class CountingSourceRepo : SourceRepository {
    var getSourcesCalls = 0

    override suspend fun getSources(
        search: String?,
        type: String?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<SourceDto>> {
        getSourcesCalls++
        return ApiResult.Success(CursorPageDto())
    }

    override suspend fun getSource(id: Long) = throw NotImplementedError()
    override suspend fun uploadSourceFile(filePart: MultipartBody.Part) = throw NotImplementedError()
    override suspend fun createSourceLink(sourceUrl: String) = throw NotImplementedError()
    override suspend fun renameSource(id: Long, newName: String) = throw NotImplementedError()
    override suspend fun deleteSource(id: Long) = throw NotImplementedError()
}

private class CountingConfigRepo : ConfigRepository {
    var getConfigsCalls = 0

    override suspend fun getConfigs(
        search: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<ConfigDto>> {
        getConfigsCalls++
        return ApiResult.Success(
            CursorPageDto(
                data = listOf(ConfigDto(id = 1, name = "A", keyColumns = listOf("email")))
            )
        )
    }

    override suspend fun getConfig(id: Long): ApiResult<ConfigDto> {
        return ApiResult.Success(ConfigDto(id = id, name = "B", keyColumns = listOf("nama")))
    }

    override suspend fun createConfig(
        name: String,
        keyColumns: List<String>,
        normalizeCase: Boolean,
        normalizeTrim: Boolean
    ) = throw NotImplementedError()

    override suspend fun updateConfig(
        id: Long,
        name: String,
        keyColumns: List<String>,
        normalizeCase: Boolean,
        normalizeTrim: Boolean
    ) = throw NotImplementedError()

    override suspend fun deleteConfig(id: Long) = throw NotImplementedError()
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuditFixesTest {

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
    fun isValidGuestTokenInput_validatesLengthAndUrls() {
        assertFalse(isValidGuestTokenInput(""))
        assertFalse(isValidGuestTokenInput("abc123"))
        assertTrue(isValidGuestTokenInput("a".repeat(32)))
        assertTrue(isValidGuestTokenInput("adoublee://share/tok123"))
        assertTrue(isValidGuestTokenInput("https://adoublee.test/api/v1/public/shares/tok123"))
        assertFalse(isValidGuestTokenInput("https://adoublee.test/"))
    }

    @Test
    fun sourcesViewModel_autoLoadFalseSkipsInitialApiCall() = runTest {
        val repo = CountingSourceRepo()
        val vm = SourcesViewModel(repo, autoLoad = false)
        advanceUntilIdle()
        assertEquals(0, repo.getSourcesCalls)

        vm.ensureLoaded()
        advanceUntilIdle()
        assertEquals(1, repo.getSourcesCalls)

        vm.onTypeFilterChange("file")
        advanceUntilIdle()
        vm.resetState()
        assertNull(vm.selectedType.value)
        assertEquals("", vm.searchQuery.value)
    }

    @Test
    fun configsViewModel_autoLoadFalseAndPrepareEditClearsStaleConfig() = runTest {
        val configRepo = CountingConfigRepo()
        val sourceRepo = CountingSourceRepo()
        val vm = ConfigsViewModel(configRepo, sourceRepo, autoLoad = false)
        advanceUntilIdle()
        assertEquals(0, configRepo.getConfigsCalls)

        vm.ensureLoaded()
        advanceUntilIdle()
        assertEquals(1, configRepo.getConfigsCalls)

        vm.prepareEdit(1L)
        assertEquals("A", vm.editingConfig.value?.name)

        // ID 99 tidak ada di cache -> editingConfig lama harus langsung dikosongkan sebelum fetch selesai.
        vm.prepareEdit(99L)
        assertNull(vm.editingConfig.value)
        advanceUntilIdle()
        assertEquals("B", vm.editingConfig.value?.name)
    }
}
