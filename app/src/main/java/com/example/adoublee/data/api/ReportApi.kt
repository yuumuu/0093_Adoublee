package com.example.adoublee.data.api

import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.DataEnvelope
import com.example.adoublee.data.dto.ReportDto
import com.example.adoublee.data.dto.ReportGroupDto
import com.example.adoublee.data.dto.UpdateReportRequestDto
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.Query

interface ReportApi {
    @GET("reports")
    suspend fun getReports(
        @Query("search") search: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("cursor") cursor: String? = null,
        @Query("per_page") perPage: Int = 20
    ): CursorPageDto<ReportDto>

    @GET("reports/{id}")
    suspend fun getReport(
        @Path("id") id: Long
    ): DataEnvelope<ReportDto>

    @PATCH("reports/{id}")
    suspend fun updateReport(
        @Path("id") id: Long,
        @Body body: UpdateReportRequestDto
    ): DataEnvelope<ReportDto>

    @DELETE("reports/{id}")
    suspend fun deleteReport(
        @Path("id") id: Long
    ): Response<Unit>

    @GET("reports/{id}/groups")
    suspend fun getReportGroups(
        @Path("id") id: Long,
        @Query("cursor") cursor: String? = null,
        @Query("per_page") perPage: Int = 20
    ): CursorPageDto<ReportGroupDto>

    @GET("reports/{id}/export")
    suspend fun exportReportCsv(
        @Path("id") id: Long,
        @Query("format") format: String = "csv"
    ): Response<ResponseBody>
}
