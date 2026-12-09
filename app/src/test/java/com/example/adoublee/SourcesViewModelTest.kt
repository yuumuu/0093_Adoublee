package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.data.repository.SourceRepository
import com.example.adoublee.viewmodel.SourcesViewModel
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

private class FakeSourceRepository : SourceRepository {
    var pagesByCursor: MutableMap<String?, ApiResult<CursorPageDto<SourceDto>>> = mutableMapOf(
        null to ApiResult.Success(
            CursorPageDto(
                data = listOf(SourceDto(id = 1, type = "file", name = "Satu", rowCount = 10)),
                nextCursor = "page_2"
            )
        ),
        "page_2" to ApiResult.Success(
            CursorPageDto(
                data = listOf(SourceDto(id = 2, type = "link", name = "Dua", rowCount = 20)),
                nextCursor = null
            )
        )
    )
    var deleteResult: ApiResult<Unit> = ApiResult.Success(Unit)
    var lastRequestedType: String? = null

    override suspend fun getSources(
        search: String?,
        type: String?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<SourceDto>> {
        lastRequestedType = type
        return pagesByCursor[cursor] ?: ApiResult.Success(CursorPageDto())
    }

    override suspend fun getSource(id: Long): ApiResult<SourceDto> {
        return ApiResult.Success(SourceDto(id = id, type = "file", name = "Detail $id", rowCount = 10))
    }

    override suspend fun uploadSourceFile(filePart: MultipartBody.Part): ApiResult<SourceDto> {
        return ApiResult.Success(SourceDto(id = 10, type = "file", name = "upload.csv", rowCount = 15))
    }

    override suspend fun createSourceLink(sourceUrl: String): ApiResult<SourceDto> {
        return ApiResult.Success(SourceDto(id = 11, type = "link", name = "Sheet", sourceUrl = sourceUrl, rowCount = 30))
    }

    override suspend fun renameSource(id: Long, newName: String): ApiResult<SourceDto> {
        return ApiResult.Success(SourceDto(id = id, type = "file", name = newName, rowCount = 10))
    }

    override suspend fun deleteSource(id: Long): ApiResult<Unit> = deleteResult
}

@OptIn(ExperimentalCoroutinesApi::class)
class SourcesViewModelTest {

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
    fun initAndLoadMore_appendsNextPage() = runTest {
        val repo = FakeSourceRepository()
        val viewModel = SourcesViewModel(repo)
        advanceUntilIdle()

        val initial = viewModel.listState.value as UiState.Success
        assertEquals(1, initial.data.items.size)
        assertEquals("page_2", initial.data.nextCursor)

        viewModel.loadMoreSources()
        advanceUntilIdle()

        val expanded = viewModel.listState.value as UiState.Success
        assertEquals(2, expanded.data.items.size)
        assertEquals(null, expanded.data.nextCursor)
    }

    @Test
    fun emptyResponse_setsEmptyState() = runTest {
        val repo = FakeSourceRepository().apply {
            pagesByCursor[null] = ApiResult.Success(CursorPageDto(data = emptyList()))
        }
        val viewModel = SourcesViewModel(repo)
        advanceUntilIdle()

        assertTrue(viewModel.listState.value is UiState.Empty)
    }

    @Test
    fun typeFilterChange_reloadsWithSelectedType() = runTest {
        val repo = FakeSourceRepository()
        val viewModel = SourcesViewModel(repo)
        advanceUntilIdle()

        viewModel.onTypeFilterChange("link")
        advanceUntilIdle()

        assertEquals("link", viewModel.selectedType.value)
        assertEquals("link", repo.lastRequestedType)
    }

    @Test
    fun deleteConflict_exposesErrorMessage() = runTest {
        val repo = FakeSourceRepository().apply {
            deleteResult = ApiResult.Error("Masih dipakai analisis aktif.", httpStatus = 409)
        }
        val viewModel = SourcesViewModel(repo)
        advanceUntilIdle()

        viewModel.deleteSource(1L)
        advanceUntilIdle()

        val state = viewModel.deleteState.value
        assertTrue(state is UiState.Error)
        assertEquals("Masih dipakai analisis aktif.", (state as UiState.Error).message)
    }
}
