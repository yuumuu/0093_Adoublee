package com.example.adoublee

import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.adoublee.ui.components.parseFormattedSummary
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportSummaryFormatterTest {

    @Test
    fun parseFormattedSummary_convertsHeadingsBulletsBoldAndItalic() {
        val raw = """
            ### Ringkasan Temuan
            *   **Total Data:** 239 baris.
            *   Terdeteksi *2 kelompok* duplikat.
            - Periksa baris 51 dan 54.
        """.trimIndent()

        val result = parseFormattedSummary(raw)
        val plain = result.text

        assertFalse(plain.contains("###"))
        assertFalse(plain.contains("**"))
        assertTrue(plain.contains("Ringkasan Temuan"))
        assertTrue(plain.contains("• Total Data: 239 baris."))
        assertTrue(plain.contains("• Terdeteksi 2 kelompok duplikat."))
        assertTrue(plain.contains("• Periksa baris 51 dan 54."))
        assertTrue(result.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
        assertTrue(result.spanStyles.any { it.item.fontStyle == FontStyle.Italic })
    }
}
