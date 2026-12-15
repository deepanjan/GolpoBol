package com.bookreader.app.data.db.converters

import androidx.room.TypeConverter
import com.bookreader.app.domain.model.BookFormat
import com.bookreader.app.domain.model.AppTheme
import com.bookreader.app.domain.model.TtsProvider
import com.bookreader.app.domain.model.VoiceGender
import com.bookreader.app.domain.model.VoiceStyle
import com.bookreader.app.domain.model.TextAlignment
import com.bookreader.app.domain.model.HighlightMode
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {

    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromBookFormat(format: BookFormat): String = format.mimeType
    
    @TypeConverter
    fun toBookFormat(mimeType: String): BookFormat {
        return BookFormat.values().firstOrNull { it.mimeType == mimeType } ?: BookFormat.EPUB
    }
    
    @TypeConverter
    fun fromAppTheme(theme: AppTheme): String = theme.name
    
    @TypeConverter
    fun toAppTheme(name: String): AppTheme = AppTheme.valueOf(name)
    
    @TypeConverter
    fun fromTtsProvider(provider: TtsProvider): String = provider.name
    
    @TypeConverter
    fun toTtsProvider(name: String): TtsProvider = TtsProvider.valueOf(name)
    
    @TypeConverter
    fun fromVoiceGender(gender: VoiceGender): String = gender.name
    
    @TypeConverter
    fun toVoiceGender(name: String): VoiceGender = VoiceGender.valueOf(name)
    
    @TypeConverter
    fun fromVoiceStyle(style: VoiceStyle): String = style.name
    
    @TypeConverter
    fun toVoiceStyle(name: String): VoiceStyle = VoiceStyle.valueOf(name)
    
    @TypeConverter
    fun fromTextAlignment(alignment: TextAlignment): String = alignment.name
    
    @TypeConverter
    fun toTextAlignment(name: String): TextAlignment = TextAlignment.valueOf(name)
    
    @TypeConverter
    fun fromHighlightMode(mode: HighlightMode): String = mode.name
    
    @TypeConverter
    fun toHighlightMode(name: String): HighlightMode = HighlightMode.valueOf(name)
    
    // JSON converters for complex objects
    @TypeConverter
    fun fromStringMap(map: Map<String, String>): String = json.encodeToString(map)
    
    @TypeConverter
    fun toStringMap(jsonString: String): Map<String, String> = json.decodeFromString(jsonString)
    
    @TypeConverter
    fun fromStringList(list: List<String>): String = json.encodeToString(list)
    
    @TypeConverter
    fun toStringList(jsonString: String): List<String> = json.decodeFromString(jsonString)
    
    @TypeConverter
    fun fromEmotionProfile(profile: com.bookreader.app.domain.model.EmotionProfile): String = json.encodeToString(profile)
    
    @TypeConverter
    fun toEmotionProfile(jsonString: String): com.bookreader.app.domain.model.EmotionProfile = json.decodeFromString(jsonString)
    
    @TypeConverter
    fun fromProsodyParams(params: com.bookreader.app.domain.model.ProsodyParams): String = json.encodeToString(params)
    
    @TypeConverter
    fun toProsodyParams(jsonString: String): com.bookreader.app.domain.model.ProsodyParams = json.decodeFromString(jsonString)
}