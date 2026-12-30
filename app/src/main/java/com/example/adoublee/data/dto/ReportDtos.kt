package com.example.adoublee.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReportDto(
    val id: Long,
    @SerialName("analysis_id") val analysisId: Long,
    val title: String,
    val notes: String? = null,
    val summary: String? = null,
    @SerialName("duplicate_group_count") val duplicateGroupCount: Int = 0,
    @SerialName("affected_row_count") val affectedRowCount: Int = 0,
    @SerialName("ai_model") val aiModel: String? = null,
    @SerialName("ai_generated") val aiGenerated: Boolean? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class ReportGroupDto(
    val id: Long = 0,
    @SerialName("key_value") val keyValue: String,
    @SerialName("row_numbers") val rowNumbers: List<Int> = emptyList(),
    @SerialName("row_count") val rowCount: Int = 0,
    @SerialName("match_type") val matchType: String = "exact",
    val reason: String? = null
) {
    val isAiSimilar: Boolean
        get() = matchType == "ai_similar"
}

@Serializable
data class UpdateReportRequestDto(
    val title: String? = null,
    val notes: String? = null
)
