package com.example.adoublee.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Model error standar RFC 7807 (`application/problem+json`). */
@Serializable
data class ProblemDetails(
    val type: String? = null,
    val title: String? = null,
    val status: Int? = null,
    val detail: String? = null,
    val instance: String? = null,
    val code: String? = null,
    @SerialName("retry_after") val retryAfter: Int? = null
)

object ProblemDetailsParser {

    fun parse(rawBody: String?, httpStatus: Int, json: Json): ProblemDetails {
        if (rawBody.isNullOrBlank()) {
            return ProblemDetails(status = httpStatus)
        }
        return runCatching {
            val parsed = json.decodeFromString<ProblemDetails>(rawBody)
            if (parsed.status == null) parsed.copy(status = httpStatus) else parsed
        }.getOrElse {
            ProblemDetails(status = httpStatus)
        }
    }

    fun toUserMessage(problem: ProblemDetails): String {
        val codeMessage = when (problem.code) {
            "SOURCE_NOT_PUBLIC" ->
                "Spreadsheet tidak publik. Ubah akses ke Siapa saja yang memiliki link."
            "SOURCE_UNSUPPORTED" ->
                "Format tidak didukung. Gunakan berkas CSV atau XLSX."
            "SOURCE_LIMIT" ->
                problem.detail?.takeIf { it.isNotBlank() }
                    ?: "Ukuran berkas atau jumlah baris/kolom melebihi batas yang diizinkan."
            "AI_CONSENT_REQUIRED" ->
                "Persetujuan pemrosesan AI wajib diberikan sebelum analisis dimulai."
            "AI_QUOTA_EXCEEDED" -> {
                val waitText = problem.retryAfter?.let { " Coba lagi dalam $it detik." }.orEmpty()
                "Kuota ringkasan AI harian telah habis.$waitText"
            }
            "SHARE_NOT_AVAILABLE" -> "Tautan tidak tersedia."
            "AUTH_FAILED" ->
                problem.detail?.takeIf { it.isNotBlank() } ?: "Email atau kata sandi tidak valid."
            "CONFLICT" ->
                problem.detail?.takeIf { it.isNotBlank() }
                    ?: "Permintaan tidak dapat diproses karena data sedang digunakan."
            else -> null
        }

        if (codeMessage != null) return codeMessage
        if (!problem.detail.isNullOrBlank()) return problem.detail

        return when (problem.status) {
            401 -> "Sesi tidak valid atau telah berakhir. Silakan masuk kembali."
            403 -> "Anda tidak memiliki izin untuk melakukan tindakan ini."
            404 -> "Data tidak ditemukan."
            409 -> "Permintaan konflik dengan kondisi data saat ini."
            422 -> "Data yang dikirim tidak valid. Periksa kembali isian Anda."
            429 -> {
                val waitText = problem.retryAfter?.let { " Coba lagi dalam $it detik." }.orEmpty()
                "Terlalu banyak permintaan.$waitText"
            }
            503 -> "Layanan sedang tidak tersedia. Silakan coba beberapa saat lagi."
            else -> "Terjadi kesalahan. Silakan coba lagi."
        }
    }
}
