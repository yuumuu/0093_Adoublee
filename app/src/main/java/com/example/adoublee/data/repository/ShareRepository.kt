package com.example.adoublee.data.repository

import com.example.adoublee.data.api.ApiClient
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.PublicShareApi
import com.example.adoublee.data.api.ShareApi
import com.example.adoublee.data.api.safeApiCall
import com.example.adoublee.data.dto.CreateShareRequestDto
import com.example.adoublee.data.dto.CreatedShareResponseDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.PublicShareDto
import com.example.adoublee.data.dto.ReportGroupDto
import com.example.adoublee.data.dto.ShareDto
import com.example.adoublee.data.dto.UpdateShareRequestDto
import kotlinx.serialization.json.Json

interface ShareRepository {
    suspend fun getShares(
        search: String? = null,
        status: String? = null,
        cursor: String? = null,
        perPage: Int = 20
    ): ApiResult<CursorPageDto<ShareDto>>

    suspend fun createShare(
        reportId: Long,
        expiresInDays: Int
    ): ApiResult<CreatedShareResponseDto>

    suspend fun getShare(id: Long): ApiResult<ShareDto>

    suspend fun updateShare(
        id: Long,
        expiresInDays: Int
    ): ApiResult<ShareDto>

    suspend fun revokeShare(id: Long): ApiResult<ShareDto>

    suspend fun getPublicShare(token: String): ApiResult<PublicShareDto>

    suspend fun getPublicShareGroups(
        token: String,
        cursor: String? = null,
        perPage: Int = 20
    ): ApiResult<CursorPageDto<ReportGroupDto>>
}

class DefaultShareRepository(
    private val shareApi: ShareApi,
    private val publicShareApi: PublicShareApi,
    private val json: Json = ApiClient.defaultJson
) : ShareRepository {

    override suspend fun getShares(
        search: String?,
        status: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<ShareDto>> {
        val cleanedSearch = search?.trim()?.takeIf { it.isNotEmpty() }
        val cleanedStatus = status?.trim()?.takeIf { it.isNotEmpty() }
        return safeApiCall(json) {
            shareApi.getShares(
                search = cleanedSearch,
                status = cleanedStatus,
                cursor = cursor,
                perPage = perPage
            )
        }
    }

    override suspend fun createShare(
        reportId: Long,
        expiresInDays: Int
    ): ApiResult<CreatedShareResponseDto> {
        if (expiresInDays !in ALLOWED_EXPIRY_DAYS) {
            return ApiResult.Error(
                message = "Masa berlaku harus 1, 7, atau 30 hari.",
                httpStatus = 422
            )
        }
        return safeApiCall(json) {
            shareApi.createShare(
                CreateShareRequestDto(
                    reportId = reportId,
                    expiresInDays = expiresInDays
                )
            )
        }
    }

    override suspend fun getShare(id: Long): ApiResult<ShareDto> {
        return safeApiCall(json) {
            shareApi.getShare(id).data
        }
    }

    override suspend fun updateShare(
        id: Long,
        expiresInDays: Int
    ): ApiResult<ShareDto> {
        if (expiresInDays !in ALLOWED_EXPIRY_DAYS) {
            return ApiResult.Error(
                message = "Masa berlaku harus 1, 7, atau 30 hari.",
                httpStatus = 422
            )
        }
        return safeApiCall(json) {
            shareApi.updateShare(
                id = id,
                request = UpdateShareRequestDto(expiresInDays = expiresInDays)
            ).data
        }
    }

    override suspend fun revokeShare(id: Long): ApiResult<ShareDto> {
        return safeApiCall(json) {
            shareApi.revokeShare(id).data
        }
    }

    override suspend fun getPublicShare(token: String): ApiResult<PublicShareDto> {
        return safeApiCall(json) {
            publicShareApi.getPublicShare(token)
        }
    }

    override suspend fun getPublicShareGroups(
        token: String,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<ReportGroupDto>> {
        return safeApiCall(json) {
            publicShareApi.getPublicShareGroups(
                token = token,
                cursor = cursor,
                perPage = perPage
            )
        }
    }

    companion object {
        val ALLOWED_EXPIRY_DAYS: List<Int> = listOf(1, 7, 30)
    }
}
