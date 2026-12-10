package com.example.adoublee.data.api

import com.example.adoublee.data.dto.ConfigDto
import com.example.adoublee.data.dto.CreateConfigRequestDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.DataEnvelope
import com.example.adoublee.data.dto.UpdateConfigRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ConfigApi {
    @GET("configs")
    suspend fun getConfigs(
        @Query("search") search: String? = null,
        @Query("cursor") cursor: String? = null,
        @Query("per_page") perPage: Int = 20
    ): CursorPageDto<ConfigDto>

    // Flat JSON response (201 Created)
    @POST("configs")
    suspend fun createConfig(
        @Body body: CreateConfigRequestDto
    ): ConfigDto

    // Wrapped { "data": ConfigDto }
    @GET("configs/{id}")
    suspend fun getConfig(
        @Path("id") id: Long
    ): DataEnvelope<ConfigDto>

    // Wrapped { "data": ConfigDto }
    @PATCH("configs/{id}")
    suspend fun updateConfig(
        @Path("id") id: Long,
        @Body body: UpdateConfigRequestDto
    ): DataEnvelope<ConfigDto>

    @DELETE("configs/{id}")
    suspend fun deleteConfig(
        @Path("id") id: Long
    ): Response<Unit>
}
