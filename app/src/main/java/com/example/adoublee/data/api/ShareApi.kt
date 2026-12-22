package com.example.adoublee.data.api

import com.example.adoublee.data.dto.CreateShareRequestDto
import com.example.adoublee.data.dto.CreatedShareResponseDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.DataEnvelope
import com.example.adoublee.data.dto.ShareDto
import com.example.adoublee.data.dto.UpdateShareRequestDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ShareApi {
    @GET("shares")
    suspend fun getShares(
        @Query("search") search: String? = null,
        @Query("status") status: String? = null,
        @Query("cursor") cursor: String? = null,
        @Query("per_page") perPage: Int? = 20
    ): CursorPageDto<ShareDto>

    // Response FLAT JSON: { token, url, expires_at, share }
    @POST("shares")
    suspend fun createShare(@Body request: CreateShareRequestDto): CreatedShareResponseDto

    @GET("shares/{id}")
    suspend fun getShare(@Path("id") id: Long): DataEnvelope<ShareDto>

    @PATCH("shares/{id}")
    suspend fun updateShare(
        @Path("id") id: Long,
        @Body request: UpdateShareRequestDto
    ): DataEnvelope<ShareDto>

    @POST("shares/{id}/revoke")
    suspend fun revokeShare(@Path("id") id: Long): DataEnvelope<ShareDto>
}
