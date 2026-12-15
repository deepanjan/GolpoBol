package com.bookreader.app.domain.parser

import com.bookreader.app.domain.model.BookFormat
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookParserFactory @Inject constructor(
    private val epubParser: EpubParser,
    private val pdfParser: PdfParser,
    private val txtParser: TxtParser,
) {
    
    fun getParser(format: BookFormat): BookParser = when (format) {
        BookFormat.EPUB -> epubParser
        BookFormat.PDF -> pdfParser
        BookFormat.TXT -> txtParser
        BookFormat.MOBI -> epubParser // MOBI can use EPUB parser with conversion
    }
    
    fun getAllParsers(): List<BookParser> = listOf(
        epubParser,
        pdfParser,
        txtParser,
    )
}