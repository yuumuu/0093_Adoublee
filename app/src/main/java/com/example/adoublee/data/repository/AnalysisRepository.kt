package com.example.adoublee.data.repository

import com.example.adoublee.data.api.AnalysisApi
import com.example.adoublee.data.api.ApiClient
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.safeApiCall
import com.example.adoublee.data.api.safeVoidApiCall
import com.example.adoublee.data.dto.AnalysisDto
import com.example.adoublee.data.dto.CreateAnalysisRequestDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.UpdateAnalysisRequestDto
import kotlinx.serialization.json.Json

interface AnalysisRepository {
    suspend fun getAnalyses(
        status: String? = null,
        sourceId: Long? = null,
        from: String? = null,
        to: String? = null,
        cursor: String? = null,
        perPage: Int = 20
    ): ApiResult<CursorPageDto<AnalysisDto>>

    suspend fun getAnalysis(id: Long): ApiResult<AnalysisDto>

    suspend fun createAnalysis(
        sourceId: Long,
        configId: Long,
        aiConsent: Boolean,
        context: String? = null
    ): ApiResult<AnalysisDto>

    suspend fun updateAnalysis(
        id: Long,
        label: String? = null,
        configId: Long? = null
    ): ApiResult<AnalysisDto>

    suspend fun deleteAnalysis(id: Long): ApiResult<Unit>
    suspend fun retryAnalysis(id: Long): ApiResult<AnalysisDto>
}

class DefaultAnalysisRepository(
    private val analysisApi: AnalysisApi,
    private val json: Json = ApiClient.defaultJson
) : AnalysisRepository {

    override suspend fun getAnalyses(
        status: String?,
        sourceId: Long?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<AnalysisDto>> {
        return safeApiCall(json) {
            analysisApi.getAnalyses(
                status = status,
                sourceId = sourceId,
                from = from,
                to = to,
                cursor = cursor,
                perPage = perPage
            )
        }
    }

    override suspend fun getAnalysis(id: Long): ApiResult<AnalysisDto> {
        return safeApiCall(json) {
            analysisApi.getAnalysis(id).data
        }
    }

    override suspend fun createAnalysis(
        sourceId: Long,
        configId: Long,
        aiConsent: Boolean,
        context: String?
    ): ApiResult<AnalysisDto> {
        return safeApiCall(json) {
            analysisApi.createAnalysis(
                CreateAnalysisRequestDto(
                    sourceId = sourceId,
                    configId = configId,
                    aiConsent = aiConsent,
                    context = context?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    override suspend fun updateAnalysis(
        id: Long,
        label: String?,
        configId: Long?
    ): ApiResult<AnalysisDto> {
        return safeApiCall(json) {
            analysisApi.updateAnalysis(
                id = id,
                body = UpdateAnalysisRequestDto(
                    label = label?.trim()?.takeIf { it.isNotEmpty() },
                    configId = configId
                )
            ).data
        }
    }

    override suspend fun deleteAnalysis(id: Long): ApiResult<Unit> {
        return safeVoidApiCall(json) {
            analysisApi.deleteAnalysis(id)
        }
    }

    override suspend fun retryAnalysis(id: Long): ApiResult<AnalysisDto> {
        return safeApiCall(json) {
            analysisApi.retryAnalysis(id)
        }
    }
}
