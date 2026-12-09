package com.example.adoublee

import com.example.adoublee.util.FileHelper
import com.example.adoublee.util.FileValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileHelperTest {

    @Test
    fun validateFile_acceptsValidCsvAndXlsx() {
        assertTrue(FileHelper.validateFile("data.csv", 1024L) is FileValidationResult.Valid)
        assertTrue(FileHelper.validateFile("LAPORAN.XLSX", FileHelper.MAX_UPLOAD_BYTES) is FileValidationResult.Valid)
    }

    @Test
    fun validateFile_rejectsUnsupportedExtension() {
        val result = FileHelper.validateFile("dokumen.pdf", 2048L)
        assertTrue(result is FileValidationResult.Invalid)
        assertTrue((result as FileValidationResult.Invalid).message.contains("Format tidak didukung"))
    }

    @Test
    fun validateFile_rejectsEmptyFile() {
        val result = FileHelper.validateFile("kosong.csv", 0L)
        assertTrue(result is FileValidationResult.Invalid)
        assertTrue((result as FileValidationResult.Invalid).message.contains("kosong"))
    }

    @Test
    fun validateFile_rejectsFileOver5Mb() {
        val result = FileHelper.validateFile("besar.xlsx", FileHelper.MAX_UPLOAD_BYTES + 1L)
        assertTrue(result is FileValidationResult.Invalid)
        assertTrue((result as FileValidationResult.Invalid).message.contains("5 MB"))
    }

    @Test
    fun formatFileSize_formatsBytesKbAndMb() {
        assertEquals("512 B", FileHelper.formatFileSize(512L))
        assertEquals("2 KB", FileHelper.formatFileSize(2048L))
        assertEquals("2,0 MB", FileHelper.formatFileSize(2L * 1024L * 1024L))
    }
}
