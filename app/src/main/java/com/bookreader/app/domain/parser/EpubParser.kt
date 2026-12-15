package com.bookreader.app.domain.parser

import android.content.Context
import android.net.Uri
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.BookContent
import com.bookreader.app.domain.model.BookFormat
import com.bookreader.app.domain.model.Chapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Native EPUB parser - no external library required.
 *
 * EPUB structure:
 *  - ZIP container
 *  - META-INF/container.xml -> points to the OPF package document
 *  - .opf -> metadata (title/author/cover), manifest (resources), spine (reading order)
 *  - .ncx or nav.xhtml -> table of contents
 *
 * The file is read as a *stream* (a few passes over the zip) instead of being
 * unpacked into memory. That keeps the memory footprint flat even for large
 * illustrated books / comic albums.
 */
@Singleton
class EpubParser @Inject constructor(
    private val context: Context
) : BookParser {

    override fun supportsFormat(format: BookFormat): Boolean = format == BookFormat.EPUB

    override suspend fun parseBook(uri: Uri, book: Book): BookContent = withContext(Dispatchers.IO) {
        // 1. Package document, table of contents and the list of entries.
        val packageFiles = HashMap<String, ByteArray>()
        val names = LinkedHashSet<String>()
        forEachEntry(uri) { name, size, stream ->
            names.add(name)
            val interesting = name == "META-INF/container.xml" ||
                name.endsWith(".opf", ignoreCase = true) ||
                name.endsWith(".ncx", ignoreCase = true) ||
                (name.endsWith(".xhtml", ignoreCase = true) &&
                    (name.contains("nav", ignoreCase = true) || name.contains("toc", ignoreCase = true)))
            if (interesting && (size <= MAX_PACKAGE_FILE_BYTES || size < 0)) {
                packageFiles[name] = stream.readBytes()
            }
        }

        // 2. Locate the OPF package document.
        val opfPath = findOpfPath(packageFiles, names)
            ?: throw IllegalArgumentException("Invalid EPUB: no OPF found")
        val opfDir = opfPath.substringBeforeLast('/', "")
        val opf = parseOpf(
            packageFiles[opfPath] ?: throw IllegalArgumentException("Invalid EPUB: OPF missing")
        )

        // 3. Table of contents -> nicer chapter names.
        val tocTitles = parseToc(packageFiles, opf, opfDir)

        // 4. Reading order: every spine document is processed while it streams past.
        val spineIndex = HashMap<String, Int>()
        opf.spine.forEachIndexed { index, idref ->
            opf.manifest[idref]?.let { item ->
                resolvePath(opfDir, item.href)?.let { spineIndex[it] = index }
            }
        }

        val coverPath = resolveCoverPath(opf, opfDir, names)
        val rawChapters = ArrayList<RawChapter>(spineIndex.size)
        var coverBytes: ByteArray? = null

        forEachEntry(uri) { name, _, stream ->
            val order = spineIndex[name]
            if (order != null) {
                val html = stream.readBytes().decodeToString()
                val doc = Jsoup.parse(html)
                // The artwork has to be looked up *before* the text is extracted:
                // htmlToPlainText() strips the <img> elements from the document.
                val imageInZip = resolveImagePath(name, doc)
                val text = htmlToPlainText(doc)
                val title = tocTitles[name]
                    ?: extractFirstHeading(doc)
                    ?: "Chapter ${order + 1}"
                rawChapters.add(RawChapter(order, title, text, imageInZip))
            } else if (coverPath != null && name == coverPath && coverBytes == null) {
                coverBytes = stream.readBytes()
            }
        }

        // 5. Artwork: comic pages / illustrations are stored next to the book.
        val imageTargets = HashMap<String, Int>()
        rawChapters.forEach { raw ->
            raw.imageInZip?.let { imageTargets[it] = raw.order }
        }
        val savedImages = HashMap<Int, String>()
        if (imageTargets.isNotEmpty()) {
            val directory = File(context.filesDir, "books/${book.id}/pages")
            directory.mkdirs()
            forEachEntry(uri) { name, _, stream ->
                val order = imageTargets[name] ?: return@forEachEntry
                val extension = name.substringAfterLast('.', "jpg").lowercase()
                    .let { if (it in setOf("jpg", "jpeg", "png", "gif", "webp")) it else "jpg" }
                val target = File(directory, "$order.$extension")
                target.writeBytes(stream.readBytes())
                savedImages[order] = target.absolutePath
            }
        }

        // 6. Build the chapters.
        val chapters = rawChapters
            .sortedBy { it.order }
            .map { raw ->
                Chapter(
                    bookId = book.id,
                    title = raw.title.trim().take(150),
                    order = raw.order,
                    startOffset = 0,
                    endOffset = raw.text.length.toLong(),
                    content = raw.text,
                    wordCount = ChapterProcessor.countWords(raw.text),
                    estimatedReadingTimeMinutes = ChapterProcessor.estimateReadingMinutes(
                        ChapterProcessor.splitIntoSentences(raw.text, raw.order, 0, 0).size
                    ),
                    imagePath = savedImages[raw.order],
                )
            }
            .filter { it.content.isNotBlank() || it.imagePath != null }

        val processedChapters = chapters.mapIndexed { index, chapter ->
            ChapterProcessor.processChapter(chapter, index)
        }
        val totalSentences = processedChapters.sumOf { it.sentences.size }

        BookContent(
            book = book.copy(
                title = opf.title.ifBlank { book.title },
                author = opf.author.ifBlank { book.author },
                language = opf.language.ifBlank { "en" },
                totalChapters = chapters.size,
                totalSentences = totalSentences,
            ),
            chapters = processedChapters,
            totalSentences = totalSentences,
            estimatedReadingTimeMinutes = calculateReadingTime(totalSentences),
        )
    }

    override suspend fun extractCover(uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        val packageFiles = HashMap<String, ByteArray>()
        val names = LinkedHashSet<String>()
        forEachEntry(uri) { name, size, stream ->
            names.add(name)
            val interesting = name == "META-INF/container.xml" || name.endsWith(".opf", ignoreCase = true)
            if (interesting && (size <= MAX_PACKAGE_FILE_BYTES || size < 0)) {
                packageFiles[name] = stream.readBytes()
            }
        }

        val opfPath = findOpfPath(packageFiles, names) ?: return@withContext null
        val opfDir = opfPath.substringBeforeLast('/', "")
        val opf = parseOpf(packageFiles[opfPath] ?: return@withContext null)
        val coverPath = resolveCoverPath(opf, opfDir, names) ?: return@withContext null

        var bytes: ByteArray? = null
        forEachEntry(uri) { name, _, stream ->
            if (name == coverPath && bytes == null) bytes = stream.readBytes()
        }
        bytes
    }

    // ---------------------------------------------------------------------
    // Streaming ZIP helpers
    // ---------------------------------------------------------------------

    /** Walks every entry of the zip exactly once, without keeping it in memory. */
    private fun forEachEntry(uri: Uri, handler: (name: String, size: Long, stream: InputStream) -> Unit) {
        val raw = context.contentResolver.openInputStream(uri) ?: return
        ZipInputStream(BufferedInputStream(raw)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                val current = entry
                if (!current.isDirectory) {
                    handler(current.name, current.size, zis)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    // ---------------------------------------------------------------------
    // OPF parsing
    // ---------------------------------------------------------------------

    private data class OpfManifestItem(
        val id: String,
        val href: String,
        val mediaType: String,
        val properties: String,
    )

    private data class OpfData(
        val title: String = "",
        val author: String = "",
        val language: String = "",
        val coverId: String? = null,
        val manifest: Map<String, OpfManifestItem> = emptyMap(),
        val spine: List<String> = emptyList(),
    )

    /** A chapter as it comes out of the EPUB, before the artwork is saved. */
    private data class RawChapter(
        val order: Int,
        val title: String,
        val text: String,
        val imageInZip: String?,
    )

    private fun parseOpf(xml: ByteArray): OpfData {
        val parser = newParser()
        parser.setInput(xml.inputStream(), null)

        var title = ""
        var author = ""
        var language = ""
        var coverId: String? = null
        val manifest = mutableMapOf<String, OpfManifestItem>()
        val spine = mutableListOf<String>()

        var currentText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name
                    currentText = StringBuilder()

                    when (tag) {
                        "item" -> {
                            val id = parser.getAttributeValue(null, "id")
                            val href = parser.getAttributeValue(null, "href")
                            val mediaType = parser.getAttributeValue(null, "media-type") ?: ""
                            val properties = parser.getAttributeValue(null, "properties") ?: ""
                            if (id != null && href != null) {
                                manifest[id] = OpfManifestItem(id, href, mediaType, properties)
                                if (properties.contains("cover-image")) coverId = id
                            }
                        }
                        "itemref" -> {
                            val idref = parser.getAttributeValue(null, "idref")
                            if (idref != null) spine.add(idref)
                        }
                        "meta" -> {
                            val name = parser.getAttributeValue(null, "name")
                            val content = parser.getAttributeValue(null, "content")
                            if (name == "cover" && content != null) coverId = content
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    currentText.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    val text = currentText.toString().trim()
                    // The parser is not namespace aware, so "dc:title" arrives as
                    // the full tag name - compare the local name only.
                    when (parser.name.substringAfterLast(':')) {
                        "title" -> if (title.isBlank() && text.isNotBlank()) title = text
                        "creator" -> if (author.isBlank() && text.isNotBlank()) author = text
                        "language" -> if (language.isBlank() && text.isNotBlank()) language = text
                    }
                    currentText = StringBuilder()
                }
            }
            event = parser.next()
        }

        return OpfData(
            title = title,
            author = author,
            language = language,
            coverId = coverId,
            manifest = manifest,
            spine = spine,
        )
    }

    // ---------------------------------------------------------------------
    // Container / cover
    // ---------------------------------------------------------------------

    /** Finds the OPF path from META-INF/container.xml (falls back to scanning). */
    private fun findOpfPath(packageFiles: Map<String, ByteArray>, names: Set<String>): String? {
        val container = packageFiles["META-INF/container.xml"]
        if (container != null) {
            val parser = newParser()
            parser.setInput(container.inputStream(), null)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "rootfile") {
                    val fullPath = parser.getAttributeValue(null, "full-path")
                    if (!fullPath.isNullOrBlank()) return fullPath
                }
                event = parser.next()
            }
        }
        // Fallback: any .opf file
        return names.firstOrNull { it.endsWith(".opf", ignoreCase = true) }
    }

    /** Works out which entry inside the zip holds the cover artwork. */
    private fun resolveCoverPath(opf: OpfData, opfDir: String, names: Set<String>): String? {
        opf.coverId?.let { coverId ->
            opf.manifest[coverId]?.let { item ->
                resolvePath(opfDir, item.href)?.let { return it }
            }
        }
        opf.manifest.values.firstOrNull { it.properties.contains("cover-image") }?.let { item ->
            resolvePath(opfDir, item.href)?.let { return it }
        }
        names.firstOrNull {
            it.matches(Regex(".*cover\\.(jpg|jpeg|png|gif|webp)$", RegexOption.IGNORE_CASE))
        }?.let { return it }
        opf.manifest.values.firstOrNull { it.mediaType.startsWith("image/") }?.let { item ->
            resolvePath(opfDir, item.href)?.let { return it }
        }
        return null
    }

    // ---------------------------------------------------------------------
    // Table of contents
    // ---------------------------------------------------------------------

    /** Parses toc.ncx / nav.xhtml to map content file -> chapter title. */
    private fun parseToc(
        packageFiles: Map<String, ByteArray>,
        opf: OpfData,
        opfDir: String,
    ): Map<String, String> {
        val titles = mutableMapOf<String, String>()

        // EPUB3 nav document
        opf.manifest.values.firstOrNull { it.properties.contains("nav") }?.let { navItem ->
            resolvePath(opfDir, navItem.href)?.let { navPath ->
                packageFiles[navPath]?.let { bytes ->
                    val doc = Jsoup.parse(bytes.decodeToString())
                    doc.select("nav[epub|type=toc] a, nav#toc a, nav ol li a").forEach { a ->
                        val href = a.attr("href")
                        val title = a.text().trim()
                        if (href.isNotBlank() && title.isNotBlank()) {
                            resolvePath(navPath.substringBeforeLast('/', ""), href.substringBefore('#'))?.let { target ->
                                titles.putIfAbsent(target, title)
                            }
                        }
                    }
                }
            }
        }

        // EPUB2 NCX
        if (titles.isEmpty()) {
            opf.manifest.values.firstOrNull { it.mediaType == "application/x-dtbncx+xml" }?.let { ncxItem ->
                resolvePath(opfDir, ncxItem.href)?.let { ncxPath ->
                    packageFiles[ncxPath]?.let { bytes ->
                        val parser = newParser()
                        parser.setInput(bytes.inputStream(), null)
                        var currentLabel = ""
                        var inLabel = false
                        var inContent = false
                        var event = parser.eventType
                        while (event != XmlPullParser.END_DOCUMENT) {
                            when (event) {
                                XmlPullParser.START_TAG -> when (parser.name) {
                                    "text" -> inLabel = true
                                    "content" -> {
                                        inContent = true
                                        val src = parser.getAttributeValue(null, "src")
                                        if (!src.isNullOrBlank() && currentLabel.isNotBlank()) {
                                            resolvePath(ncxPath.substringBeforeLast('/', ""), src)?.let { target ->
                                                titles.putIfAbsent(target, currentLabel)
                                            }
                                        }
                                    }
                                }
                                XmlPullParser.TEXT -> if (inLabel) currentLabel = parser.text
                                XmlPullParser.END_TAG -> when (parser.name) {
                                    "text" -> { inLabel = false; currentLabel = "" }
                                    "content" -> inContent = false
                                }
                            }
                            event = parser.next()
                        }
                    }
                }
            }
        }

        return titles
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** The artwork of a chapter (comic page / illustration) inside the zip. */
    private fun resolveImagePath(htmlPath: String, doc: Document): String? {
        val src = doc.selectFirst("img[src]")?.attr("src").orEmpty()
        if (src.isBlank() || src.startsWith("data:")) return null
        val baseDir = htmlPath.substringBeforeLast('/', "")
        return resolvePath(baseDir, src)
    }

    private fun extractFirstHeading(doc: Document): String? =
        doc.selectFirst("h1, h2, h3")?.text()?.trim()?.takeIf { it.isNotBlank() && it.length < 150 }
            ?: doc.selectFirst("title")?.text()?.trim()?.takeIf { it.isNotBlank() && it.length < 150 }

    /** Converts XHTML to plain text preserving paragraph breaks. */
    private fun htmlToPlainText(doc: Document): String {
        doc.select("script, style, nav, header, footer, aside, svg, img").remove()

        val body = doc.body() ?: doc
        val paragraphs = mutableListOf<String>()

        body.select("p, div, h1, h2, h3, h4, h5, h6, blockquote, li, pre, td").forEach { element ->
            // Skip container elements that only wrap other blocks (avoid duplication)
            if (element.select("p, div, h1, h2, h3, h4, h5, h6, blockquote, li, pre").isEmpty()) {
                val text = element.text().trim()
                if (text.isNotBlank()) paragraphs.add(text)
            }
        }

        if (paragraphs.isEmpty()) {
            val all = body.text().trim()
            if (all.isNotBlank()) return all
        }

        return paragraphs.joinToString("\n\n")
    }

    /** Resolves a relative href against a base directory inside the zip. */
    private fun resolvePath(baseDir: String, href: String): String? {
        val cleanHref = href.substringBefore('#').trim()
        if (cleanHref.isEmpty()) return null
        if (cleanHref.startsWith("/")) return cleanHref.removePrefix("/")

        val baseSegments = if (baseDir.isEmpty()) emptyList() else baseDir.split("/")
        val hrefSegments = cleanHref.split("/")

        val result = mutableListOf<String>()
        result.addAll(baseSegments)

        for (segment in hrefSegments) {
            when (segment) {
                ".", "" -> {}
                ".." -> if (result.isNotEmpty()) result.removeAt(result.size - 1)
                else -> result.add(segment)
            }
        }
        return result.joinToString("/")
    }

    private fun newParser(): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        return factory.newPullParser()
    }

    private fun calculateReadingTime(sentenceCount: Int): Int =
        maxOf(1, sentenceCount * 10 / 200)

    private companion object {
        const val MAX_PACKAGE_FILE_BYTES = 4L * 1024 * 1024
    }
}
