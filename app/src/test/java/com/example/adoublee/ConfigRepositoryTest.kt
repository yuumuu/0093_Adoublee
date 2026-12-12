package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.ConfigApi
import com.example.adoublee.data.dto.ConfigDto
import com.example.adoublee.data.dto.CreateConfigRequestDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.DataEnvelope
import com.example.adoublee.data.dto.UpdateConfigRequestDto
import com.example.adoublee.data.repository.DefaultConfigRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

private class FakeConfigApi : ConfigApi {
    var lastSearch: String? = null
    var lastCreated: CreateConfigRequestDto? = null
    var lastUpdated: UpdateConfigRequestDto? = null

    override suspend fun getConfigs(
        search: String?,
        cursor: String?,
        perPage: Int
    ): CursorPageDto<ConfigDto> {
        lastSearch = search
        return CursorPageDto(
            data = listOf(ConfigDto(id = 1, name = "Cek Email", keyColumns = listOf("email"))),
            nextCursor = "cfg_2"
        )
    }

    override suspend fun createConfig(body: CreateConfigRequestDto): ConfigDto {
        lastCreated = body
        return ConfigDto(
            id = 2,
            name = body.name,
            keyColumns = body.keyColumns,
            normalizeCase = body.normalizeCase,
            normalizeTrim = body.normalizeTrim
        )
    }

    override suspend fun getConfig(id: Long): DataEnvelope<ConfigDto> {
        return DataEnvelope(ConfigDto(id = id, name = "Detail", keyColumns = listOf("id")))
    }

    override suspend fun updateConfig(
        id: Long,
        body: UpdateConfigRequestDto
    ): DataEnvelope<ConfigDto> {
        lastUpdated = body
        return DataEnvelope(
            ConfigDto(
                id = id,
                name = body.name ?: "Detail",
                keyColumns = body.keyColumns ?: emptyList(),
                normalizeCase = body.normalizeCase ?: true,
                normalizeTrim = body.normalizeTrim ?: true
            )
        )
    }

    override suspend fun deleteConfig(id: Long): Response<Unit> = Response.success(Unit)
}

class ConfigRepositoryTest {

    @Test
    fun getConfigs_trimsBlankSearchAndReturnsCursorPage() = runTest {
        val api = FakeConfigApi()
        val repository = DefaultConfigRepository(api)

        val result = repository.getConfigs(search = "   ")

        assertTrue(result is ApiResult.Success)
        assertEquals(null, api.lastSearch)
        assertEquals("cfg_2", (result as ApiResult.Success).data.nextCursor)
    }

    @Test
    fun createConfig_parsesFlatResponseAndTrimsName() = runTest {
        val api = FakeConfigApi()
        val repository = DefaultConfigRepository(api)

        val result = repository.createConfig(
            name = "  Cek NIM  ",
            keyColumns = listOf("nim"),
            normalizeCase = true,
            normalizeTrim = false
        )

        assertTrue(result is ApiResult.Success)
        assertEquals("Cek NIM", api.lastCreated?.name)
        assertEquals(false, api.lastCreated?.normalizeTrim)
    }

    @Test
    fun updateAndDeleteConfig_workWithWrappedAndVoidResponses() = runTest {
        val api = FakeConfigApi()
        val repository = DefaultConfigRepository(api)

        val updated = repository.updateConfig(
            id = 5L,
            name = "Baru",
            keyColumns = listOf("email", "nama"),
            normalizeCase = false,
            normalizeTrim = true
        )
        assertTrue(updated is ApiResult.Success)
        assertEquals("Baru", (updated as ApiResult.Success).data.name)
        assertEquals(listOf("email", "nama"), api.lastUpdated?.keyColumns)

        val deleted = repository.deleteConfig(5L)
        assertTrue(deleted is ApiResult.Success)
    }
}
