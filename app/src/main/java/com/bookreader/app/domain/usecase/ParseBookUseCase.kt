package com.bookreader.app.domain.usecase

import android.net.Uri
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.BookContent
import com.bookreader.app.domain.model.BookFormat
import com.bookreader.app.domain.repository.BookRepository
import com.bookreader.app.domain.parser.BookParserFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ParseBookUseCase @Inject constructor(
    private val parserFactory: BookParserFactory,
    private val bookRepository: BookRepository,
) {

    /**
     * Parses the book and stores the result in the database.
     * Only used while importing - it writes to the chapters table.
     */
    suspend fun execute(book: Book, uri: Uri): BookContent = withContext(Dispatchers.IO) {
        val parser = parserFactory.getParser(book.format)
        val bookContent = parser.parseBook(uri, book)

        // Save chapters to database with processed content.
        // Old chapters are removed first, otherwise a re-import would end up
        // with every chapter stored twice.
        bookRepository.deleteChaptersByBookId(book.id)
        val chaptersWithBookId = bookContent.chapters.map { processedChapter ->
            processedChapter.chapter.copy(
                bookId = book.id,
                content = processedChapter.chapter.content, // Store full text
            )
        }
        bookRepository.insertChapters(chaptersWithBookId)

        // Update book with parsed metadata
        val updatedBook = book.copy(
            title = bookContent.book.title,
            author = bookContent.book.author,
            language = bookContent.book.language,
            totalChapters = bookContent.book.totalChapters,
            totalSentences = bookContent.book.totalSentences,
        )
        bookRepository.updateBook(updatedBook)

        bookContent
    }

    /**
     * Parses the book **without touching the database**.
     *
     * This is what the reader uses when a chapter has no usable text.
     * It must never write to the chapters table: the reader listens to that
     * table, so writing would re-trigger the reader and start an endless
     * re-parse loop (which used to end in an OutOfMemoryError).
     */
    suspend fun parseOnly(bookId: Long): BookContent = withContext(Dispatchers.IO) {
        val book = bookRepository.getBookById(bookId).first()
            ?: throw IllegalArgumentException("Book not found: $bookId")
        val uri = Uri.parse(book.fileUri)
        val parser = parserFactory.getParser(book.format)
        parser.parseBook(uri, book)
    }

    /** Extracts the cover image bytes for a book file, if it has one. */
    suspend fun extractCover(uri: Uri, format: BookFormat): ByteArray? = withContext(Dispatchers.IO) {
        runCatching { parserFactory.getParser(format).extractCover(uri) }.getOrNull()
    }

    suspend fun parseInBackground(bookId: Long): BookContent = parseOnly(bookId)
}
