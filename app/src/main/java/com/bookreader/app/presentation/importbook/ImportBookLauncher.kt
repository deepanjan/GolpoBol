package com.bookreader.app.presentation.importbook

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import com.bookreader.app.domain.model.BookFormat

/**
 * Thin wrapper around the Storage Access Framework document picker.
 */
class ImportBookLauncher(
    private val activity: ComponentActivity,
    private val onFileSelected: (Uri, BookFormat) -> Unit
) {

    private val launcher: ActivityResultLauncher<Intent> =
        activity.registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { uri ->
                    val format = detectFormat(uri) ?: BookFormat.EPUB
                    onFileSelected(uri, format)
                }
            }
        }

    fun launch() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf(
                    "application/epub+zip",
                    "application/pdf",
                    "text/plain",
                    "application/x-mobipocket-ebook",
                )
            )
        }
        launcher.launch(intent)
    }

    private fun detectFormat(uri: Uri): BookFormat? {
        // The SAF uri has no usable extension ("/document/msf100000128"), so the
        // mime type and the real file name are asked for from the provider.
        activity.contentResolver.getType(uri)?.let { mime ->
            BookFormat.fromMimeType(mime)?.let { return it }
        }
        val displayName = runCatching {
            activity.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
        }.getOrNull()
        val extension = displayName?.substringAfterLast(".", "")?.lowercase().orEmpty()
        return BookFormat.fromExtension(extension)
    }
}
