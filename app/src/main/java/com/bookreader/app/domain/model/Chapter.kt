package com.bookreader.app.domain.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.bookreader.app.data.db.converters.Converters
import kotlinx.serialization.Serializable

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = Book::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["bookId", "order"], unique = true)]
)
@TypeConverters(Converters::class)
@Serializable
data class Chapter(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val title: String,
    val order: Int,
    val startOffset: Long, // Character offset in full book
    val endOffset: Long,
    val content: String, // Plain text content (can be large, consider separate storage)
    val wordCount: Int = 0,
    val estimatedReadingTimeMinutes: Int = 0,
    val hasAudio: Boolean = false,
    val audioDurationSeconds: Int = 0,
    /** Absolute path of the page image (comic books / illustrated books). */
    val imagePath: String? = null,
) {
    companion object {
        const val TABLE_NAME = "chapters"
    }
}

@Serializable
data class Sentence(
    val text: String,
    val startOffset: Int,
    val endOffset: Int,
    val paragraphIndex: Int,
    val sentenceIndex: Int,
    val emotionHint: EmotionHint? = null,
)

@Serializable
data class Paragraph(
    val text: String,
    val startOffset: Int,
    val endOffset: Int,
    val sentences: List<Sentence>,
    val chapterIndex: Int,
)

@Serializable
data class ProcessedChapter(
    val chapter: Chapter,
    val paragraphs: List<Paragraph>,
    val sentences: List<Sentence>,
)

@Serializable
data class BookContent(
    val book: Book,
    val chapters: List<ProcessedChapter>,
    val totalSentences: Int,
    val estimatedReadingTimeMinutes: Int,
)