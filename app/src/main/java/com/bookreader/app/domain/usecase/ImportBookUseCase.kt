package com.bookreader.app.domain.usecase

import android.net.Uri
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.BookFormat
import com.bookreader.app.domain.repository.BookRepository
import com.bookreader.app.domain.usecase.ParseBookUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImportBookUseCase @Inject constructor(
    private val bookRepository: BookRepository,
    private val parseBookUseCase: ParseBookUseCase,
) {

    /** Creates the database entry for a newly imported file. */
    suspend operator fun invoke(uri: Uri): Book = withContext(Dispatchers.IO) {
        val format = detectFormat(uri) ?: BookFormat.EPUB
        val title = extractTitle(uri) ?: "Unknown Title"
        val author = extractAuthor(uri) ?: "Unknown Author"

        val book = Book(
            title = title,
            author = author,
            fileUri = uri.toString(),
            format = format,
        )

        val bookId = bookRepository.insertBook(book)
        book.copy(id = bookId)
    }

    /** Imports a book and parses it straight away. */
    suspend fun importAndParse(uri: Uri): Book = withContext(Dispatchers.IO) {
        val book = invoke(uri)
        parseBookUseCase.execute(book, uri)
        bookRepository.getBookById(book.id).first() ?: book
    }

    private fun detectFormat(uri: Uri): BookFormat? {
        val path = uri.path ?: return null
        val extension = path.substringAfterLast(".", "").lowercase()
        return BookFormat.fromExtension(extension)
    }

    private fun extractTitle(uri: Uri): String? {
        val path = uri.path ?: return null
        val name = path.substringAfterLast("/").substringBeforeLast(".")
        return name.ifBlank { null }?.replace('_', ' ')?.replace('-', ' ')?.trim()
    }

    private fun extractAuthor(uri: Uri): String? = null
}
