package com.example.adoublee

import com.example.adoublee.data.api.ApiClient
import com.example.adoublee.data.api.ProblemDetails
import com.example.adoublee.data.api.ProblemDetailsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProblemDetailsTest {

    private val json = ApiClient.defaultJson

    @Test
    fun parse_readsDetailCodeAndRetryAfter() {
        val raw = """
            {
              "type": "https://adoublee.api/problems/ai-quota",
              "title": "Too Many Requests",
              "status": 429,
              "detail": "Kuota habis.",
              "code": "AI_QUOTA_EXCEEDED",
              "retry_after": 120
            }
        """.trimIndent()

        val problem = ProblemDetailsParser.parse(raw, httpStatus = 429, json = json)
        assertEquals(429, problem.status)
        assertEquals("AI_QUOTA_EXCEEDED", problem.code)
        assertEquals(120, problem.retryAfter)

        val message = ProblemDetailsParser.toUserMessage(problem)
        assertTrue(message.contains("120 detik"))
    }

    @Test
    fun toUserMessage_mapsKnownSrsCodes() {
        assertEquals(
            "Spreadsheet tidak publik. Ubah akses ke Siapa saja yang memiliki link.",
            ProblemDetailsParser.toUserMessage(ProblemDetails(status = 422, code = "SOURCE_NOT_PUBLIC"))
        )
        assertEquals(
            "Tautan tidak tersedia.",
            ProblemDetailsParser.toUserMessage(ProblemDetails(status = 404, code = "SHARE_NOT_AVAILABLE"))
        )
        assertEquals(
            "Persetujuan pemrosesan AI wajib diberikan sebelum analisis dimulai.",
            ProblemDetailsParser.toUserMessage(ProblemDetails(status = 422, code = "AI_CONSENT_REQUIRED"))
        )
    }

    @Test
    fun parse_handlesMalformedBodyAndUsesStatusFallback() {
        val problem = ProblemDetailsParser.parse("not-json", httpStatus = 503, json = json)
        assertEquals(503, problem.status)
        assertTrue(ProblemDetailsParser.toUserMessage(problem).contains("tidak tersedia"))
        assertTrue(ProblemDetailsParser.toUserMessage(ProblemDetails(status = 401)).contains("Sesi"))
        assertTrue(ProblemDetailsParser.toUserMessage(ProblemDetails(status = 403)).contains("izin"))
        assertTrue(ProblemDetailsParser.toUserMessage(ProblemDetails(status = 404)).contains("tidak ditemukan"))
        assertTrue(ProblemDetailsParser.toUserMessage(ProblemDetails(status = 409)).contains("konflik"))
        assertTrue(ProblemDetailsParser.toUserMessage(ProblemDetails(status = 422)).contains("tidak valid"))
        assertTrue(ProblemDetailsParser.toUserMessage(ProblemDetails(status = 429)).contains("Terlalu banyak"))
    }
}
