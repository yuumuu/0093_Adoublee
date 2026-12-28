package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.CreatedShareResponseDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.PublicShareDto
import com.example.adoublee.data.dto.ReportGroupDto
import com.example.adoublee.data.dto.ShareDto
import com.example.adoublee.data.repository.ShareRepository
import com.example.adoublee.viewmodel.PublicShareUiState
import com.example.adoublee.viewmodel.PublicShareViewModel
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

private class FakePublicShareRepository : ShareRepository {
    var publicShowCalls = 0
    var publicResult: ApiResult<PublicShareDto> = ApiResult.Success(
        PublicShareDto(
            title = "Laporan Publik Email",
            summary = "Ringkasan AI",
            aiGenerated = true,
            duplicateGroupCount = 2,
            affectedRowCount = 5
        )
    )

    override suspend fun getPublicShare(token: String): ApiResult<PublicShareDto> {
        publicShowCalls++
        return publicResult
    }

    override suspend fun getPublicShareGroups(
        token: String,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<ReportGroupDto>> {
        return if (cursor == null) {
            ApiResult.Success(
                CursorPageDto(
                    data = listOf(
                        ReportGroupDto(id = 1L, keyValue = "a@test.com", rowNumbers = listOf(2, 4), rowCount = 2)
                    ),
                    nextCursor = "grp_2"
                )
            )
        } else {
            ApiResult.Success(
                CursorPageDto(
                    data = listOf(
                        ReportGroupDto(id = 2L, keyValue = "b@test.com", rowNumbers = listOf(6, 7, 9), rowCount = 3)
                    ),
                    nextCursor = null
                )
            )
        }
    }

    override suspend fun getShares(search: String?, status: String?, cursor: String?, perPage: Int) =
        ApiResult.Error("Unused")

    override suspend fun createShare(reportId: Long, expiresInDays: Int): ApiResult<CreatedShareResponseDto> =
        ApiResult.Error("Unused")

    override suspend fun getShare(id: Long): ApiResult<ShareDto> = ApiResult.Error("Unused")
    override suspend fun updateShare(id: Long, expiresInDays: Int): ApiResult<ShareDto> = ApiResult.Error("Unused")
    override suspend fun revokeShare(id: Long): ApiResult<ShareDto> = ApiResult.Error("Unused")
}

@OptIn(ExperimentalCoroutinesApi::class)
class PublicShareViewModelTest {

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
    fun blankToken_setsNotAvailableWithoutCallingRepository() = runTest {
        val repo = FakePublicShareRepository()
        val vm = PublicShareViewModel(repo)

        vm.loadPublicShare("   ")
        advanceUntilIdle()

        assertTrue(vm.uiState.value is PublicShareUiState.NotAvailable)
        assertEquals(0, repo.publicShowCalls)
    }

    @Test
    fun loadPublicShare_404BecomesNotAvailable() = runTest {
        val repo = FakePublicShareRepository().apply {
            publicResult = ApiResult.Error(
                message = "Tautan tidak tersedia.",
                httpStatus = 404,
                code = "SHARE_NOT_AVAILABLE"
            )
        }
        val vm = PublicShareViewModel(repo)

        vm.loadPublicShare("revoked_or_expired_token")
        advanceUntilIdle()

        assertTrue(vm.uiState.value is PublicShareUiState.NotAvailable)
    }

    @Test
    fun loadPublicShareAndLoadMoreGroups_populatesReadOnlyReport() = runTest {
        val vm = PublicShareViewModel(FakePublicShareRepository())

        vm.loadPublicShare("valid_token_123")
        advanceUntilIdle()

        val initial = (vm.uiState.value as PublicShareUiState.Success).data
        assertEquals("Laporan Publik Email", initial.report.title)
        assertEquals(1, initial.groups.size)
        assertEquals("grp_2", initial.nextGroupCursor)

        vm.loadMoreGroups("valid_token_123")
        advanceUntilIdle()

        val expanded = (vm.uiState.value as PublicShareUiState.Success).data
        assertEquals(2, expanded.groups.size)
        assertNull(expanded.nextGroupCursor)
    }
}
