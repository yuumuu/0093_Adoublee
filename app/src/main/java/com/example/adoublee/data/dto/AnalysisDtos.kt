package com.example.adoublee.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AnalysisDto(
    val id: Long,
    @SerialName("source_id") val sourceId: Long? = null,
    @SerialName("config_id") val configId: Long? = null,
    val label: String? = null,
    val context: String? = null,
    val status: String = "queued",
    @SerialName("ai_status") val aiStatus: String = "pending",
    @SerialName("ai_error") val aiError: String? = null,
    @SerialName("ai_retry_after_at") val aiRetryAfterAt: String? = null,
    @SerialName("ai_consent_at") val aiConsentAt: String? = null,
    @SerialName("error_message") val errorMessage: String? = null,
    @SerialName("hidden_at") val hiddenAt: String? = null,
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("finished_at") val finishedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
) {
    val isDetectionInProgress: Boolean
        get() = status == "queued" || status == "processing"

    val shouldKeepPolling: Boolean
        get() = isDetectionInProgress || (status == "done" && aiStatus == "pending")

    val canRetrySummary: Boolean
        get() = status == "done" && (aiStatus == "failed" || aiStatus == "quota_exceeded")
}

@Serializable
data class CreateAnalysisRequestDto(
    @SerialName("source_id") val sourceId: Long,
    @SerialName("config_id") val configId: Long,
    @SerialName("ai_consent") val aiConsent: Boolean,
    val context: String? = null
)

@Serializable
data class UpdateAnalysisRequestDto(
    val label: String? = null,
    @SerialName("config_id") val configId: Long? = null
)
