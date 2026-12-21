package com.example.adoublee.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ShareDto(
    val id: Long,
    @SerialName("report_id") val reportId: Long,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("revoked_at") val revokedAt: String? = null,
    @SerialName("is_active") val isActive: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
) {
    val statusKey: String
        get() = when {
            revokedAt != null -> STATUS_REVOKED
            isActive -> STATUS_ACTIVE
            else -> STATUS_EXPIRED
        }

    companion object {
        const val STATUS_ACTIVE = "active"
        const val STATUS_EXPIRED = "expired"
        const val STATUS_REVOKED = "revoked"
    }
}

@Serializable
data class CreateShareRequestDto(
    @SerialName("report_id") val reportId: Long,
    @SerialName("expires_in_days") val expiresInDays: Int
)

@Serializable
data class UpdateShareRequestDto(
    @SerialName("expires_in_days") val expiresInDays: Int
)

/**
 * Response FLAT JSON dari POST /api/v1/shares (201 Created).
 * Token plain hanya dikembalikan sekali saat pembuatan.
 */
@Serializable
data class CreatedShareResponseDto(
    val token: String,
    val url: String,
    @SerialName("expires_at") val expiresAt: String? = null,
    val share: ShareDto
) {
    val deepLinkUrl: String
        get() = "adoublee://share/$token"
}

/**
 * Response FLAT JSON dari GET /api/v1/public/shares/{token} (200 OK).
 * Disiapkan untuk layar Penampil Tamu (Fase 8).
 */
@Serializable
data class PublicShareDto(
    val title: String,
    val summary: String? = null,
    @SerialName("ai_generated") val aiGenerated: Boolean? = null,
    @SerialName("duplicate_group_count") val duplicateGroupCount: Int = 0,
    @SerialName("affected_row_count") val affectedRowCount: Int = 0,
    val groups: List<ReportGroupDto> = emptyList(),
    val notes: String? = null
)
