package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.ReportApi
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.DataEnvelope
import com.example.adoublee.data.dto.ReportDto
import com.example.adoublee.data.dto.ReportGroupDto
import com.example.adoublee.data.dto.UpdateReportRequestDto
import com.example.adoublee.data.repository.DefaultReportRepository
import com.example.adoublee.data.storage.LocalCsvStorage
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Response

private class FakeReportApi : ReportApi {
    override suspend fun getReports(
        search: String?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): CursorPageDto<ReportDto> {
        return CursorPageDto(
            data = listOf(ReportDto(id = 1, analysisId = 1, title = "Laporan 1")),
            nextCursor = "rep_2"
        )
    }

    override suspend fun getReport(id: Long): DataEnvelope<ReportDto> {
        return DataEnvelope(
            ReportDto(id = id, analysisId = id, title = "Laporan $id", duplicateGroupCount = 2, affectedRowCount = 5)
        )
    }

    override suspend fun updateReport(id: Long, body: UpdateReportRequestDto): DataEnvelope<ReportDto> {
        return DataEnvelope(
            ReportDto(id = id, analysisId = id, title = body.title ?: "Laporan", notes = body.notes)
        )
    }

    override suspend fun deleteReport(id: Long): Response<Unit> = Response.success(Unit)

    override suspend fun getReportGroups(
        id: Long,
        cursor: String?,
        perPage: Int
    ): CursorPageDto<ReportGroupDto> {
        return CursorPageDto(
            data = listOf(ReportGroupDto(id = 1, keyValue = "a@b.com", rowNumbers = listOf(2, 4), rowCount = 2)),
            nextCursor = "grp_2"
        )
    }

    override suspend fun exportReportCsv(id: Long, format: String): Response<ResponseBody> {
        val body = "key_value,row_count,row_numbers\na@b.com,2,\"2,4\""
            .toResponseBody("text/csv".toMediaType())
        return Response.success(body)
    }
}

class ReportRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun exportReportCsv_savesFileToLocalStorageAndCanBeReadBack() = runTest {
        val storage = LocalCsvStorage(tempFolder.newFolder("csv_repo"))
        val repository = DefaultReportRepository(FakeReportApi(), storage)

        val result = repository.exportReportCsv(reportId = 3L, reportTitle = "Duplikat Email")
        assertTrue(result is ApiResult.Success)
        val exported = (result as ApiResult.Success).data

        val rows = repository.readLocalCsvRows(exported.fileName)
        assertEquals(2, rows.size)
        assertEquals("a@b.com", rows[1][0])
    }

    @Test
    fun updateAndDeleteReport_workAsExpected() = runTest {
        val storage = LocalCsvStorage(tempFolder.newFolder("csv_crud"))
        val repository = DefaultReportRepository(FakeReportApi(), storage)

        val updated = repository.updateReport(3L, "  Judul Baru  ", "Catatan")
        assertTrue(updated is ApiResult.Success)
        assertEquals("Judul Baru", (updated as ApiResult.Success).data.title)

        val deleted = repository.deleteReport(3L)
        assertTrue(deleted is ApiResult.Success)
    }
}
