package com.example.adoublee.data.repository

import com.example.adoublee.data.api.ApiClient
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.ReportApi
import com.example.adoublee.data.api.safeApiCall
import com.example.adoublee.data.api.safeVoidApiCall
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.ReportDto
import com.example.adoublee.data.dto.ReportGroupDto
import com.example.adoublee.data.dto.UpdateReportRequestDto
import com.example.adoublee.data.storage.CsvFileStore
import com.example.adoublee.data.storage.ExportedCsvFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.File

interface ReportRepository {
    suspend fun getReports(
        search: String? = null,
        from: String? = null,
        to: String? = null,
        cursor: String? = null,
        perPage: Int = 20
    ): ApiResult<CursorPageDto<ReportDto>>

    suspend fun getReport(id: Long): ApiResult<ReportDto>
    suspend fun updateReport(id: Long, title: String?, notes: String?): ApiResult<ReportDto>
    suspend fun deleteReport(id: Long): ApiResult<Unit>

    suspend fun getReportGroups(
        reportId: Long,
        cursor: String? = null,
        perPage: Int = 20
    ): ApiResult<CursorPageDto<ReportGroupDto>>

    suspend fun exportReportCsv(reportId: Long, reportTitle: String): ApiResult<ExportedCsvFile>
    fun listLocalExports(): List<ExportedCsvFile>
    fun readLocalCsvRows(fileName: String): List<List<String>>
    fun deleteLocalExport(fileName: String): Boolean
    fun getLocalExportFile(fileName: String): File?
}

class DefaultReportRepository(
    private val reportApi: ReportApi,
    private val csvFileStore: CsvFileStore,
    private val json: Json = ApiClient.defaultJson
) : ReportRepository {

    override suspend fun getReports(
        search: String?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<ReportDto>> {
        val cleanedSearch = search?.trim()?.takeIf { it.isNotEmpty() }
        return safeApiCall(json) {
            reportApi.getReports(
                search = cleanedSearch,
                from = from,
                to = to,
                cursor = cursor,
                perPage = perPage
            )
        }
    }

    override suspend fun getReport(id: Long): ApiResult<ReportDto> {
        return safeApiCall(json) {
            reportApi.getReport(id).data
        }
    }

    override suspend fun updateReport(
        id: Long,
        title: String?,
        notes: String?
    ): ApiResult<ReportDto> {
        return safeApiCall(json) {
            reportApi.updateReport(
                id = id,
                body = UpdateReportRequestDto(
                    title = title?.trim()?.takeIf { it.isNotEmpty() },
                    notes = notes?.trim()
                )
            ).data
        }
    }

    override suspend fun deleteReport(id: Long): ApiResult<Unit> {
        return safeVoidApiCall(json) {
            reportApi.deleteReport(id)
        }
    }

    override suspend fun getReportGroups(
        reportId: Long,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<ReportGroupDto>> {
        return safeApiCall(json) {
            reportApi.getReportGroups(
                id = reportId,
                cursor = cursor,
                perPage = perPage
            )
        }
    }

    override suspend fun exportReportCsv(
        reportId: Long,
        reportTitle: String
    ): ApiResult<ExportedCsvFile> {
        return safeApiCall(json) {
            val response = reportApi.exportReportCsv(id = reportId, format = "csv")
            if (!response.isSuccessful) {
                throw HttpException(response)
            }
            val bytes = response.body()?.bytes() ?: ByteArray(0)
            withContext(Dispatchers.IO) {
                csvFileStore.saveCsv(
                    reportId = reportId,
                    reportTitle = reportTitle,
                    csvBytes = bytes
                )
            }
        }
    }

    override fun listLocalExports(): List<ExportedCsvFile> = csvFileStore.listExportedFiles()

    override fun readLocalCsvRows(fileName: String): List<List<String>> {
        return csvFileStore.readCsvRows(fileName)
    }

    override fun deleteLocalExport(fileName: String): Boolean {
        return csvFileStore.deleteExportedFile(fileName)
    }

    override fun getLocalExportFile(fileName: String): File? {
        return csvFileStore.getFile(fileName)
    }
}
