package com.example.loki.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class DocumentStorageHelper(private val context: Context) {

    private val documentsDir = File(context.filesDir, "documents").apply {
        if (!exists()) {
            mkdirs()
        }
    }

    data class ImportResult(
        val internalPath: String,
        val originalFileName: String,
        val mimeType: String,
        val sizeBytes: Long
    )

    suspend fun importDocument(uri: Uri): ImportResult {
        val contentResolver = context.contentResolver
        val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"
        
        var originalFileName = "Unknown"
        var sizeBytes = 0L

        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) {
                    originalFileName = cursor.getString(nameIndex)
                }
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                    sizeBytes = cursor.getLong(sizeIndex)
                }
            }
        }

        val extension = originalFileName.substringAfterLast('.', "")
        val internalFileName = "${UUID.randomUUID()}${if (extension.isNotEmpty()) ".$extension" else ""}"
        val internalFile = File(documentsDir, internalFileName)

        contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(internalFile).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Could not open input stream for URI: $uri")

        // If size was not available from MediaStore, get it from the copied file
        if (sizeBytes == 0L) {
            sizeBytes = internalFile.length()
        }

        return ImportResult(
            internalPath = internalFile.absolutePath,
            originalFileName = originalFileName,
            mimeType = mimeType,
            sizeBytes = sizeBytes
        )
    }
    
    suspend fun deleteDocument(internalPath: String): Boolean {
        val file = File(internalPath)
        return if (file.exists()) {
            file.delete()
        } else {
            false
        }
    }
    
    fun getFileUri(internalPath: String): Uri {
        return Uri.fromFile(File(internalPath))
    }
}
