package com.example.adoublee

import com.example.adoublee.util.DateFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class DateFormatterTest {

    @Test
    fun formatIsoToWib_convertsUtcAndOffsetToWib() {
        val fromUtc = DateFormatter.formatIsoToWib("2026-12-20T08:30:00Z")
        assertTrue(fromUtc.contains("20"))
        assertTrue(fromUtc.contains("2026"))
        assertTrue(fromUtc.contains("15:30 WIB"))

        val fromOffset = DateFormatter.formatIsoToWib("2026-12-20T15:30:00+07:00")
        assertTrue(fromOffset.contains("15:30 WIB"))
    }

    @Test
    fun formatIsoToWib_returnsDashForNullBlankOrInvalid() {
        assertEquals("-", DateFormatter.formatIsoToWib(null))
        assertEquals("-", DateFormatter.formatIsoToWib("   "))
        assertEquals("-", DateFormatter.formatIsoToWib("bukan-tanggal"))
    }

    @Test
    fun formatShortDate_formatsValidIsoAndHandlesInvalid() {
        val formatted = DateFormatter.formatShortDate("2026-12-20T08:30:00Z")
        assertTrue(formatted.contains("20"))
        assertTrue(formatted.contains("2026"))
        assertEquals("-", DateFormatter.formatShortDate(null))
        assertEquals("-", DateFormatter.formatShortDate("invalid"))
    }

    @Test
    fun formatEpochMillisToWib_formatsTimestampInWib() {
        // 2026-12-20T08:30:00Z == 2026-12-20T15:30:00+07:00
        val epochMillis = Instant.parse("2026-12-20T08:30:00Z").toEpochMilli()
        val formatted = DateFormatter.formatEpochMillisToWib(epochMillis)
        assertTrue(formatted.contains("20"))
        assertTrue(formatted.contains("2026"))
        assertTrue(formatted.contains("15:30 WIB"))
    }
}
