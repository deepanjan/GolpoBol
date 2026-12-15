package com.bookreader.app.presentation.tts

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice as AndroidVoice
import android.util.Log
import com.bookreader.app.domain.model.EmotionProfile
import com.bookreader.app.domain.model.TtsEngine
import com.bookreader.app.domain.model.TtsProgress
import com.bookreader.app.domain.model.TtsProvider
import com.bookreader.app.domain.model.TtsResult
import com.bookreader.app.domain.model.TtsState
import com.bookreader.app.domain.model.Voice
import com.bookreader.app.domain.model.VoiceGender
import com.bookreader.app.domain.model.VoiceStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * On-device narration with the **Android system voice**.
 *
 * Speech is produced entirely on the phone by the Android TextToSpeech framework
 * (no network calls). Emotional prosody is expressed with SSML `<prosody>`
 * (pitch / rate / volume / breaks) plus `<emphasis>` for key words.
 *
 * The interface is the same one the neural voice ([SherpaPiperTtsEngine])
 * implements, so the user can switch between them in the settings.
 */
@Singleton
class SystemTtsEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : TtsEngine {

    private val tag = "SystemTtsEngine"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow<TtsState>(TtsState.Idle(isReady = false))
    override val state: StateFlow<TtsState> = _state.asStateFlow()

    private val _availableVoices = mutableListOf<Voice>()
    override val availableVoices: List<Voice> get() = _availableVoices.toList()

    override var currentVoice: Voice? = null
        private set

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private val isSpeaking = AtomicBoolean(false)
    private val pendingStop = AtomicBoolean(false)

    /** Global prosody multipliers applied on top of the per-sentence emotion. */
    private var globalSpeed = 1.0f
    private var globalPitch = 1.0f
    private var globalVolume = 1.0f

    private var activeContinuation: CancellableContinuation<TtsResult>? = null
    private var activeUtteranceId: String? = null

    init {
        // Warm the engine up so the first "Play" starts immediately.
        scope.launch { initialize() }
    }

    override suspend fun initialize(): TtsResult = withContext(Dispatchers.Main) {
        if (isInitialized) return@withContext TtsResult.Success(0)

        _state.value = TtsState.Initializing(progress = 0f)

        val result = suspendCancellableCoroutine<TtsResult> { cont ->
            val engine = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    loadVoices()
                    isInitialized = true
                    _state.value = TtsState.Idle(isReady = true)
                    cont.resume(TtsResult.Success(0))
                } else {
                    Log.e(tag, "TextToSpeech init failed: $status")
                    _state.value = TtsState.Error("Text engine unavailable", recoverable = true)
                    cont.resume(TtsResult.Error("Text engine unavailable"))
                }
            }
            tts = engine
        }

        result
    }

    private fun loadVoices() {
        val engine = tts ?: return
        val systemVoices = try {
            engine.voices.orEmpty()
        } catch (e: Exception) {
            Log.w(tag, "Unable to enumerate voices", e)
            emptyList()
        }

        val voices = systemVoices
            .filter { !it.isNetworkConnectionRequired }
            .map { av -> av.toDomainVoice() }
            .distinctBy { it.id }

        _availableVoices.clear()
        _availableVoices.addAll(voices)

        if (currentVoice == null) {
            currentVoice = voices.firstOrNull { it.language.startsWith("en") } ?: voices.firstOrNull()
        }
    }

    private fun AndroidVoice.toDomainVoice(): Voice {
        val locale = this.locale ?: Locale.getDefault()
        return Voice(
            id = name,
            name = name.substringAfterLast('/').replace('_', ' '),
            language = "${locale.language}-${locale.country}",
            gender = when {
                name.contains("female", true) -> VoiceGender.FEMALE
                name.contains("male", true) -> VoiceGender.MALE
                else -> VoiceGender.NEUTRAL
            },
            style = VoiceStyle.NARRATOR,
            provider = TtsProvider.LOCAL_ANDROID,
            emotionSupport = false,
            sampleRate = 22050,
        )
    }

    override suspend fun speak(
        text: String,
        profile: EmotionProfile,
        onProgress: (TtsProgress) -> Unit,
    ): TtsResult {
        if (!isInitialized) {
            initialize()
        }
        val voice = currentVoice
        val ssml = SsmlGenerator.generate(text, profile, voice)
        return speakSsml(ssml, onProgress)
    }

    override suspend fun speakSsml(
        ssml: String,
        onProgress: (TtsProgress) -> Unit,
    ): TtsResult = withContext(Dispatchers.Main) {
        val engine = tts
        if (engine == null || !isInitialized) {
            _state.value = TtsState.Error("TTS engine not ready", recoverable = true)
            return@withContext TtsResult.Error("TTS engine not ready")
        }

        pendingStop.set(false)
        isSpeaking.set(true)

        val utteranceId = "utt-${System.currentTimeMillis()}"
        activeUtteranceId = utteranceId

        val plain = SsmlGenerator.stripTags(ssml)
        val sentenceCount = plain.split(Regex("(?<=[.!?])\\s+")).count { it.isNotBlank() }
        _state.value = TtsState.Speaking(
            currentSentenceIndex = 0,
            totalSentences = sentenceCount,
            progress = 0f,
        )

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {
                onProgress(TtsProgress.Started(id ?: utteranceId))
            }

            override fun onDone(id: String?) {
                onProgress(TtsProgress.Completed(id ?: utteranceId))
                finishWith(TtsResult.Success(0))
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                onProgress(TtsProgress.Error(id ?: utteranceId, "Utterance failed"))
                finishWith(TtsResult.Error("Utterance failed"))
            }

            override fun onError(id: String?, errorCode: Int) {
                onProgress(TtsProgress.Error(id ?: utteranceId, "Error $errorCode"))
                finishWith(TtsResult.Error("Error $errorCode"))
            }
        })

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, globalVolume.coerceIn(0f, 1f))
        }

        // Suspend first so the completion callback always finds a continuation.
        suspendCancellableCoroutine<TtsResult> { cont ->
            activeContinuation = cont
            cont.invokeOnCancellation {
                engine.stop()
                isSpeaking.set(false)
            }

            val queued = try {
                engine.speak(ssml, TextToSpeech.QUEUE_ADD, params, utteranceId)
            } catch (e: Exception) {
                Log.e(tag, "speak failed", e)
                TextToSpeech.ERROR
            }

            if (queued != TextToSpeech.SUCCESS) {
                isSpeaking.set(false)
                activeContinuation = null
                _state.value = TtsState.Error("Could not start narration", recoverable = true)
                cont.resume(TtsResult.Error("Could not start narration"))
            }
        }
    }

    private fun finishWith(result: TtsResult) {
        val cont = activeContinuation
        activeContinuation = null
        activeUtteranceId = null
        isSpeaking.set(false)
        if (!pendingStop.get()) {
            _state.value = TtsState.Idle(isReady = true)
        }
        if (cont?.isActive == true) {
            cont.resume(result)
        }
    }

    override fun pause() {
        if (isSpeaking.get()) {
            tts?.stop()
            pendingStop.set(true)
            _state.value = TtsState.Paused(currentSentenceIndex = 0)
            finishWith(TtsResult.Success(0))
        }
    }

    override fun resume() {
        if (!isSpeaking.get()) {
            pendingStop.set(false)
            _state.value = TtsState.Idle(isReady = true)
        }
    }

    override fun stop() {
        pendingStop.set(true)
        isSpeaking.set(false)
        tts?.stop()
        val cont = activeContinuation
        activeContinuation = null
        activeUtteranceId = null
        _state.value = TtsState.Stopped
        if (cont?.isActive == true) {
            cont.resume(TtsResult.Success(0))
        }
    }

    override fun setVoice(voiceId: String): Boolean {
        val voice = _availableVoices.firstOrNull { it.id == voiceId } ?: return false
        currentVoice = voice
        val androidVoice = tts?.voices?.firstOrNull { it.name == voiceId }
        if (androidVoice != null) {
            tts?.voice = androidVoice
        } else {
            tts?.language = Locale.forLanguageTag(voice.language)
        }
        return true
    }

    override fun setGlobalProsody(speed: Float, pitch: Float, volume: Float) {
        globalSpeed = speed.coerceIn(0.25f, 4f)
        globalPitch = pitch.coerceIn(0.25f, 4f)
        globalVolume = volume.coerceIn(0f, 1f)
        tts?.setSpeechRate(globalSpeed)
        tts?.setPitch(globalPitch)
    }

    /** Release the underlying text-to-speech engine. */
    fun release() {
        stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }
}

/**
 * Builds SSML for a sentence, mapping the detected emotion onto prosody.
 */
object SsmlGenerator {

    fun generate(text: String, profile: EmotionProfile, voice: Voice?): String {
        val prosody = profile.prosody
        val escaped = escapeXml(text)

        val lang = voice?.language ?: "en-US"
        val pitch = formatPitch(prosody.pitchShift)
        val rate = formatRate(prosody.rateScale)
        val volume = formatVolume(prosody.volumeScale)

        val builder = StringBuilder()
        builder.append("<speak version=\"1.0\" xmlns=\"http://www.w3.org/2001/10/synthesis\" xml:lang=\"")
            .append(lang)
            .append("\">")
            .append("<prosody pitch=\"").append(pitch)
            .append("\" rate=\"").append(rate)
            .append("\" volume=\"").append(volume)
            .append("\">")

        if (prosody.pauseBeforeMs > 0) {
            builder.append("<break time=\"").append(prosody.pauseBeforeMs).append("ms\"/>")
        }

        builder.append(addEmphasis(escaped, prosody.emphasisWords))

        if (prosody.pauseAfterMs > 0) {
            builder.append("<break time=\"").append(prosody.pauseAfterMs).append("ms\"/>")
        }

        builder.append("</prosody></speak>")
        return builder.toString()
    }

    /** Removes the SSML wrappers so the text can be measured/displayed. */
    fun stripTags(ssml: String): String = ssml
        .replace(Regex("<[^>]*>"), "")
        .replace("\u0026lt;", "<")
        .replace("\u0026gt;", ">")
        .replace("\u0026quot;", "\"")
        .replace("\u0026apos;", "'")
        .replace("\u0026amp;", "\u0026")
        .trim()

    private fun escapeXml(text: String): String = text
        .replace("\u0026", "\u0026amp;")
        .replace("<", "\u0026lt;")
        .replace(">", "\u0026gt;")
        .replace("\"", "\u0026quot;")
        .replace("'", "\u0026apos;")

    private fun formatPitch(shift: Float): String = when {
        shift > 0 -> "+${shift.toInt()}%"
        shift < 0 -> "${shift.toInt()}%"
        else -> "medium"
    }

    private fun formatRate(scale: Float): String = when {
        scale >= 1.5 -> "x-fast"
        scale >= 1.25 -> "fast"
        scale >= 0.75 -> "medium"
        scale >= 0.5 -> "slow"
        else -> "x-slow"
    }

    private fun formatVolume(scale: Float): String = when {
        scale >= 1.5 -> "x-loud"
        scale >= 1.25 -> "loud"
        scale >= 0.75 -> "medium"
        scale >= 0.5 -> "soft"
        else -> "x-soft"
    }

    private fun addEmphasis(text: String, emphasisIndices: List<Int>): String {
        if (emphasisIndices.isEmpty()) return text
        val words = text.split(" ")
        val builder = StringBuilder()
        words.forEachIndexed { index, word ->
            if (index in emphasisIndices) {
                builder.append("<emphasis level=\"strong\">").append(word).append("</emphasis> ")
            } else {
                builder.append(word).append(' ')
            }
        }
        return builder.toString().trim()
    }
}
