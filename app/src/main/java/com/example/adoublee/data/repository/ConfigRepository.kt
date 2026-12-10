package com.example.adoublee.data.repository

import com.example.adoublee.data.api.ApiClient
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.ConfigApi
import com.example.adoublee.data.api.safeApiCall
import com.example.adoublee.data.api.safeVoidApiCall
import com.example.adoublee.data.dto.ConfigDto
import com.example.adoublee.data.dto.CreateConfigRequestDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.UpdateConfigRequestDto
import kotlinx.serialization.json.Json

interface ConfigRepository {
    suspend fun getConfigs(
        search: String? = null,
        cursor: String? = null,
        perPage: Int = 20
    ): ApiResult<CursorPageDto<ConfigDto>>

    suspend fun getConfig(id: Long): ApiResult<ConfigDto>

    suspend fun createConfig(
        name: String,
        keyColumns: List<String>,
        normalizeCase: Boolean,
        normalizeTrim: Boolean
    ): ApiResult<ConfigDto>

    suspend fun updateConfig(
        id: Long,
        name: String,
        keyColumns: List<String>,
        normalizeCase: Boolean,
        normalizeTrim: Boolean
    ): ApiResult<ConfigDto>

    suspend fun deleteConfig(id: Long): ApiResult<Unit>
}

class DefaultConfigRepository(
    private val configApi: ConfigApi,
    private val json: Json = ApiClient.defaultJson
) : ConfigRepository {

    override suspend fun getConfigs(
        search: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<ConfigDto>> {
        val cleanedSearch = search?.trim()?.takeIf { it.isNotEmpty() }
        return safeApiCall(json) {
            configApi.getConfigs(
                search = cleanedSearch,
                cursor = cursor,
                perPage = perPage
            )
        }
    }

    override suspend fun getConfig(id: Long): ApiResult<ConfigDto> {
        return safeApiCall(json) {
            configApi.getConfig(id).data
        }
    }

    override suspend fun createConfig(
        name: String,
        keyColumns: List<String>,
        normalizeCase: Boolean,
        normalizeTrim: Boolean
    ): ApiResult<ConfigDto> {
        return safeApiCall(json) {
            configApi.createConfig(
                CreateConfigRequestDto(
                    name = name.trim(),
                    keyColumns = keyColumns,
                    normalizeCase = normalizeCase,
                    normalizeTrim = normalizeTrim
                )
            )
        }
    }

    override suspend fun updateConfig(
        id: Long,
        name: String,
        keyColumns: List<String>,
        normalizeCase: Boolean,
        normalizeTrim: Boolean
    ): ApiResult<ConfigDto> {
        return safeApiCall(json) {
            configApi.updateConfig(
                id = id,
                body = UpdateConfigRequestDto(
                    name = name.trim(),
                    keyColumns = keyColumns,
                    normalizeCase = normalizeCase,
                    normalizeTrim = normalizeTrim
                )
            ).data
        }
    }

    override suspend fun deleteConfig(id: Long): ApiResult<Unit> {
        return safeVoidApiCall(json) {
            configApi.deleteConfig(id)
        }
    }
}
