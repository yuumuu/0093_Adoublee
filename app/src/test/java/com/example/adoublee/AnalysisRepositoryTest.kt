package com.example.adoublee

import com.example.adoublee.data.api.AnalysisApi
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.AnalysisDto
import com.example.adoublee.data.dto.CreateAnalysisRequestDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.DataEnvelope
import com.example.adoublee.data.dto.UpdateAnalysisRequestDto
import com.example.adoublee.data.repository.DefaultAnalysisRepository
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

private class FakeAnalysisApi : AnalysisApi {
    var lastCreateBody: CreateAnalysisRequestDto? = null
    var retryBehavior: () -> AnalysisDto = {
        AnalysisDto(id = 1, status = "queued", aiStatus = "pending")
    }
    var deleteResponse: Response<Unit> = Response.success(Unit)

    override suspend fun getAnalyses(
        status: String?,
        sourceId: Long?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): CursorPageDto<AnalysisDto> {
        return CursorPageDto(
            data = listOf(AnalysisDto(id = 1, label = "Cek Email", status = "done", aiStatus = "ok")),
            nextCursor = "an_2"
        )
    }

    override suspend fun createAnalysis(body: CreateAnalysisRequestDto): AnalysisDto {
        lastCreateBody = body
        return AnalysisDto(id = 10, sourceId = body.sourceId, configId = body.configId, status = "queued")
    }

    override suspend fun getAnalysis(id: Long): DataEnvelope<AnalysisDto> {
        return DataEnvelope(AnalysisDto(id = id, status = "processing"))
    }

    override suspend fun updateAnalysis(
        id: Long,
        body: UpdateAnalysisRequestDto
    ): DataEnvelope<AnalysisDto> {
        return DataEnvelope(AnalysisDto(id = id, label = body.label, configId = body.configId, status = "queued"))
    }

    override suspend fun deleteAnalysis(id: Long): Response<Unit> = deleteResponse

    override suspend fun retryAnalysis(id: Long): AnalysisDto = retryBehavior()
}

class AnalysisRepositoryTest {

    @Test
    fun createAnalysis_sendsAiConsentAndParsesFlat202Response() = runTest {
        val api = FakeAnalysisApi()
        val repository = DefaultAnalysisRepository(api)

        val result = repository.createAnalysis(sourceId = 2L, configId = 3L, aiConsent = true)

        assertTrue(result is ApiResult.Success)
        assertEquals(true, api.lastCreateBody?.aiConsent)
        assertEquals("queued", (result as ApiResult.Success).data.status)
    }

    @Test
    fun retryAnalysis_parsesQuotaExceeded429WithRetryAfter() = runTest {
        val api = FakeAnalysisApi().apply {
            retryBehavior = {
                val body = """{"status":429,"code":"AI_QUOTA_EXCEEDED","retry_after":60}"""
                    .toResponseBody("application/problem+json".toMediaType())
                throw HttpException(Response.error<AnalysisDto>(429, body))
            }
        }
        val repository = DefaultAnalysisRepository(api)

        val result = repository.retryAnalysis(1L)

        assertTrue(result is ApiResult.Error)
        val err = result as ApiResult.Error
        assertEquals(429, err.httpStatus)
        assertEquals("AI_QUOTA_EXCEEDED", err.code)
        assertEquals(60, err.retryAfter)
        assertTrue(err.message.contains("60 detik"))
    }

    @Test
    fun deleteAnalysis_returns409WhenProcessing() = runTest {
        val api = FakeAnalysisApi().apply {
            val body = """{"status":409,"detail":"Analisis sedang berjalan."}"""
                .toResponseBody("application/problem+json".toMediaType())
            deleteResponse = Response.error(409, body)
        }
        val repository = DefaultAnalysisRepository(api)

        val result = repository.deleteAnalysis(1L)

        assertTrue(result is ApiResult.Error)
        assertEquals(409, (result as ApiResult.Error).httpStatus)
    }
}
