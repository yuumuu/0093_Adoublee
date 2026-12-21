package com.example.adoublee

import com.example.adoublee.data.storage.LocalCsvStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalCsvStorageTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun saveListReadAndDelete_roundTripsCsvLocally() {
        val storage = LocalCsvStorage(tempFolder.newFolder("exports"))
        val csv = """
            key_value,row_count,row_numbers
            "budi, jr@example.com",2,"2, 5"
            siti@example.com,3,"1, 4, 9"
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val saved = storage.saveCsv(reportId = 7L, reportTitle = "Cek Email Pelanggan!", csvBytes = csv)
        assertTrue(saved.fileName.startsWith("laporan_7_"))
        assertTrue(saved.fileName.endsWith(".csv"))

        val listed = storage.listExportedFiles()
        assertEquals(1, listed.size)
        assertEquals(saved.fileName, listed.first().fileName)

        val rows = storage.readCsvRows(saved.fileName)
        assertEquals(3, rows.size)
        assertEquals(listOf("key_value", "row_count", "row_numbers"), rows[0])
        assertEquals("budi, jr@example.com", rows[1][0])
        assertEquals("2, 5", rows[1][2])

        assertNotNull(storage.getFile(saved.fileName))
        assertTrue(storage.deleteExportedFile(saved.fileName))
        assertTrue(storage.listExportedFiles().isEmpty())
    }

    @Test
    fun getFile_blocksPathTraversal() {
        val storage = LocalCsvStorage(tempFolder.newFolder("exports_safe"))
        assertNull(storage.getFile("../../etc/passwd"))
    }
}
