package com.bookreader.app.domain.parser

import android.content.Context
import android.net.Uri
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.BookContent
import com.bookreader.app.domain.model.BookFormat
import com.bookreader.app.domain.model.Chapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil

@Singleton
class TxtParser @Inject constructor(
    @Suppress("UNUSED_PARAMETER") private val context: Context
) : BookParser {

    override fun supportsFormat(format: BookFormat): Boolean = format == BookFormat.TXT

    override suspend fun parseBook(uri: Uri, book: Book): BookContent = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalArgumentException("Cannot open TXT file: $uri")

        val text = String(bytes, detectCharset(bytes))
        val metadata = extractMetadata(text, book)
        val chapters = extractChapters(text)

        val processedChapters = chapters.mapIndexed { index, chapter ->
            ChapterProcessor.processChapter(chapter, index)
        }

        val totalSentences = processedChapters.sumOf { it.sentences.size }

        BookContent(
            book = book.copy(
                title = metadata.title,
                author = metadata.author,
                language = metadata.language,
                totalChapters = chapters.size,
                totalSentences = totalSentences,
            ),
            chapters = processedChapters,
            totalSentences = totalSentences,
            estimatedReadingTimeMinutes = ChapterProcessor.estimateReadingMinutes(totalSentences),
        )
    }

    override suspend fun extractCover(uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        // TXT files don't have covers
        null
    }

    private data class TxtMetadata(
        val title: String,
        val author: String,
        val language: String,
    )

    private fun extractMetadata(text: String, book: Book): TxtMetadata {
        val lines = text.lines().take(10).toList()
        var title = book.title
        var author = book.author

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("Title:", ignoreCase = true)) {
                title = trimmed.substringAfter(":").trim()
            } else if (trimmed.startsWith("Author:", ignoreCase = true)) {
                author = trimmed.substringAfter(":").trim()
            }
        }

        if (title == "Unknown Title" || title.isBlank()) {
            title = book.fileUri.substringAfterLast("/").substringBeforeLast(".")
        }

        return TxtMetadata(title, author, "en")
    }

    private fun extractChapters(text: String): List<Chapter> {
        val chapterPatterns = listOf(
            Regex("(?m)^Chapter\\s+\\d+"),
            Regex("(?m)^CHAPTER\\s+\\d+"),
            Regex("(?m)^Part\\s+\\d+"),
            Regex("(?m)^PART\\s+\\d+"),
            Regex("(?m)^\\d+\\.\\s+[A-Z]"),
        )

        for (pattern in chapterPatterns) {
            val matches = pattern.findAll(text).toList()
            if (matches.size in 2..100) {
                val split = splitByPattern(text, pattern)
                if (split.size > 1) {
                    return split.mapIndexed { index, content ->
                        val firstLine = content.lines().firstOrNull()?.trim().orEmpty()
                        Chapter(
                            bookId = 0,
                            title = firstLine.take(100).ifBlank { "Chapter ${index + 1}" },
                            order = index,
                            startOffset = 0L,
                            endOffset = content.length.toLong(),
                            content = content.trim(),
                            wordCount = ChapterProcessor.countWords(content),
                            estimatedReadingTimeMinutes = ChapterProcessor.estimateReadingMinutes(
                                ChapterProcessor.splitIntoSentences(content, index, 0, 0).size
                            ),
                        )
                    }
                }
            }
        }

        // Fallback: single chapter or split by size
        val maxChapterSize = 50_000
        if (text.length <= maxChapterSize) {
            return listOf(
                Chapter(
                    bookId = 0,
                    title = "Full Text",
                    order = 0,
                    startOffset = 0L,
                    endOffset = text.length.toLong(),
                    content = text.trim(),
                    wordCount = ChapterProcessor.countWords(text),
                    estimatedReadingTimeMinutes = ChapterProcessor.estimateReadingMinutes(
                        ChapterProcessor.splitIntoSentences(text, 0, 0, 0).size
                    ),
                )
            )
        }

        // Split into roughly equal parts
        val numParts = ceil(text.length / maxChapterSize.toDouble()).toInt().coerceAtLeast(1)
        val partSize = text.length / numParts

        return (0 until numParts).map { i ->
            val start = i * partSize
            val end = if (i == numParts - 1) text.length else (i + 1) * partSize
            val content = text.substring(start, end).trim()
            Chapter(
                bookId = 0,
                title = "Part ${i + 1}",
                order = i,
                startOffset = start.toLong(),
                endOffset = end.toLong(),
                content = content,
                wordCount = ChapterProcessor.countWords(content),
                estimatedReadingTimeMinutes = ChapterProcessor.estimateReadingMinutes(
                    ChapterProcessor.splitIntoSentences(content, i, 0, 0).size
                ),
            )
        }
    }

    private fun splitByPattern(text: String, pattern: Regex): List<String> {
        val positions = pattern.findAll(text).map { it.range.first }.toList()
        if (positions.isEmpty()) return listOf(text)

        val chapters = mutableListOf<String>()
        for (i in positions.indices) {
            val start = positions[i]
            val end = if (i + 1 < positions.size) positions[i + 1] else text.length
            chapters.add(text.substring(start, end))
        }
        return chapters
    }

    /** Detects the charset from a byte-order mark, defaulting to UTF-8. */
    private fun detectCharset(bytes: ByteArray): Charset {
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            return StandardCharsets.UTF_8
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return StandardCharsets.UTF_16LE
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return StandardCharsets.UTF_16BE
        }
        return StandardCharsets.UTF_8
    }
}
