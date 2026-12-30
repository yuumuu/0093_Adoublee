package com.example.adoublee.util

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatter {
    private val wibZone: ZoneId = ZoneId.of("Asia/Jakarta")
    private val idLocale: Locale = Locale.forLanguageTag("id-ID")
    private val dateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", idLocale)
    private val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy", idLocale)

    fun formatIsoToWib(isoString: String?): String {
        val instant = parseInstant(isoString) ?: return "-"
        return "${instant.atZone(wibZone).format(dateTimeFormatter)} WIB"
    }

    fun formatShortDate(isoString: String?): String {
        val instant = parseInstant(isoString) ?: return "-"
        return instant.atZone(wibZone).format(shortDateFormatter)
    }

    fun formatEpochMillisToWib(epochMillis: Long): String {
        return "${Instant.ofEpochMilli(epochMillis).atZone(wibZone).format(dateTimeFormatter)} WIB"
    }

    private fun parseInstant(isoString: String?): Instant? {
        if (isoString.isNullOrBlank()) return null
        return runCatching { Instant.parse(isoString) }
            .recoverCatching { OffsetDateTime.parse(isoString).toInstant() }
            .getOrNull()
    }
}
