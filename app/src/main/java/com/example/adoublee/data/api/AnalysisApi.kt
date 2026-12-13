package com.example.adoublee.data.api

import com.example.adoublee.data.dto.AnalysisDto
import com.example.adoublee.data.dto.CreateAnalysisRequestDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.DataEnvelope
import com.example.adoublee.data.dto.UpdateAnalysisRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AnalysisApi {
    @GET("analyses")
    suspend fun getAnalyses(
        @Query("status") status: String? = null,
        @Query("source_id") sourceId: Long? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("cursor") cursor: String? = null,
        @Query("per_page") perPage: Int = 20
    ): CursorPageDto<AnalysisDto>

    // Flat JSON response (202 Accepted)
    @POST("analyses")
    suspend fun createAnalysis(
        @Body body: CreateAnalysisRequestDto
    ): AnalysisDto

    // Wrapped { "data": AnalysisDto }
    @GET("analyses/{id}")
    suspend fun getAnalysis(
        @Path("id") id: Long
    ): DataEnvelope<AnalysisDto>

    // Wrapped { "data": AnalysisDto } atau 409 jika sedang processing
    @PATCH("analyses/{id}")
    suspend fun updateAnalysis(
        @Path("id") id: Long,
        @Body body: UpdateAnalysisRequestDto
    ): DataEnvelope<AnalysisDto>

    // 204 No Content atau 409 jika sedang processing
    @DELETE("analyses/{id}")
    suspend fun deleteAnalysis(
        @Path("id") id: Long
    ): Response<Unit>

    // Flat JSON response (202 Accepted), 409 jika bukan failed, 429 jika kuota AI habis
    @POST("analyses/{id}/retry")
    suspend fun retryAnalysis(
        @Path("id") id: Long
    ): AnalysisDto
}
