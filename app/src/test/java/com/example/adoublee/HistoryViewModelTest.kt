package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.AnalysisDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.repository.HistoryRepository
import com.example.adoublee.viewmodel.HistoryDatePreset
import com.example.adoublee.viewmodel.HistoryViewModel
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeHistoryRepository : HistoryRepository {
    var getHistoryCalls = 0
    var lastFrom: String? = null
    var lastTo: String? = null
    var hideResult: ApiResult<Unit> = ApiResult.Success(Unit)

    override suspend fun getHistory(
        sourceId: Long?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<AnalysisDto>> {
        getHistoryCalls++
        lastFrom = from
        lastTo = to
        return if (cursor == null) {
            ApiResult.Success(
                CursorPageDto(
                    data = listOf(
                        AnalysisDto(id = 1L, sourceId = 10L, configId = 2L, label = "Audit Email", status = "done"),
                        AnalysisDto(id = 2L, sourceId = 11L, configId = 3L, label = "Cek Supplier", status = "failed")
                    ),
                    nextCursor = "hist_2"
                )
            )
        } else {
            ApiResult.Success(
                CursorPageDto(
                    data = listOf(
                        AnalysisDto(id = 3L, sourceId = 12L, configId = 4L, label = "Data Lama", status = "done")
                    ),
                    nextCursor = null
                )
            )
        }
    }

    override suspend fun hideHistoryItem(analysisId: Long): ApiResult<Unit> = hideResult
}

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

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
    fun autoLoadFalse_waitsForEnsureLoaded() = runTest {
        val repo = FakeHistoryRepository()
        val vm = HistoryViewModel(repo, autoLoad = false)
        advanceUntilIdle()
        assertEquals(0, repo.getHistoryCalls)

        vm.ensureLoaded()
        advanceUntilIdle()
        assertEquals(1, repo.getHistoryCalls)
        assertTrue(vm.listState.value is UiState.Success)
    }

    @Test
    fun searchFiltersVisibleItemsLocallyWithoutLosingAllItems() = runTest {
        val vm = HistoryViewModel(FakeHistoryRepository(), autoLoad = false)
        vm.loadHistory()
        advanceUntilIdle()

        vm.onSearchQueryChange("supplier")
        val filtered = (vm.listState.value as UiState.Success).data
        assertEquals(2, filtered.allItems.size)
        assertEquals(1, filtered.visibleItems.size)
        assertEquals(2L, filtered.visibleItems.first().id)

        vm.onSearchQueryChange("")
        val restored = (vm.listState.value as UiState.Success).data
        assertEquals(2, restored.visibleItems.size)
    }

    @Test
    fun datePresetAndCustomRange_passFromAndToToRepository() = runTest {
        val repo = FakeHistoryRepository()
        val vm = HistoryViewModel(repo, autoLoad = false)

        vm.onDatePresetChange(HistoryDatePreset.LAST_7_DAYS)
        advanceUntilIdle()
        assertNotNull(repo.lastFrom)
        assertNotNull(repo.lastTo)

        vm.applyCustomDateRange("2026-12-01", "2026-12-15")
        advanceUntilIdle()
        assertEquals("2026-12-01", repo.lastFrom)
        assertEquals("2026-12-15", repo.lastTo)
    }

    @Test
    fun hideHistoryItem_removesItemsAndTurnsEmptyWhenLastRemoved() = runTest {
        val vm = HistoryViewModel(FakeHistoryRepository(), autoLoad = false)
        vm.loadHistory()
        advanceUntilIdle()

        vm.hideHistoryItem(1L)
        advanceUntilIdle()
        val remaining = (vm.listState.value as UiState.Success).data
        assertEquals(1, remaining.allItems.size)
        assertEquals(2L, remaining.allItems.first().id)

        vm.hideHistoryItem(2L)
        advanceUntilIdle()
        assertTrue(vm.listState.value is UiState.Empty)
    }

    @Test
    fun loadMoreHistory_andResetState_workProperly() = runTest {
        val vm = HistoryViewModel(FakeHistoryRepository(), autoLoad = false)
        vm.loadHistory()
        advanceUntilIdle()

        vm.loadMoreHistory()
        advanceUntilIdle()
        val expanded = (vm.listState.value as UiState.Success).data
        assertEquals(3, expanded.allItems.size)
        assertNull(expanded.nextCursor)

        vm.resetState()
        assertTrue(vm.listState.value is UiState.Loading)
        assertEquals("", vm.searchQuery.value)
        assertEquals(HistoryDatePreset.ALL, vm.datePreset.value)
    }
}
