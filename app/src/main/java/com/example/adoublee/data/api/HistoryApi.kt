package com.example.adoublee.data.api

import com.example.adoublee.data.dto.AnalysisDto
import com.example.adoublee.data.dto.CursorPageDto
import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface HistoryApi {
    @GET("history")
    suspend fun getHistory(
        @Query("source_id") sourceId: Long? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("cursor") cursor: String? = null,
        @Query("per_page") perPage: Int = 20
    ): CursorPageDto<AnalysisDto>

    // Menghapus item dari histori (hidden_at), laporan hasil analisis tidak ikut terhapus.
    @DELETE("history/{analysis}")
    suspend fun deleteHistory(@Path("analysis") analysisId: Long): Response<Unit>
}
