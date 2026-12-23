package com.example.adoublee.data.repository

import com.example.adoublee.data.api.ApiClient
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.HistoryApi
import com.example.adoublee.data.api.safeApiCall
import com.example.adoublee.data.api.safeVoidApiCall
import com.example.adoublee.data.dto.AnalysisDto
import com.example.adoublee.data.dto.CursorPageDto
import kotlinx.serialization.json.Json

interface HistoryRepository {
    suspend fun getHistory(
        sourceId: Long? = null,
        from: String? = null,
        to: String? = null,
        cursor: String? = null,
        perPage: Int = 20
    ): ApiResult<CursorPageDto<AnalysisDto>>

    suspend fun hideHistoryItem(analysisId: Long): ApiResult<Unit>
}

class DefaultHistoryRepository(
    private val historyApi: HistoryApi,
    private val json: Json = ApiClient.defaultJson
) : HistoryRepository {

    override suspend fun getHistory(
        sourceId: Long?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<AnalysisDto>> {
        val cleanedFrom = from?.trim()?.takeIf { it.isNotEmpty() }
        val cleanedTo = to?.trim()?.takeIf { it.isNotEmpty() }
        return safeApiCall(json) {
            historyApi.getHistory(
                sourceId = sourceId,
                from = cleanedFrom,
                to = cleanedTo,
                cursor = cursor,
                perPage = perPage
            )
        }
    }

    override suspend fun hideHistoryItem(analysisId: Long): ApiResult<Unit> {
        return safeVoidApiCall(json) {
            historyApi.deleteHistory(analysisId)
        }
    }
}
