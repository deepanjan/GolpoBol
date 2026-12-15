package com.bookreader.app.domain.parser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.bookreader.app.domain.model.Book
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Renders the pages of a PDF to JPEG images **on demand**.
 *
 * Rendering every page of a long book up front would make the import take
 * minutes, so only the pages the reader actually shows are rendered. The
 * images are cached in `filesDir/books/<id>/pages/`.
 *
 * The pages are drawn with the **Pdfium renderer that is part of Android**
 * (`android.graphics.pdf.PdfRenderer`). PDFBox is only used to read the text
 * layer - its own Java renderer drops glyphs of PDFs that use embedded fonts,
 * the system renderer shows every page exactly as it looks on a computer.
 */
@Singleton
class PdfPageRenderer @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val lock = Any()
    private var openBookId: Long = -1L
    private var openRenderer: PdfRenderer? = null
    private var openDescriptor: ParcelFileDescriptor? = null

    /**
     * Renders [pageIndex] (0 based) of [book] and returns the absolute path of
     * the JPEG file, or `null` when the page could not be rendered.
     */
    suspend fun renderPage(book: Book, pageIndex: Int): String? = withContext(Dispatchers.IO) {
        val directory = File(context.filesDir, "books/${book.id}/pages")
        if (!directory.exists()) directory.mkdirs()
        val target = File(directory, "$pageIndex.jpg")

        // Already rendered?
        if (target.exists() && target.length() > 0L) return@withContext target.absolutePath

        synchronized(lock) {
            if (target.exists() && target.length() > 0L) return@withContext target.absolutePath

            val renderer = openRenderer(book) ?: return@withContext null
            if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null

            try {
                renderer.openPage(pageIndex).use { page ->
                    val bitmap = renderPage(page)
                    try {
                        FileOutputStream(target).use { out ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                        }
                    } finally {
                        bitmap.recycle()
                    }
                }
                target.absolutePath
            } catch (e: Throwable) {
                null
            }
        }
    }

    /** Closes the cached renderer (called when the book is closed / deleted). */
    fun release() {
        synchronized(lock) {
            closeRenderer()
        }
    }

    private fun renderPage(page: PdfRenderer.Page): Bitmap {
        // The page size is given in points (1/72 inch).
        val scale = PAGE_DPI / 72f
        val width = (page.width * scale).toInt().coerceAtLeast(1)
        val height = (page.height * scale).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        // PDF pages are transparent by default - without a white background
        // the text would be drawn on a black background.
        bitmap.eraseColor(Color.WHITE)
        val matrix = Matrix().apply { postScale(scale, scale) }
        page.render(
            bitmap,
            null,
            matrix,
            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY,
        )
        return bitmap
    }

    private fun openRenderer(book: Book): PdfRenderer? {
        openRenderer?.let { if (openBookId == book.id) return it }
        closeRenderer()

        return runCatching {
            val file = localFile(book) ?: return@runCatching null
            val descriptor = ParcelFileDescriptor.open(
                file,
                ParcelFileDescriptor.MODE_READ_ONLY,
            )
            PdfRenderer(descriptor).also {
                openDescriptor = descriptor
                openRenderer = it
                openBookId = book.id
            }
        }.getOrNull()
    }

    private fun closeRenderer() {
        runCatching { openRenderer?.close() }
        runCatching { openDescriptor?.close() }
        openRenderer = null
        openDescriptor = null
        openBookId = -1L
    }

    /** The copy of the PDF in the app's own storage. */
    private fun localFile(book: Book): File? {
        val uri = runCatching { Uri.parse(book.fileUri) }.getOrNull() ?: return null
        val path = uri.path ?: return null
        val file = File(path)
        return if (file.exists()) file else null
    }

    private companion object {
        /** 110 dpi is sharp enough for a 1080 px wide phone screen. */
        const val PAGE_DPI = 110f
    }
}
