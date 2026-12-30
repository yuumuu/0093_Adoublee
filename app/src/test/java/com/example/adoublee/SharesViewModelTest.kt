package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.CreatedShareResponseDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.PublicShareDto
import com.example.adoublee.data.dto.ReportDto
import com.example.adoublee.data.dto.ReportGroupDto
import com.example.adoublee.data.dto.ShareDto
import com.example.adoublee.data.repository.ReportRepository
import com.example.adoublee.data.repository.ShareRepository
import com.example.adoublee.data.storage.ExportedCsvFile
import com.example.adoublee.viewmodel.ShareSuccessType
import com.example.adoublee.viewmodel.SharesViewModel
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
import java.io.File

private class FakeShareRepository : ShareRepository {
    var getSharesCalls = 0
    var lastStatusFilter: String? = null
    var returnEmpty = false
    var failLoad = false

    override suspend fun getShares(
        search: String?,
        status: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<ShareDto>> {
        getSharesCalls++
        lastStatusFilter = status
        if (failLoad) return ApiResult.Error("Gagal memuat tautan.", 500)
        if (returnEmpty) return ApiResult.Success(CursorPageDto(data = emptyList()))

        return if (cursor == null) {
            ApiResult.Success(
                CursorPageDto(
                    data = listOf(
                        ShareDto(
                            id = 1L,
                            reportId = 10L,
                            expiresAt = "2026-12-28T10:00:00Z",
                            isActive = true
                        )
                    ),
                    nextCursor = "page_2"
                )
            )
        } else {
            ApiResult.Success(
                CursorPageDto(
                    data = listOf(
                        ShareDto(
                            id = 2L,
                            reportId = 11L,
                            expiresAt = "2026-12-20T10:00:00Z",
                            isActive = false
                        )
                    ),
                    nextCursor = null
                )
            )
        }
    }

    override suspend fun createShare(
        reportId: Long,
        expiresInDays: Int
    ): ApiResult<CreatedShareResponseDto> {
        return ApiResult.Success(
            CreatedShareResponseDto(
                token = "one_time_token_xyz",
                url = "https://adoublee.test/api/v1/public/shares/one_time_token_xyz",
                expiresAt = "2026-12-29T10:00:00Z",
                share = ShareDto(
                    id = 99L,
                    reportId = reportId,
                    expiresAt = "2026-12-29T10:00:00Z",
                    isActive = true
                )
            )
        )
    }

    override suspend fun getShare(id: Long): ApiResult<ShareDto> {
        return ApiResult.Success(ShareDto(id = id, reportId = 10L, isActive = true))
    }

    override suspend fun updateShare(id: Long, expiresInDays: Int): ApiResult<ShareDto> {
        return ApiResult.Success(
            ShareDto(
                id = id,
                reportId = 10L,
                expiresAt = "2027-01-22T10:00:00Z",
                isActive = true
            )
        )
    }

    override suspend fun revokeShare(id: Long): ApiResult<ShareDto> {
        return ApiResult.Success(
            ShareDto(
                id = id,
                reportId = 10L,
                revokedAt = "2026-12-22T12:00:00Z",
                isActive = false
            )
        )
    }

    override suspend fun getPublicShare(token: String): ApiResult<PublicShareDto> {
        return ApiResult.Success(PublicShareDto(title = "Laporan Publik"))
    }

    override suspend fun getPublicShareGroups(
        token: String,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<ReportGroupDto>> {
        return ApiResult.Success(CursorPageDto(data = emptyList()))
    }
}

private class FakeReportRepositoryForShares : ReportRepository {
    override suspend fun getReports(
        search: String?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<ReportDto>> {
        return ApiResult.Success(
            CursorPageDto(
                data = listOf(ReportDto(id = 10L, analysisId = 1L, title = "Laporan Email"))
            )
        )
    }

    override suspend fun getReport(id: Long): ApiResult<ReportDto> =
        ApiResult.Success(ReportDto(id = id, analysisId = id, title = "Laporan $id"))

    override suspend fun updateReport(id: Long, title: String?, notes: String?): ApiResult<ReportDto> =
        ApiResult.Success(ReportDto(id = id, analysisId = id, title = title ?: "Laporan", notes = notes))

    override suspend fun deleteReport(id: Long): ApiResult<Unit> = ApiResult.Success(Unit)

    override suspend fun getReportGroups(reportId: Long, cursor: String?, perPage: Int): ApiResult<CursorPageDto<ReportGroupDto>> =
        ApiResult.Success(CursorPageDto(data = emptyList()))

    override suspend fun exportReportCsv(reportId: Long, reportTitle: String): ApiResult<ExportedCsvFile> =
        ApiResult.Error("Not used")

    override fun listLocalExports(): List<ExportedCsvFile> = emptyList()
    override fun readLocalCsvRows(fileName: String): List<List<String>> = emptyList()
    override fun deleteLocalExport(fileName: String): Boolean = false
    override fun getLocalExportFile(fileName: String): File? = null
}

@OptIn(ExperimentalCoroutinesApi::class)
class SharesViewModelTest {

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
        val repo = FakeShareRepository()
        val vm = SharesViewModel(repo, FakeReportRepositoryForShares(), autoLoad = false)
        advanceUntilIdle()
        assertEquals(0, repo.getSharesCalls)

        vm.ensureLoaded()
        advanceUntilIdle()
        assertEquals(1, repo.getSharesCalls)
        assertTrue(vm.listState.value is UiState.Success)
        assertEquals(1, vm.availableReports.value.size)
    }

    @Test
    fun loadShares_handlesEmptyAndErrorStates() = runTest {
        val repo = FakeShareRepository().apply { returnEmpty = true }
        val vm = SharesViewModel(repo, FakeReportRepositoryForShares(), autoLoad = false)

        vm.loadShares()
        advanceUntilIdle()
        assertTrue(vm.listState.value is UiState.Empty)

        repo.returnEmpty = false
        repo.failLoad = true
        vm.loadShares()
        advanceUntilIdle()
        assertTrue(vm.listState.value is UiState.Error)
    }

    @Test
    fun statusFilterAndPagination_workProperly() = runTest {
        val repo = FakeShareRepository()
        val vm = SharesViewModel(repo, FakeReportRepositoryForShares(), autoLoad = false)

        vm.onStatusFilterChange(ShareDto.STATUS_ACTIVE)
        advanceUntilIdle()
        assertEquals(ShareDto.STATUS_ACTIVE, repo.lastStatusFilter)
        val firstPage = (vm.listState.value as UiState.Success).data
        assertEquals(1, firstPage.items.size)
        assertEquals("page_2", firstPage.nextCursor)

        vm.loadMoreShares()
        advanceUntilIdle()
        val secondPage = (vm.listState.value as UiState.Success).data
        assertEquals(2, secondPage.items.size)
        assertNull(secondPage.nextCursor)
    }

    @Test
    fun createUpdateRevokeAndReset_manageOneTimeTokenAndList() = runTest {
        val repo = FakeShareRepository()
        val vm = SharesViewModel(repo, FakeReportRepositoryForShares(), autoLoad = false)

        vm.createShare(reportId = 10L, expiresInDays = 7)
        advanceUntilIdle()
        assertNotNull(vm.createdShare.value)
        assertEquals("one_time_token_xyz", vm.createdShare.value?.token)

        vm.dismissCreatedShare()
        assertNull(vm.createdShare.value)

        vm.updateShareExpiry(id = 1L, expiresInDays = 30)
        advanceUntilIdle()
        val afterUpdate = (vm.listState.value as UiState.Success).data.items.first()
        assertEquals("2027-01-22T10:00:00Z", afterUpdate.expiresAt)

        vm.revokeShare(id = 1L)
        advanceUntilIdle()
        val afterRevoke = (vm.listState.value as UiState.Success).data.items.first()
        assertEquals(ShareDto.STATUS_REVOKED, afterRevoke.statusKey)

        vm.resetState()
        assertTrue(vm.listState.value is UiState.Loading)
        assertTrue(vm.availableReports.value.isEmpty())
        assertNull(vm.createdShare.value)
    }

    @Test
    fun revokeShare_whileFilteringActiveRemovesItemAndEmitsSuccessEvent() = runTest {
        val repo = FakeShareRepository()
        val vm = SharesViewModel(repo, FakeReportRepositoryForShares(), autoLoad = false)

        vm.onStatusFilterChange(ShareDto.STATUS_ACTIVE)
        advanceUntilIdle()
        assertTrue(vm.listState.value is UiState.Success)

        vm.updateShareExpiry(id = 1L, expiresInDays = 30)
        advanceUntilIdle()
        assertEquals(ShareSuccessType.EXPIRY_UPDATED, vm.successEvent.value)
        vm.clearSuccessEvent()

        vm.revokeShare(id = 1L)
        advanceUntilIdle()
        assertEquals(ShareSuccessType.REVOKED, vm.successEvent.value)
        assertTrue(vm.listState.value is UiState.Empty)
    }
}
