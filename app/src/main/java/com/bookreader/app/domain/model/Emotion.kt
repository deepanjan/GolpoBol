package com.bookreader.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class EmotionProfile(
    val primary: EmotionType,
    val intensity: Float, // 0.0 to 1.0
    val secondary: EmotionType? = null,
    val prosody: ProsodyParams,
    val characterVoiceId: String? = null, // For dialogue
)

enum class EmotionType {
    NEUTRAL,
    JOY,
    SADNESS,
    ANGER,
    FEAR,
    SURPRISE,
    TENDERNESS,
    TENSION,
    MYSTERY,
    EXCITEMENT,
    MELANCHOLY,
    CONTEMPT,
    DISGUST,
    ANTICIPATION,
    TRUST,
}

@Serializable
data class ProsodyParams(
    val pitchShift: Float = 0f,      // -50 to +50 semitones (or percentage)
    val rateScale: Float = 1.0f,     // 0.25 to 3.0
    val volumeScale: Float = 1.0f,   // 0.0 to 2.0
    val pauseBeforeMs: Int = 0,      // 0-2000
    val pauseAfterMs: Int = 0,       // 0-2000
    val emphasisWords: List<Int> = emptyList(), // Word indices to emphasize
    val breathingPauses: List<Int> = emptyList(), // Indices for breath pauses
) {
    companion object {
        fun neutral(): ProsodyParams = ProsodyParams()
        
        // Research-backed emotion to prosody mappings
        private val presets = mapOf(
            EmotionType.JOY to ProsodyParams(
                pitchShift = 15f, rateScale = 1.15f, volumeScale = 1.1f,
                pauseBeforeMs = 100, pauseAfterMs = 200
            ),
            EmotionType.SADNESS to ProsodyParams(
                pitchShift = -15f, rateScale = 0.8f, volumeScale = 0.7f,
                pauseBeforeMs = 300, pauseAfterMs = 500
            ),
            EmotionType.ANGER to ProsodyParams(
                pitchShift = 5f, rateScale = 1.2f, volumeScale = 1.2f,
                pauseBeforeMs = 50, pauseAfterMs = 100
            ),
            EmotionType.FEAR to ProsodyParams(
                pitchShift = 20f, rateScale = 1.1f, volumeScale = 0.8f,
                pauseBeforeMs = 200, pauseAfterMs = 300
            ),
            EmotionType.TENDERNESS to ProsodyParams(
                pitchShift = -5f, rateScale = 0.85f, volumeScale = 0.8f,
                pauseBeforeMs = 200, pauseAfterMs = 400
            ),
            EmotionType.MYSTERY to ProsodyParams(
                pitchShift = -10f, rateScale = 0.75f, volumeScale = 0.7f,
                pauseBeforeMs = 400, pauseAfterMs = 600
            ),
            EmotionType.TENSION to ProsodyParams(
                pitchShift = 10f, rateScale = 1.1f, volumeScale = 1.0f,
                pauseBeforeMs = 100, pauseAfterMs = 150
            ),
            EmotionType.EXCITEMENT to ProsodyParams(
                pitchShift = 20f, rateScale = 1.25f, volumeScale = 1.15f,
                pauseBeforeMs = 50, pauseAfterMs = 100
            ),
            EmotionType.MELANCHOLY to ProsodyParams(
                pitchShift = -20f, rateScale = 0.7f, volumeScale = 0.6f,
                pauseBeforeMs = 500, pauseAfterMs = 800
            ),
        )

        fun forEmotion(emotion: EmotionType, intensity: Float = 1.0f): ProsodyParams {
            val base = presets[emotion] ?: neutral()
            return ProsodyParams(
                pitchShift = base.pitchShift * intensity,
                rateScale = 1.0f + (base.rateScale - 1.0f) * intensity,
                volumeScale = 1.0f + (base.volumeScale - 1.0f) * intensity,
                pauseBeforeMs = (base.pauseBeforeMs * intensity).toInt(),
                pauseAfterMs = (base.pauseAfterMs * intensity).toInt(),
                emphasisWords = base.emphasisWords,
                breathingPauses = base.breathingPauses,
            )
        }
    }
}

@Serializable
data class EmotionHint(
    val type: EmotionType,
    val confidence: Float, // 0.0 to 1.0
    val source: HintSource,
)

enum class HintSource {
    PUNCTUATION,      // "!", "?", "..."
    KEYWORDS,         // "whispered", "shouted", "sobbed"
    DIALOGUE_TAG,     // "said John", "Mary whispered"
    SENTENCE_STRUCTURE, // Short sentences = tension, long = calm
    CONTEXT,          // Previous/next sentences
    ML_CLASSIFIER,    // On-device ML model
}