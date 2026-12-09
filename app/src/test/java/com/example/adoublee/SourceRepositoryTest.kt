package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.SourceApi
import com.example.adoublee.data.dto.CreateSourceLinkRequestDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.DataEnvelope
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.data.dto.UpdateSourceRequestDto
import com.example.adoublee.data.repository.DefaultSourceRepository
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

private class FakeSourceApi : SourceApi {
    var sourcesPage = CursorPageDto(
        data = listOf(
            SourceDto(id = 1, type = "file", name = "Pelanggan", columns = listOf("email"), rowCount = 10)
        ),
        nextCursor = "cursor_2"
    )
    var deleteResponse: Response<Unit> = Response.success(Unit)
    var lastSearch: String? = null
    var lastType: String? = null

    override suspend fun getSources(
        search: String?,
        type: String?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): CursorPageDto<SourceDto> {
        lastSearch = search
        lastType = type
        return sourcesPage
    }

    override suspend fun uploadSourceFile(file: MultipartBody.Part): SourceDto {
        return SourceDto(id = 2, type = "file", name = "upload.csv", columns = listOf("id"), rowCount = 5)
    }

    override suspend fun createSourceLink(body: CreateSourceLinkRequestDto): SourceDto {
        return SourceDto(
            id = 3,
            type = "link",
            name = "Google Sheet",
            sourceUrl = body.sourceUrl,
            columns = listOf("nama", "email"),
            rowCount = 50
        )
    }

    override suspend fun getSource(id: Long): DataEnvelope<SourceDto> {
        return DataEnvelope(
            SourceDto(id = id, type = "file", name = "Detail", columns = listOf("id", "nama"), rowCount = 20)
        )
    }

    override suspend fun updateSource(id: Long, body: UpdateSourceRequestDto): DataEnvelope<SourceDto> {
        return DataEnvelope(
            SourceDto(id = id, type = "file", name = body.name, columns = listOf("id"), rowCount = 20)
        )
    }

    override suspend fun deleteSource(id: Long): Response<Unit> = deleteResponse
}

class SourceRepositoryTest {

    @Test
    fun getSources_trimsBlankSearchAndReturnsCursorPage() = runTest {
        val api = FakeSourceApi()
        val repository = DefaultSourceRepository(api)

        val result = repository.getSources(search = "   ", type = "file")

        assertTrue(result is ApiResult.Success)
        assertEquals(null, api.lastSearch)
        assertEquals("file", api.lastType)
        assertEquals("cursor_2", (result as ApiResult.Success).data.nextCursor)
    }

    @Test
    fun createSourceLink_parsesFlatResponse() = runTest {
        val repository = DefaultSourceRepository(FakeSourceApi())

        val result = repository.createSourceLink("https://docs.google.com/spreadsheets/d/abc/edit")

        assertTrue(result is ApiResult.Success)
        assertEquals(3L, (result as ApiResult.Success).data.id)
        assertEquals("link", result.data.type)
    }

    @Test
    fun getSourceAndRename_parseWrappedEnvelope() = runTest {
        val repository = DefaultSourceRepository(FakeSourceApi())

        val detail = repository.getSource(10L)
        assertTrue(detail is ApiResult.Success)
        assertEquals(10L, (detail as ApiResult.Success).data.id)

        val renamed = repository.renameSource(10L, "  Nama Baru  ")
        assertTrue(renamed is ApiResult.Success)
        assertEquals("Nama Baru", (renamed as ApiResult.Success).data.name)
    }

    @Test
    fun deleteSource_parses409ConflictProblemDetails() = runTest {
        val api = FakeSourceApi().apply {
            val body = """{"status":409,"code":"CONFLICT","detail":"Sumber sedang dipakai analisis berjalan."}"""
                .toResponseBody("application/problem+json".toMediaType())
            deleteResponse = Response.error(409, body)
        }
        val repository = DefaultSourceRepository(api)

        val result = repository.deleteSource(1L)

        assertTrue(result is ApiResult.Error)
        val err = result as ApiResult.Error
        assertEquals(409, err.httpStatus)
        assertEquals("CONFLICT", err.code)
        assertTrue(err.message.contains("sedang dipakai"))
    }
}
