package com.example.adoublee.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SourceDto(
    val id: Long,
    val type: String,
    val name: String,
    @SerialName("original_name") val originalName: String? = null,
    @SerialName("storage_path") val storagePath: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
    @SerialName("sheet_gid") val sheetGid: String? = null,
    val columns: List<String> = emptyList(),
    @SerialName("row_count") val rowCount: Int = 0,
    val status: String = "ready",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class CreateSourceLinkRequestDto(
    @SerialName("source_url") val sourceUrl: String
)

@Serializable
data class UpdateSourceRequestDto(
    val name: String
)
