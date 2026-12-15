package com.bookreader.app.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.bookreader.app.data.db.converters.Converters
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Entity(tableName = "books")
@TypeConverters(Converters::class)
@Serializable
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val coverUri: String? = null,
    val fileUri: String,
    val format: BookFormat,
    val language: String = "en",
    val totalPages: Int = 0,
    val totalChapters: Int = 0,
    val totalSentences: Int = 0,
    val readingProgress: Float = 0f, // 0.0 to 1.0
    val lastReadPosition: Long = 0, // Character offset
    val lastReadChapterId: Long = 0,
    val dateAdded: Long = System.currentTimeMillis(), // epoch millis
    val lastReadDate: Long? = null, // epoch millis
    val metadata: String = "{}", // JSON for additional metadata
    val isFavorite: Boolean = false,
    val tags: String = "[]", // JSON array of tags
) {
    companion object {
        const val TABLE_NAME = "books"
    }
}

enum class BookFormat(@Serializable(with = BookFormatSerializer::class) val mimeType: String) {
    EPUB("application/epub+zip"),
    PDF("application/pdf"),
    TXT("text/plain"),
    MOBI("application/x-mobipocket-ebook");

    companion object {
        fun fromMimeType(mimeType: String): BookFormat? = values().firstOrNull { it.mimeType == mimeType }
        fun fromExtension(extension: String): BookFormat? = when (extension.lowercase()) {
            "epub" -> EPUB
            "pdf" -> PDF
            "txt" -> TXT
            "mobi" -> MOBI
            else -> null
        }
    }
}

// Simple serializer for enum
object BookFormatSerializer : KSerializer<BookFormat> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("BookFormat", kotlinx.serialization.descriptors.PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: BookFormat) {
        encoder.encodeString(value.mimeType)
    }

    override fun deserialize(decoder: Decoder): BookFormat {
        val mimeType = decoder.decodeString()
        return BookFormat.values().firstOrNull { it.mimeType == mimeType }
            ?: throw kotlinx.serialization.SerializationException("Unknown book format: $mimeType")
    }
}