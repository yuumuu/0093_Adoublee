package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.ConfigDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.data.repository.ConfigRepository
import com.example.adoublee.data.repository.SourceRepository
import com.example.adoublee.viewmodel.ConfigsViewModel
import com.example.adoublee.viewmodel.UiState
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeConfigRepository : ConfigRepository {
    var pagesByCursor: MutableMap<String?, ApiResult<CursorPageDto<ConfigDto>>> = mutableMapOf(
        null to ApiResult.Success(
            CursorPageDto(
                data = listOf(ConfigDto(id = 1, name = "Config 1", keyColumns = listOf("email"))),
                nextCursor = "next"
            )
        ),
        "next" to ApiResult.Success(
            CursorPageDto(
                data = listOf(ConfigDto(id = 2, name = "Config 2", keyColumns = listOf("nama"))),
                nextCursor = null
            )
        )
    )

    override suspend fun getConfigs(
        search: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<ConfigDto>> {
        return pagesByCursor[cursor] ?: ApiResult.Success(CursorPageDto())
    }

    override suspend fun getConfig(id: Long): ApiResult<ConfigDto> {
        return ApiResult.Success(ConfigDto(id = id, name = "Config $id", keyColumns = listOf("id")))
    }

    override suspend fun createConfig(
        name: String,
        keyColumns: List<String>,
        normalizeCase: Boolean,
        normalizeTrim: Boolean
    ): ApiResult<ConfigDto> {
        return ApiResult.Success(ConfigDto(id = 9, name = name, keyColumns = keyColumns))
    }

    override suspend fun updateConfig(
        id: Long,
        name: String,
        keyColumns: List<String>,
        normalizeCase: Boolean,
        normalizeTrim: Boolean
    ): ApiResult<ConfigDto> {
        return ApiResult.Success(ConfigDto(id = id, name = name, keyColumns = keyColumns))
    }

    override suspend fun deleteConfig(id: Long): ApiResult<Unit> = ApiResult.Success(Unit)
}

private class StubSourceRepositoryForConfig : SourceRepository {
    override suspend fun getSources(
        search: String?,
        type: String?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<SourceDto>> {
        return ApiResult.Success(
            CursorPageDto(
                data = listOf(
                    SourceDto(id = 1, type = "file", name = "Data", columns = listOf("email", "nama"))
                )
            )
        )
    }

    override suspend fun getSource(id: Long) = throw NotImplementedError()
    override suspend fun uploadSourceFile(filePart: MultipartBody.Part) = throw NotImplementedError()
    override suspend fun createSourceLink(sourceUrl: String) = throw NotImplementedError()
    override suspend fun renameSource(id: Long, newName: String) = throw NotImplementedError()
    override suspend fun deleteSource(id: Long) = throw NotImplementedError()
}

@OptIn(ExperimentalCoroutinesApi::class)
class ConfigsViewModelTest {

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
    fun initAndLoadMore_appendsConfigs() = runTest {
        val viewModel = ConfigsViewModel(FakeConfigRepository(), StubSourceRepositoryForConfig())
        advanceUntilIdle()

        val initial = viewModel.listState.value as UiState.Success
        assertEquals(1, initial.data.items.size)

        viewModel.loadMoreConfigs()
        advanceUntilIdle()

        val loaded = viewModel.listState.value as UiState.Success
        assertEquals(2, loaded.data.items.size)
        assertEquals(null, loaded.data.nextCursor)
    }

    @Test
    fun prepareCreateAndSaveConfig_loadsSourcesAndCreatesConfig() = runTest {
        val viewModel = ConfigsViewModel(FakeConfigRepository(), StubSourceRepositoryForConfig())
        advanceUntilIdle()

        viewModel.prepareCreate()
        advanceUntilIdle()
        assertEquals(1, viewModel.availableSources.value.size)

        viewModel.saveConfig(
            id = null,
            name = "Baru",
            keyColumns = listOf("email"),
            normalizeCase = true,
            normalizeTrim = true
        )
        advanceUntilIdle()

        val saveState = viewModel.saveState.value as UiState.Success
        assertEquals(9L, saveState.data.id)
    }

    @Test
    fun prepareEditAndDelete_updateStatesProperly() = runTest {
        val viewModel = ConfigsViewModel(FakeConfigRepository(), StubSourceRepositoryForConfig())
        advanceUntilIdle()

        viewModel.prepareEdit(1L)
        advanceUntilIdle()
        assertEquals("Config 1", viewModel.editingConfig.value?.name)

        viewModel.deleteConfig(1L)
        advanceUntilIdle()
        assertTrue(viewModel.deleteState.value is UiState.Success)
    }
}
