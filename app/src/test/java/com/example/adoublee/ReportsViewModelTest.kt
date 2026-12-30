package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.ReportDto
import com.example.adoublee.data.dto.ReportGroupDto
import com.example.adoublee.data.repository.ReportRepository
import com.example.adoublee.data.storage.ExportedCsvFile
import com.example.adoublee.viewmodel.ReportsViewModel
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

private class FakeReportRepository : ReportRepository {
    val exported = mutableListOf<ExportedCsvFile>()
    var getReportsCalls = 0

    override suspend fun getReports(
        search: String?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<ReportDto>> {
        getReportsCalls++
        return ApiResult.Success(
            CursorPageDto(data = listOf(ReportDto(id = 1, analysisId = 1, title = "Laporan A")))
        )
    }

    override suspend fun getReport(id: Long): ApiResult<ReportDto> {
        return ApiResult.Success(ReportDto(id = id, analysisId = id, title = "Laporan $id"))
    }

    override suspend fun updateReport(id: Long, title: String?, notes: String?): ApiResult<ReportDto> {
        return ApiResult.Success(
            ReportDto(id = id, analysisId = id, title = title ?: "Laporan $id", notes = notes)
        )
    }

    override suspend fun deleteReport(id: Long): ApiResult<Unit> = ApiResult.Success(Unit)

    override suspend fun getReportGroups(
        reportId: Long,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<ReportGroupDto>> {
        return if (cursor == null) {
            ApiResult.Success(
                CursorPageDto(
                    data = listOf(ReportGroupDto(id = 1, keyValue = "k1", rowNumbers = listOf(1, 2), rowCount = 2)),
                    nextCursor = "grp_2"
                )
            )
        } else {
            ApiResult.Success(
                CursorPageDto(
                    data = listOf(ReportGroupDto(id = 2, keyValue = "k2", rowNumbers = listOf(3, 5), rowCount = 2)),
                    nextCursor = null
                )
            )
        }
    }

    override suspend fun exportReportCsv(reportId: Long, reportTitle: String): ApiResult<ExportedCsvFile> {
        val file = ExportedCsvFile("laporan_${reportId}.csv", 128L, 1000L)
        exported.add(file)
        return ApiResult.Success(file)
    }

    override fun listLocalExports(): List<ExportedCsvFile> = exported.toList()
    override fun readLocalCsvRows(fileName: String): List<List<String>> = listOf(
        listOf("key_value", "row_count"),
        listOf("dup@example.com", "3")
    )
    override fun deleteLocalExport(fileName: String): Boolean = exported.removeAll { it.fileName == fileName }
    override fun getLocalExportFile(fileName: String): File? = null
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModelTest {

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
    fun autoLoadFalse_skipsFetchUntilEnsureLoaded() = runTest {
        val repo = FakeReportRepository()
        val vm = ReportsViewModel(repo, autoLoad = false)
        advanceUntilIdle()
        assertEquals(0, repo.getReportsCalls)

        vm.ensureLoaded()
        advanceUntilIdle()
        assertEquals(1, repo.getReportsCalls)
        assertTrue(vm.listState.value is UiState.Success)
    }

    @Test
    fun loadReportDetailAndMoreGroups_appendsDuplicateGroups() = runTest {
        val vm = ReportsViewModel(FakeReportRepository(), autoLoad = false)
        vm.loadReportDetail(1L)
        advanceUntilIdle()

        val initial = (vm.detailState.value as UiState.Success).data
        assertEquals(1, initial.groups.size)
        assertEquals("grp_2", initial.nextGroupCursor)

        vm.loadMoreGroups(1L)
        advanceUntilIdle()

        val expanded = (vm.detailState.value as UiState.Success).data
        assertEquals(2, expanded.groups.size)
        assertEquals(null, expanded.nextGroupCursor)
    }

    @Test
    fun exportReportCsv_updatesLastExportedAndLocalList() = runTest {
        val vm = ReportsViewModel(FakeReportRepository(), autoLoad = false)
        vm.exportReportCsv(1L, "Laporan A")
        advanceUntilIdle()

        assertNotNull(vm.lastExportedFile.value)
        assertEquals(1, vm.exportedFiles.value.size)
    }

    @Test
    fun findReportIdByAnalysisId_resolvesMatchingReport() = runTest {
        val vm = ReportsViewModel(FakeReportRepository(), autoLoad = false, ioDispatcher = testDispatcher)
        val reportId = vm.findReportIdByAnalysisId(1L)
        assertEquals(1L, reportId)
    }

    @Test
    fun openLocalCsvPreview_readsRowsAsynchronously() = runTest {
        val vm = ReportsViewModel(FakeReportRepository(), autoLoad = false, ioDispatcher = testDispatcher)
        vm.openLocalCsvPreview("laporan_1.csv")
        advanceUntilIdle()

        val preview = vm.offlinePreviewState.value
        assertNotNull(preview)
        assertEquals(false, preview?.isLoading)
        assertEquals(2, preview?.rows?.size)
        assertEquals("dup@example.com", preview?.rows?.get(1)?.get(0))

        vm.closeLocalCsvPreview()
        assertEquals(null, vm.offlinePreviewState.value)
    }
}
