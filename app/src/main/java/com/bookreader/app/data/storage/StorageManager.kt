package com.bookreader.app.data.storage

import android.app.Activity
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StorageManager @Inject constructor(
    @Suppress("UNUSED_PARAMETER") private val context: Context
) {
    
    private val contentResolver: ContentResolver = context.contentResolver
    
    // Check available storage space
    suspend fun getAvailableSpace(): StorageInfo = withContext(Dispatchers.IO) {
        val statFs = StatFs(Environment.getDataDirectory().absolutePath)
        val totalBytes = statFs.totalBytes
        val availableBytes = statFs.availableBytes
        val freeBytes = statFs.freeBytes
        
        // Also check external storage
        val externalStatFs = StatFs(Environment.getExternalStorageDirectory().absolutePath)
        val externalTotal = externalStatFs.totalBytes
        val externalAvailable = externalStatFs.availableBytes
        
        StorageInfo(
            internalTotal = totalBytes,
            internalAvailable = availableBytes,
            internalFree = freeBytes,
            externalTotal = externalTotal,
            externalAvailable = externalAvailable,
            isLowSpace = availableBytes < 100_000_000 // 100MB threshold
        )
    }
    
    data class StorageInfo(
        val internalTotal: Long,
        val internalAvailable: Long,
        val internalFree: Long,
        val externalTotal: Long,
        val externalAvailable: Long,
        val isLowSpace: Boolean,
    ) {
        val totalAvailable: Long
            get() = internalAvailable + externalAvailable
        
        fun formatBytes(bytes: Long): String {
            return when {
                bytes >= 1_000_000_000 -> "${bytes / 1_000_000_000} GB"
                bytes >= 1_000_000 -> "${bytes / 1_000_000} MB"
                bytes >= 1_000 -> "${bytes / 1_000} KB"
                else -> "$bytes B"
            }
        }
    }
    
    // Import book file using SAF (Storage Access Framework)
    suspend fun importBookFile(activity: Activity, callback: (Uri?) -> Unit) {
        // This will be called from the UI layer with ActivityResultLauncher
        // The actual file picking is done via ActivityResultContracts.OpenDocument
    }
    
    // Save imported book to app-specific storage
    suspend fun saveBookFile(sourceUri: Uri, bookId: Long, format: String): Uri? = withContext(Dispatchers.IO) {
        val inputStream = contentResolver.openInputStream(sourceUri) ?: return@withContext null
        
        try {
            val fileName = "book_${bookId}.${format.toLowerCase()}"
            val outputFile = File(context.filesDir, "books/$fileName")
            outputFile.parentFile?.mkdirs()
            
            val outputStream = FileOutputStream(outputFile)
            inputStream.copyTo(outputStream)
            outputStream.close()
            
            // Return file URI
            Uri.fromFile(outputFile)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            inputStream.close()
        }
    }
    
    // Save cover image
    suspend fun saveCoverImage(bookId: Long, imageBytes: ByteArray): Uri? = withContext(Dispatchers.IO) {
        try {
            val fileName = "cover_${bookId}.jpg"
            val outputFile = File(context.filesDir, "covers/$fileName")
            outputFile.parentFile?.mkdirs()
            
            val outputStream = FileOutputStream(outputFile)
            outputStream.write(imageBytes)
            outputStream.close()
            
            Uri.fromFile(outputFile)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    // Get book file URI
    fun getBookFileUri(bookId: Long, format: String): Uri {
        val fileName = "book_${bookId}.${format.toLowerCase()}"
        val file = File(context.filesDir, "books/$fileName")
        return Uri.fromFile(file)
    }
    
    // Get cover image URI
    fun getCoverUri(bookId: Long): Uri? {
        val fileName = "cover_${bookId}.jpg"
        val file = File(context.filesDir, "covers/$fileName")
        return if (file.exists()) Uri.fromFile(file) else null
    }
    
    // Delete book files
    suspend fun deleteBookFiles(bookId: Long) = withContext(Dispatchers.IO) {
        val booksDir = File(context.filesDir, "books")
        val coversDir = File(context.filesDir, "covers")

        booksDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("book_${bookId}.")) {
                file.delete()
            }
        }

        // Page artwork of comic / illustrated books lives in books/<id>/pages.
        File(booksDir, bookId.toString()).deleteRecursively()

        coversDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("cover_${bookId}.")) {
                file.delete()
            }
        }
    }
    
    // Format file size for display
    fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1_000_000_000 -> String.format("%.1f GB", bytes / 1_000_000_000.0)
            bytes >= 1_000_000 -> String.format("%.1f MB", bytes / 1_000_000.0)
            bytes >= 1_000 -> String.format("%.1f KB", bytes / 1_000.0)
            else -> "$bytes B"
        }
    }
}