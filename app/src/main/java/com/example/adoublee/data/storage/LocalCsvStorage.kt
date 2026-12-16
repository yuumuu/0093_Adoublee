package com.example.adoublee.data.storage

import android.content.Context
import java.io.File
import java.util.Locale

data class ExportedCsvFile(
    val fileName: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long
)

interface CsvFileStore {
    fun saveCsv(reportId: Long, reportTitle: String, csvBytes: ByteArray): ExportedCsvFile
    fun listExportedFiles(): List<ExportedCsvFile>
    fun readCsvRows(fileName: String, maxRows: Int = 200): List<List<String>>
    fun deleteExportedFile(fileName: String): Boolean
    fun getFile(fileName: String): File?
}

/**
 * Menyimpan dan membaca ulang berkas CSV ekspor laporan di penyimpanan internal aplikasi
 * agar dapat dibuka tanpa koneksi internet (tanpa Room, tanpa library parsing pihak ketiga).
 */
class LocalCsvStorage(
    private val exportsDir: File
) : CsvFileStore {

    constructor(context: Context) : this(File(context.filesDir, EXPORTS_DIR_NAME))

    override fun saveCsv(reportId: Long, reportTitle: String, csvBytes: ByteArray): ExportedCsvFile {
        if (!exportsDir.exists()) {
            exportsDir.mkdirs()
        }
        val slug = sanitizeSlug(reportTitle)
        val fileName = "laporan_${reportId}_${slug}.csv"
        val target = File(exportsDir, fileName)
        target.writeBytes(csvBytes)
        return ExportedCsvFile(
            fileName = target.name,
            sizeBytes = target.length(),
            lastModifiedMillis = target.lastModified()
        )
    }

    override fun listExportedFiles(): List<ExportedCsvFile> {
        if (!exportsDir.exists()) return emptyList()
        return exportsDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("csv", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                ExportedCsvFile(
                    fileName = file.name,
                    sizeBytes = file.length(),
                    lastModifiedMillis = file.lastModified()
                )
            }
            .orEmpty()
    }

    override fun readCsvRows(fileName: String, maxRows: Int): List<List<String>> {
        val file = getFile(fileName) ?: return emptyList()
        val rows = mutableListOf<List<String>>()
        file.bufferedReader(Charsets.UTF_8).useLines { lines ->
            for (line in lines) {
                if (line.isBlank()) continue
                rows.add(parseCsvLine(line))
                if (rows.size >= maxRows) break
            }
        }
        return rows
    }

    override fun deleteExportedFile(fileName: String): Boolean {
        val file = getFile(fileName) ?: return false
        return file.delete()
    }

    override fun getFile(fileName: String): File? {
        // Cegah path traversal dengan hanya mengambil nama berkas dasar.
        val safeName = File(fileName).name
        if (safeName.isBlank()) return null
        val file = File(exportsDir, safeName)
        return file.takeIf { it.exists() && it.isFile }
    }

    private fun sanitizeSlug(title: String): String {
        val cleaned = title.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(32)
        return cleaned.ifBlank { "duplikat" }
    }

    internal fun parseCsvLine(line: String): List<String> {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    fields.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        fields.add(current.toString())
        return fields
    }

    companion object {
        private const val EXPORTS_DIR_NAME = "exports"
    }
}
