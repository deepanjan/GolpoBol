package com.bookreader.app.domain.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.bookreader.app.data.db.converters.Converters
import androidx.room.TypeConverters
import kotlinx.serialization.Serializable

@Entity(
    tableName = "reading_sessions",
    foreignKeys = [
        ForeignKey(
            entity = Book::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Chapter::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["bookId", "timestamp"])]
)
@TypeConverters(Converters::class)
@Serializable
data class ReadingSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val chapterId: Long,
    val position: Long, // Character offset within chapter
    val durationSeconds: Int,
    val timestamp: Long = System.currentTimeMillis(), // epoch millis
    val wordsRead: Int = 0,
) {
    companion object {
        const val TABLE_NAME = "reading_sessions"
    }
}

@Entity(tableName = "voice_profiles")
@Serializable
data class VoiceProfile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val voiceId: String, // e.g., "piper_en_US_amy_low"
    val provider: TtsProvider,
    val language: String = "en-US",
    val gender: VoiceGender = VoiceGender.NEUTRAL,
    val style: VoiceStyle = VoiceStyle.NARRATOR,
    val speed: Float = 1.0f, // 0.5 to 3.0
    val pitch: Float = 1.0f, // 0.5 to 2.0
    val volume: Float = 1.0f, // 0.0 to 1.5
    val emotionPresets: String = "{}", // JSON: EmotionType -> EmotionPreset
    val characterVoices: String = "{}", // JSON: characterName -> voiceId
    val isDefault: Boolean = false,
    val isBuiltIn: Boolean = false,
) {
    companion object {
        const val TABLE_NAME = "voice_profiles"
    }
}

@Entity(tableName = "user_preferences")
@Serializable
data class UserPreferences(
    @PrimaryKey val key: String = "default",
    val theme: AppTheme = AppTheme.LIGHT,
    val defaultVoiceId: Long = 0,
    val fontFamily: String = "default",
    val fontSize: Float = 18f,
    val lineSpacing: Float = 1.5f,
    val marginSize: Float = 24f,
    val textAlignment: TextAlignment = TextAlignment.JUSTIFIED,
    val highlightColor: String = "#FFD700", // Gold
    val highlightMode: HighlightMode = HighlightMode.SENTENCE,
    val autoScroll: Boolean = true,
    val sleepTimerMinutes: Int = 0, // 0 = disabled
    val backgroundPlayback: Boolean = true,
    val lockScreenControls: Boolean = true,
    val twoPageMode: Boolean = false,
    val hyphenation: Boolean = true,
    val showReadingStats: Boolean = true,
    val preferredTtsProvider: TtsProvider = TtsProvider.LOCAL_PIPER,
) {
    companion object {
        const val TABLE_NAME = "user_preferences"
    }
}

enum class TtsProvider {
    LOCAL_ANDROID,
    LOCAL_PIPER,
    ELEVENLABS,
    GOOGLE_CLOUD,
    EDGE_TTS,
}

enum class VoiceGender {
    MALE, FEMALE, NEUTRAL
}

enum class VoiceStyle {
    NARRATOR,
    STORYTELLER,
    CHARACTER,
    CONVERSATIONAL,
}

enum class AppTheme {
    LIGHT, DARK, SEPIA, SYSTEM
}

enum class TextAlignment {
    LEFT, CENTER, RIGHT, JUSTIFIED
}

enum class HighlightMode {
    NONE, WORD, SENTENCE, PARAGRAPH
}