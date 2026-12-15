package com.bookreader.app.domain.parser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.BookContent
import com.bookreader.app.domain.model.BookFormat
import com.bookreader.app.domain.model.Chapter
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * PDF parser built on **pdfbox-android** (`com.tom-roush`).
 *
 * The plain `org.apache.pdfbox:pdfbox` artifact needs `java.awt`, which does not
 * exist on Android (`NoClassDefFoundError: Ljava/awt/Point;`), so the Android
 * port is used instead.
 *
 * A PDF is split into **one chapter per page** - the page number is the chapter
 * title and the page text (if the PDF has a text layer) is the content. The
 * page image itself is rendered on demand by [PdfPageRenderer] so importing a
 * 300 page book does not have to render 300 images up front.
 */
@Singleton
class PdfParser @Inject constructor(
    @ApplicationContext private val context: Context
) : BookParser {

    init {
        // pdfbox-android loads its font/resource files through the app context.
        PDFBoxResourceLoader.init(context)
    }

    override fun supportsFormat(format: BookFormat): Boolean = format == BookFormat.PDF

    override suspend fun parseBook(uri: Uri, book: Book): BookContent = withContext(Dispatchers.IO) {
        val document = openDocument(uri)
        try {
            val metadata = extractMetadata(document)
            val chapters = extractPageChapters(document, book.id)

            val processedChapters = chapters.mapIndexed { index, chapter ->
                ChapterProcessor.processChapter(chapter, index)
            }

            val totalSentences = processedChapters.sumOf { it.sentences.size }

            BookContent(
                book = book.copy(
                    title = metadata.title,
                    author = metadata.author,
                    language = metadata.language,
                    totalPages = document.numberOfPages,
                    totalChapters = chapters.size,
                    totalSentences = totalSentences,
                ),
                chapters = processedChapters,
                totalSentences = totalSentences,
                estimatedReadingTimeMinutes = ChapterProcessor.estimateReadingMinutes(totalSentences),
            )
        } finally {
            runCatching { document.close() }
        }
    }

    /** The first page is rendered and used as the cover of the book. */
    override suspend fun extractCover(uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            // The system renderer (Pdfium) shows every page exactly as it
            // looks on a computer - PDFBox's own renderer drops the glyphs of
            // PDFs with embedded fonts.
            val file = localFile(uri) ?: return@runCatching null
            val descriptor = ParcelFileDescriptor.open(
                file,
                ParcelFileDescriptor.MODE_READ_ONLY,
            )
            try {
                PdfRenderer(descriptor).use { renderer ->
                    if (renderer.pageCount <= 0) return@runCatching null
                    renderer.openPage(0).use { page ->
                        val bitmap = renderPage(page)
                        try {
                            val scaled = scaleDown(bitmap, 720)
                            try {
                                ByteArrayOutputStream().use { out ->
                                    scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
                                    out.toByteArray()
                                }
                            } finally {
                                if (scaled !== bitmap) scaled.recycle()
                            }
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
            } finally {
                runCatching { descriptor.close() }
            }
        }.getOrNull()
    }

    /** Draws one page of the system renderer into a bitmap. */
    private fun renderPage(page: PdfRenderer.Page): Bitmap {
        val scale = COVER_DPI / 72f
        val width = (page.width * scale).toInt().coerceAtLeast(1)
        val height = (page.height * scale).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)
        val matrix = Matrix().apply { postScale(scale, scale) }
        page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return bitmap
    }

    /** The PDF in the app's own storage (the file uri of a saved book). */
    private fun localFile(uri: Uri): File? {
        val path = uri.path ?: return null
        val file = File(path)
        return if (file.exists()) file else null
    }

    private fun openDocument(uri: Uri): PDDocument {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Cannot open PDF file: $uri")
        // PDDocument.load(InputStream) keeps the file in a temporary file instead
        // of loading the whole document into the heap.
        return stream.use { PDDocument.load(it) }
    }

    private data class PdfMetadata(
        val title: String,
        val author: String,
        val language: String,
    )

    private fun extractMetadata(document: PDDocument): PdfMetadata {
        val info = runCatching { document.documentInformation }.getOrNull()
        val title = info?.title?.takeIf { it.isNotBlank() } ?: "Unknown Title"
        val author = info?.author?.takeIf { it.isNotBlank() } ?: "Unknown Author"
        return PdfMetadata(title, author, "en")
    }

    /**
     * One chapter per page. `order` is the page index (0 based) so the reader
     * can render exactly the page it is showing.
     */
    private fun extractPageChapters(document: PDDocument, bookId: Long): List<Chapter> {
        val stripper = PDFTextStripper()
        val pages = document.numberOfPages
        val chapters = ArrayList<Chapter>(pages)

        for (page in 0 until pages) {
            stripper.setStartPage(page + 1)
            stripper.setEndPage(page + 1)
            stripper.setSortByPosition(true)
            val text = try {
                stripper.getText(document).trim()
            } catch (e: Exception) {
                ""
            }

            val sentences = ChapterProcessor.splitIntoSentences(text, page, 0, 0)
            chapters.add(
                Chapter(
                    bookId = bookId,
                    title = "Page ${page + 1}",
                    order = page,
                    startOffset = page.toLong(),
                    endOffset = (page + 1).toLong(),
                    content = text,
                    wordCount = ChapterProcessor.countWords(text),
                    estimatedReadingTimeMinutes = ChapterProcessor.estimateReadingMinutes(sentences.size),
                    imagePath = null,
                )
            )
        }
        return chapters
    }

    private fun scaleDown(bitmap: Bitmap, maxWidth: Int): Bitmap {
        if (bitmap.width <= maxWidth) return bitmap
        val height = (bitmap.height.toFloat() * maxWidth / bitmap.width).toInt()
        return Bitmap.createScaledBitmap(bitmap, maxWidth, height, true)
    }

    private companion object {
        /** 96 dpi is enough for the small cover image in the gallery. */
        const val COVER_DPI = 96f
    }
}
