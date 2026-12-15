package com.bookreader.app.domain.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable

// TTS Engine State
sealed interface TtsState {
    data class Idle(val isReady: Boolean = false) : TtsState
    data class Initializing(val progress: Float) : TtsState
    data class Speaking(
        val currentSentenceIndex: Int,
        val totalSentences: Int,
        val currentWordIndex: Int? = null,
        val progress: Float = 0f
    ) : TtsState
    data class Paused(val currentSentenceIndex: Int) : TtsState
    data class Error(val message: String, val recoverable: Boolean = true) : TtsState
    data object Stopped : TtsState
}

// TTS Progress callbacks
sealed interface TtsProgress {
    data class Started(val utteranceId: String) : TtsProgress
    data class WordBoundary(val utteranceId: String, val wordIndex: Int, val wordStart: Int, val wordEnd: Int) : TtsProgress
    data class SentenceBoundary(val utteranceId: String, val sentenceIndex: Int) : TtsProgress
    data class ChunkPlayed(val bytesPlayed: Long, val totalBytes: Long) : TtsProgress
    data class Completed(val utteranceId: String) : TtsProgress
    data class Error(val utteranceId: String, val error: String) : TtsProgress
}

@Serializable
data class Voice(
    val id: String,
    val name: String,
    val language: String,
    val gender: VoiceGender,
    val style: VoiceStyle,
    val provider: TtsProvider,
    val emotionSupport: Boolean = false,
    val sampleRate: Int = 22050,
    val modelSizeMb: Int = 0,
    val requiresDownload: Boolean = false,
    val downloadUrl: String? = null,
)

sealed interface TtsResult {
    data class Success(val audioDurationMs: Long) : TtsResult
    data class Error(val message: String, val recoverable: Boolean = true) : TtsResult
}

// SSML Generation
data class SsmlConfig(
    val pitch: String = "medium",      // x-low, low, medium, high, x-high, or percentage
    val rate: String = "medium",       // x-slow, slow, medium, fast, x-fast, or percentage
    val volume: String = "medium",     // silent, x-soft, soft, medium, loud, x-loud, or decibels
    val emphasis: String = "none",     // none, strong, moderate, reduced
    val breakBeforeMs: Int = 0,
    val breakAfterMs: Int = 0,
    val voiceName: String? = null,
) {
    fun toSsml(text: String, lang: String = "en-US"): String {
        val escapedText = text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
        
        return """
            <speak version="1.0" xmlns="http://www.w3.org/2001/10/synthesis" xml:lang="$lang">
                <prosody pitch="$pitch" rate="$rate" volume="$volume">
                    <break time="${breakBeforeMs}ms"/>
                    $escapedText
                    <break time="${breakAfterMs}ms"/>
                </prosody>
            </speak>
        """.trimIndent()
    }
    
    companion object {
        fun fromProsody(params: ProsodyParams, voice: Voice): SsmlConfig {
            return SsmlConfig(
                pitch = formatPitch(params.pitchShift),
                rate = formatRate(params.rateScale),
                volume = formatVolume(params.volumeScale),
                breakBeforeMs = params.pauseBeforeMs,
                breakAfterMs = params.pauseAfterMs,
            )
        }
        
        private fun formatPitch(shift: Float): String {
            return when {
                shift > 0 -> "+${shift}%"
                shift < 0 -> "${shift}%"
                else -> "medium"
            }
        }
        
        private fun formatRate(scale: Float): String {
            return when {
                scale >= 1.5 -> "x-fast"
                scale >= 1.25 -> "fast"
                scale >= 0.75 -> "medium"
                scale >= 0.5 -> "slow"
                else -> "x-slow"
            }
        }
        
        private fun formatVolume(scale: Float): String {
            return when {
                scale >= 1.5 -> "x-loud"
                scale >= 1.25 -> "loud"
                scale >= 0.75 -> "medium"
                scale >= 0.5 -> "soft"
                else -> "x-soft"
            }
        }
    }
}

// TTS Engine Interface
interface TtsEngine {
    val state: StateFlow<TtsState>
    val availableVoices: List<Voice>
    val currentVoice: Voice?
    
    suspend fun initialize(): TtsResult
    suspend fun speak(text: String, profile: EmotionProfile, onProgress: (TtsProgress) -> Unit): TtsResult
    suspend fun speakSsml(ssml: String, onProgress: (TtsProgress) -> Unit): TtsResult
    fun pause()
    fun resume()
    fun stop()
    fun setVoice(voiceId: String): Boolean
    fun setGlobalProsody(speed: Float, pitch: Float, volume: Float)
}

// TTS Progress Listener for Android TTS
interface TtsUtteranceListener {
    fun onStart(utteranceId: String)
    fun onDone(utteranceId: String)
    fun onError(utteranceId: String, errorCode: Int)
    fun onRangeStart(utteranceId: String, start: Int, end: Int, isWord: Boolean)
}