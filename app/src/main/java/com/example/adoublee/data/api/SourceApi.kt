package com.example.adoublee.data.api

import com.example.adoublee.data.dto.CreateSourceLinkRequestDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.DataEnvelope
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.data.dto.UpdateSourceRequestDto
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface SourceApi {
    @GET("sources")
    suspend fun getSources(
        @Query("search") search: String? = null,
        @Query("type") type: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("cursor") cursor: String? = null,
        @Query("per_page") perPage: Int = 20
    ): CursorPageDto<SourceDto>

    // Flat JSON response (201 Created)
    @Multipart
    @POST("sources")
    suspend fun uploadSourceFile(
        @Part file: MultipartBody.Part
    ): SourceDto

    // Flat JSON response (201 Created)
    @POST("sources")
    suspend fun createSourceLink(
        @Body body: CreateSourceLinkRequestDto
    ): SourceDto

    // Wrapped { "data": SourceDto }
    @GET("sources/{id}")
    suspend fun getSource(
        @Path("id") id: Long
    ): DataEnvelope<SourceDto>

    // Wrapped { "data": SourceDto }
    @PATCH("sources/{id}")
    suspend fun updateSource(
        @Path("id") id: Long,
        @Body body: UpdateSourceRequestDto
    ): DataEnvelope<SourceDto>

    // 204 No Content atau 409 Conflict jika ada analisis aktif
    @DELETE("sources/{id}")
    suspend fun deleteSource(
        @Path("id") id: Long
    ): Response<Unit>
}
