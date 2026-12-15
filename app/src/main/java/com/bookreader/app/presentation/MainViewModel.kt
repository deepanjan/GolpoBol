package com.bookreader.app.presentation

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookreader.app.data.storage.StorageManager
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.BookFormat
import com.bookreader.app.domain.repository.BookRepository
import com.bookreader.app.domain.usecase.ParseBookUseCase
import com.bookreader.app.presentation.importbook.ImportBookLauncher
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val bookRepository: BookRepository,
    private val parseBookUseCase: ParseBookUseCase,
    private val storageManager: StorageManager,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    // Navigation callbacks - set by the activity
    var onError: ((String) -> Unit)? = null
    var onStorageInfo: ((StorageManager.StorageInfo) -> Unit)? = null
    var onImportProgress: ((String?) -> Unit)? = null

    /** Emits the id of a book that finished importing so the UI can open it. */
    private val _openBook = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val openBook = _openBook.asSharedFlow()

    /** True while an import is running. */
    private val _isImporting = MutableStateFlow(false)
    val isImporting = _isImporting.asStateFlow()

    /** User preferences, used to pick the app theme. */
    val preferences = bookRepository.getPreferences()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    private var importLauncher: ImportBookLauncher? = null

    fun setActivity(activity: ComponentActivity) {
        importLauncher = ImportBookLauncher(activity) { uri, format ->
            importAndSaveBook(uri, format)
        }
    }

    fun onImportClick() {
        importLauncher?.launch()
    }

    fun loadStorageInfo() {
        viewModelScope.launch {
            val info = storageManager.getAvailableSpace()
            onStorageInfo?.invoke(info)
        }
    }

    suspend fun handleIncomingFile(uri: Uri) {
        val format = detectFormat(uri) ?: BookFormat.EPUB
        importAndSaveBook(uri, format)
    }

    /**
     * Imports a book:
     *  1. creates the database row so we get a stable id
     *  2. copies the file into app-private storage under that id
     *  3. parses it (chapters, sentences, cover)
     *  4. publishes the finished book so the UI can open it
     */
    private fun importAndSaveBook(uri: Uri, format: BookFormat) {
        viewModelScope.launch(Dispatchers.IO) {
            _isImporting.value = true
            try {
                onImportProgress?.invoke("Copying file…")

                val title = extractTitle(uri) ?: "Unknown Title"
                val author = extractAuthor(uri) ?: "Unknown Author"

                // 1. Create the row first so the file name is stable.
                val draft = Book(
                    title = title,
                    author = author,
                    fileUri = uri.toString(),
                    format = format,
                )
                val bookId = bookRepository.insertBook(draft)

                // 2. Copy into app-private storage.
                val savedUri = storageManager.saveBookFile(uri, bookId, format.name)
                if (savedUri == null) {
                    bookRepository.deleteBook(bookId)
                    onError?.invoke("Failed to save book file")
                    return@launch
                }

                // 3. Parse the copied file.
                onImportProgress?.invoke("Parsing book…")
                val bookWithFile = draft.copy(id = bookId, fileUri = savedUri.toString())
                val content = parseBookUseCase.execute(bookWithFile, savedUri)

                // 4. Persist the cover image, if the book has one.
                val coverUri = runCatching {
                    val coverBytes = parseBookUseCase.extractCover(savedUri, format)
                    coverBytes?.let { storageManager.saveCoverImage(bookId, it) }
                }.getOrNull()

                val finalBook = content.book.copy(
                    id = bookId,
                    fileUri = savedUri.toString(),
                    coverUri = coverUri?.toString() ?: content.book.coverUri,
                )
                bookRepository.updateBook(finalBook)

                onImportProgress?.invoke(null)
                _openBook.tryEmit(bookId)
            } catch (e: Exception) {
                onImportProgress?.invoke(null)
                onError?.invoke("Import failed: ${e.message}")
                e.printStackTrace()
            } finally {
                _isImporting.value = false
            }
        }
    }

    private fun detectFormat(uri: Uri): BookFormat? {
        context.contentResolver.getType(uri)?.let { mime ->
            BookFormat.fromMimeType(mime)?.let { return it }
        }
        val extension = queryDisplayName(uri)
            ?.substringAfterLast(".", "")?.lowercase().orEmpty()
        return BookFormat.fromExtension(extension)
    }

    private fun extractTitle(uri: Uri): String? {
        // The SAF uri is an opaque document id ("/document/msf100000128"), so the
        // real file name has to be asked for from the content provider.
        val name = queryDisplayName(uri)
            ?: uri.path?.substringAfterLast("/")?.substringBeforeLast(".")
        return name
            ?.replace('_', ' ')
            ?.trim()
            ?.takeIf { it.isNotBlank() }
    }

    /** The user visible file name behind a content uri. */
    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
        }
    }.getOrNull()

    private fun extractAuthor(uri: Uri): String? = null
}
