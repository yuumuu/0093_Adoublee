package com.example.adoublee.data.api

import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.PublicShareDto
import com.example.adoublee.data.dto.ReportGroupDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoint publik (tanpa Authorization header) untuk Penampil Tamu.
 */
interface PublicShareApi {
    // Response FLAT JSON: { title, summary, ai_generated, duplicate_group_count, affected_row_count, groups, notes }
    @GET("public/shares/{token}")
    suspend fun getPublicShare(@Path("token") token: String): PublicShareDto

    @GET("public/shares/{token}/groups")
    suspend fun getPublicShareGroups(
        @Path("token") token: String,
        @Query("cursor") cursor: String? = null,
        @Query("per_page") perPage: Int? = 20
    ): CursorPageDto<ReportGroupDto>
}
