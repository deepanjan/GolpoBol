package com.bookreader.app.domain.parser

import android.net.Uri
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.BookContent
import com.bookreader.app.domain.model.Chapter
import com.bookreader.app.domain.model.ProcessedChapter
import kotlinx.coroutines.flow.Flow

interface BookParser {
    suspend fun parseBook(uri: Uri, book: Book): BookContent
    
    suspend fun extractCover(uri: Uri): ByteArray?
    
    fun supportsFormat(format: com.bookreader.app.domain.model.BookFormat): Boolean
}