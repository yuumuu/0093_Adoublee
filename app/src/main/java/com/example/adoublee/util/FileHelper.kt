package com.example.adoublee.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Locale

data class PickedFileInfo(
    val uri: Uri,
    val fileName: String,
    val sizeBytes: Long,
    val mimeType: String
)

sealed interface FileValidationResult {
    data object Valid : FileValidationResult
    data class Invalid(val message: String) : FileValidationResult
}

object FileHelper {
    // Sesuai batas SRS_MOBILE_APP.md (REQ-SMB-05): maksimal 5 MB.
    const val MAX_UPLOAD_BYTES: Long = 5L * 1024L * 1024L
    val ALLOWED_EXTENSIONS: Set<String> = setOf("csv", "xlsx")

    private const val MIME_CSV = "text/csv"
    private const val MIME_XLSX =
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    val PICKER_MIME_TYPES: Array<String> = arrayOf(
        MIME_CSV,
        "text/comma-separated-values",
        MIME_XLSX,
        "text/plain",
        "application/octet-stream"
    )

    fun validateFile(fileName: String, sizeBytes: Long): FileValidationResult {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext !in ALLOWED_EXTENSIONS) {
            return FileValidationResult.Invalid(
                "Format tidak didukung. Pilih berkas CSV atau XLSX."
            )
        }
        if (sizeBytes <= 0L) {
            return FileValidationResult.Invalid(
                "Berkas kosong tidak dapat diunggah."
            )
        }
        if (sizeBytes > MAX_UPLOAD_BYTES) {
            return FileValidationResult.Invalid(
                "Ukuran berkas melebihi batas maksimal 5 MB."
            )
        }
        return FileValidationResult.Valid
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.forLanguageTag("id-ID"), "%.0f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.forLanguageTag("id-ID"), "%.1f MB", mb)
    }

    fun inspectUri(context: Context, uri: Uri): PickedFileInfo? {
        var name = "berkas"
        var size = 0L

        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) {
                    name = cursor.getString(nameIndex) ?: name
                }
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    size = cursor.getLong(sizeIndex)
                }
            }
        }

        // Fallback ukuran jika provider tidak mengembalikan OpenableColumns.SIZE
        if (size <= 0L) {
            size = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes().size.toLong()
                } ?: 0L
            }.getOrDefault(0L)
        }

        val resolvedMime = resolveUploadMimeType(
            fileName = name,
            providerMime = context.contentResolver.getType(uri)
        )
        return PickedFileInfo(
            uri = uri,
            fileName = name,
            sizeBytes = size,
            mimeType = resolvedMime
        )
    }

    fun toMultipartPart(
        context: Context,
        info: PickedFileInfo,
        partName: String = "file"
    ): MultipartBody.Part? {
        val bytes = runCatching {
            context.contentResolver.openInputStream(info.uri)?.use { it.readBytes() }
        }.getOrNull() ?: return null

        val requestBody = bytes.toRequestBody(info.mimeType.toMediaType())
        return MultipartBody.Part.createFormData(partName, info.fileName, requestBody)
    }

    private fun resolveUploadMimeType(fileName: String, providerMime: String?): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (ext) {
            "csv" -> MIME_CSV
            "xlsx" -> MIME_XLSX
            else -> providerMime ?: "application/octet-stream"
        }
    }
}
