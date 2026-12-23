package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.PublicShareApi
import com.example.adoublee.data.api.ShareApi
import com.example.adoublee.data.dto.CreateShareRequestDto
import com.example.adoublee.data.dto.CreatedShareResponseDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.DataEnvelope
import com.example.adoublee.data.dto.PublicShareDto
import com.example.adoublee.data.dto.ReportGroupDto
import com.example.adoublee.data.dto.ShareDto
import com.example.adoublee.data.dto.UpdateShareRequestDto
import com.example.adoublee.data.repository.DefaultShareRepository
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

private class FakeShareApi : ShareApi {
    var lastSearch: String? = null
    var lastStatus: String? = null
    var lastCursor: String? = null
    var createCalls = 0

    override suspend fun getShares(
        search: String?,
        status: String?,
        cursor: String?,
        perPage: Int?
    ): CursorPageDto<ShareDto> {
        lastSearch = search
        lastStatus = status
        lastCursor = cursor
        return CursorPageDto(
            data = listOf(
                ShareDto(
                    id = 1L,
                    reportId = 10L,
                    expiresAt = "2026-12-28T10:00:00Z",
                    isActive = true
                )
            ),
            nextCursor = "shr_2"
        )
    }

    override suspend fun createShare(request: CreateShareRequestDto): CreatedShareResponseDto {
        createCalls++
        return CreatedShareResponseDto(
            token = "plain_one_time_token_1234567890123456",
            url = "https://adoublee.test/api/v1/public/shares/plain_one_time_token_1234567890123456",
            expiresAt = "2026-12-28T10:00:00Z",
            share = ShareDto(
                id = 2L,
                reportId = request.reportId,
                expiresAt = "2026-12-28T10:00:00Z",
                isActive = true
            )
        )
    }

    override suspend fun getShare(id: Long): DataEnvelope<ShareDto> {
        return DataEnvelope(
            ShareDto(id = id, reportId = 10L, isActive = true)
        )
    }

    override suspend fun updateShare(
        id: Long,
        request: UpdateShareRequestDto
    ): DataEnvelope<ShareDto> {
        return DataEnvelope(
            ShareDto(
                id = id,
                reportId = 10L,
                expiresAt = "2027-01-20T10:00:00Z",
                isActive = true
            )
        )
    }

    override suspend fun revokeShare(id: Long): DataEnvelope<ShareDto> {
        return DataEnvelope(
            ShareDto(
                id = id,
                reportId = 10L,
                revokedAt = "2026-12-22T10:00:00Z",
                isActive = false
            )
        )
    }
}

private class FakePublicShareApi(
    private val shouldReturn404: Boolean = false
) : PublicShareApi {
    override suspend fun getPublicShare(token: String): PublicShareDto {
        if (shouldReturn404) {
            val body = """
                {"type":"https://adoublee.api/problems/share-not-available","title":"Not found","status":404,"detail":"Tautan tidak tersedia.","code":"SHARE_NOT_AVAILABLE"}
            """.trimIndent().toResponseBody("application/problem+json".toMediaType())
            throw HttpException(Response.error<PublicShareDto>(404, body))
        }
        return PublicShareDto(
            title = "Laporan Publik",
            summary = "Ringkasan",
            aiGenerated = true,
            duplicateGroupCount = 1,
            affectedRowCount = 2
        )
    }

    override suspend fun getPublicShareGroups(
        token: String,
        cursor: String?,
        perPage: Int?
    ): CursorPageDto<ReportGroupDto> {
        return CursorPageDto(
            data = listOf(
                ReportGroupDto(id = 1L, keyValue = "dup@test.com", rowNumbers = listOf(2, 5), rowCount = 2)
            ),
            nextCursor = null
        )
    }
}

class ShareRepositoryTest {

    @Test
    fun getShares_trimsSearchAndPassesStatusAndCursor() = runTest {
        val api = FakeShareApi()
        val repo = DefaultShareRepository(api, FakePublicShareApi())

        val result = repo.getShares(search = "  Pelanggan  ", status = "active", cursor = "cur_1")
        assertTrue(result is ApiResult.Success)
        assertEquals("Pelanggan", api.lastSearch)
        assertEquals("active", api.lastStatus)
        assertEquals("cur_1", api.lastCursor)
        assertEquals("shr_2", (result as ApiResult.Success).data.nextCursor)
    }

    @Test
    fun createShare_returnsFlatOneTimeTokenAndDeepLink() = runTest {
        val api = FakeShareApi()
        val repo = DefaultShareRepository(api, FakePublicShareApi())

        val result = repo.createShare(reportId = 10L, expiresInDays = 7)
        assertTrue(result is ApiResult.Success)
        val created = (result as ApiResult.Success).data
        assertEquals(1, api.createCalls)
        assertEquals("adoublee://share/${created.token}", created.deepLinkUrl)
        assertEquals(10L, created.share.reportId)
    }

    @Test
    fun createShare_rejectsInvalidExpiryDaysWithoutCallingApi() = runTest {
        val api = FakeShareApi()
        val repo = DefaultShareRepository(api, FakePublicShareApi())

        val result = repo.createShare(reportId = 10L, expiresInDays = 5)
        assertTrue(result is ApiResult.Error)
        assertEquals(422, (result as ApiResult.Error).httpStatus)
        assertEquals(0, api.createCalls)
    }

    @Test
    fun updateAndRevokeShare_unwrapDataEnvelope() = runTest {
        val repo = DefaultShareRepository(FakeShareApi(), FakePublicShareApi())

        val updated = repo.updateShare(id = 1L, expiresInDays = 30)
        assertTrue(updated is ApiResult.Success)
        assertEquals("2027-01-20T10:00:00Z", (updated as ApiResult.Success).data.expiresAt)

        val revoked = repo.revokeShare(id = 1L)
        assertTrue(revoked is ApiResult.Success)
        assertEquals(ShareDto.STATUS_REVOKED, (revoked as ApiResult.Success).data.statusKey)
    }

    @Test
    fun getPublicShare_parses404ProblemDetails() = runTest {
        val repo = DefaultShareRepository(FakeShareApi(), FakePublicShareApi(shouldReturn404 = true))

        val result = repo.getPublicShare("expired_token")
        assertTrue(result is ApiResult.Error)
        val error = result as ApiResult.Error
        assertEquals(404, error.httpStatus)
        assertEquals("SHARE_NOT_AVAILABLE", error.code)
        assertTrue(error.message.contains("Tautan tidak tersedia", ignoreCase = true))
    }
}
