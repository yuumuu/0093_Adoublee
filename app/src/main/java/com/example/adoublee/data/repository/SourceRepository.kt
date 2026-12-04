package com.example.adoublee.data.repository

import com.example.adoublee.data.api.ApiClient
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.SourceApi
import com.example.adoublee.data.api.safeApiCall
import com.example.adoublee.data.api.safeVoidApiCall
import com.example.adoublee.data.dto.CreateSourceLinkRequestDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.data.dto.UpdateSourceRequestDto
import kotlinx.serialization.json.Json
import okhttp3.MultipartBody

interface SourceRepository {
    suspend fun getSources(
        search: String? = null,
        type: String? = null,
        from: String? = null,
        to: String? = null,
        cursor: String? = null,
        perPage: Int = 20
    ): ApiResult<CursorPageDto<SourceDto>>

    suspend fun getSource(id: Long): ApiResult<SourceDto>
    suspend fun uploadSourceFile(filePart: MultipartBody.Part): ApiResult<SourceDto>
    suspend fun createSourceLink(sourceUrl: String): ApiResult<SourceDto>
    suspend fun renameSource(id: Long, newName: String): ApiResult<SourceDto>
    suspend fun deleteSource(id: Long): ApiResult<Unit>
}

class DefaultSourceRepository(
    private val sourceApi: SourceApi,
    private val json: Json = ApiClient.defaultJson
) : SourceRepository {

    override suspend fun getSources(
        search: String?,
        type: String?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<SourceDto>> {
        val cleanedSearch = search?.trim()?.takeIf { it.isNotEmpty() }
        return safeApiCall(json) {
            sourceApi.getSources(
                search = cleanedSearch,
                type = type,
                from = from,
                to = to,
                cursor = cursor,
                perPage = perPage
            )
        }
    }

    override suspend fun getSource(id: Long): ApiResult<SourceDto> {
        return safeApiCall(json) {
            sourceApi.getSource(id).data
        }
    }

    override suspend fun uploadSourceFile(filePart: MultipartBody.Part): ApiResult<SourceDto> {
        return safeApiCall(json) {
            sourceApi.uploadSourceFile(filePart)
        }
    }

    override suspend fun createSourceLink(sourceUrl: String): ApiResult<SourceDto> {
        return safeApiCall(json) {
            sourceApi.createSourceLink(CreateSourceLinkRequestDto(sourceUrl = sourceUrl.trim()))
        }
    }

    override suspend fun renameSource(id: Long, newName: String): ApiResult<SourceDto> {
        return safeApiCall(json) {
            sourceApi.updateSource(id, UpdateSourceRequestDto(name = newName.trim())).data
        }
    }

    override suspend fun deleteSource(id: Long): ApiResult<Unit> {
        return safeVoidApiCall(json) {
            sourceApi.deleteSource(id)
        }
    }
}
