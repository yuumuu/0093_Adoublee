package com.example.adoublee.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ConfigDto(
    val id: Long,
    val name: String,
    @SerialName("key_columns") val keyColumns: List<String> = emptyList(),
    @SerialName("normalize_case") val normalizeCase: Boolean = true,
    @SerialName("normalize_trim") val normalizeTrim: Boolean = true,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class CreateConfigRequestDto(
    val name: String,
    @SerialName("key_columns") val keyColumns: List<String>,
    @SerialName("normalize_case") val normalizeCase: Boolean = true,
    @SerialName("normalize_trim") val normalizeTrim: Boolean = true
)

@Serializable
data class UpdateConfigRequestDto(
    val name: String? = null,
    @SerialName("key_columns") val keyColumns: List<String>? = null,
    @SerialName("normalize_case") val normalizeCase: Boolean? = null,
    @SerialName("normalize_trim") val normalizeTrim: Boolean? = null
)
