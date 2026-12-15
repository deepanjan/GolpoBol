package com.bookreader.app.presentation.tts

import android.content.Context
import com.bookreader.app.domain.emotion.EmotionAnalyzer
import com.bookreader.app.domain.model.EmotionProfile
import com.bookreader.app.domain.model.EmotionType
import com.bookreader.app.domain.model.ProcessedChapter
import com.bookreader.app.domain.model.ProsodyParams
import com.bookreader.app.domain.model.Sentence
import com.bookreader.app.domain.model.TtsEngine
import com.bookreader.app.domain.model.TtsProgress
import com.bookreader.app.domain.model.TtsProvider
import com.bookreader.app.domain.model.TtsResult
import com.bookreader.app.domain.model.TtsState
import com.bookreader.app.domain.repository.BookRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates emotion analysis, sentence-by-sentence narration and the
 * highlight callbacks consumed by the reader UI.
 *
 * Two voices are available, both running completely on the phone:
 *  * [systemEngine] - the Android TextToSpeech voice (always available),
 *  * [neuralEngine] - the Piper neural voice (sherpa-onnx, 63 MB model).
 *
 * The user picks one in the settings; if the neural voice cannot be loaded the
 * app falls back to the system voice automatically.
 */
@Singleton
class TtsManager @Inject constructor(
    private val systemEngine: SystemTtsEngine,
    private val neuralEngine: SherpaPiperTtsEngine,
    private val emotionAnalyzer: EmotionAnalyzer,
    private val bookRepository: BookRepository,
    @ApplicationContext private val context: Context,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _ttsState = MutableStateFlow<TtsState>(TtsState.Idle())
    val ttsState: StateFlow<TtsState> = _ttsState.asStateFlow()

    private val _currentSentenceIndex = MutableStateFlow(-1)
    val currentSentenceIndex: StateFlow<Int> = _currentSentenceIndex.asStateFlow()

    /** Sentence the narration should continue from. */
    val startPosition: Int get() = resumeIndex

    /** Character offset of the word that is being spoken (inside the sentence). */
    private val _currentWordOffset = MutableStateFlow<Int?>(null)
    val currentWordOffset: StateFlow<Int?> = _currentWordOffset.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private var currentChapter: ProcessedChapter? = null
    private var currentSentences: List<Sentence> = emptyList()
    private var emotionProfiles: List<EmotionProfile> = emptyList()
    private var playbackJob: Job? = null
    private var resumeIndex = 0

    /** The voice the user picked in the settings. */
    @Volatile
    private var preferredProvider: TtsProvider = TtsProvider.LOCAL_PIPER

    /** True when the neural voice is currently selected. */
    val usesNeuralVoice: Boolean get() = preferredProvider == TtsProvider.LOCAL_PIPER

    init {
        // Remember which voice the user wants.
        scope.launch {
            bookRepository.getPreferences().collect { prefs ->
                val provider = prefs?.preferredTtsProvider ?: TtsProvider.LOCAL_PIPER
                val changed = provider != preferredProvider
                preferredProvider = provider
                // When the neural voice is picked, the model is loaded right
                // away so the first sentence is spoken without waiting.
                if (changed && provider == TtsProvider.LOCAL_PIPER) {
                    neuralEngine.prepare()
                }
            }
        }
    }

    /**
     * Loads the neural model in the background, so the first sentence is
     * spoken without waiting. Called when a book is opened.
     */
    fun prepareVoice() {
        if (preferredProvider == TtsProvider.LOCAL_PIPER) {
            neuralEngine.prepare()
        }
    }

    /** The engine that is used for the next sentence. */
    private val activeEngine: TtsEngine
        get() = if (usesNeuralVoice) neuralEngine else systemEngine

    fun startReading(chapter: ProcessedChapter, startAt: Int = 0) {
        stop()
        currentChapter = chapter
        currentSentences = chapter.sentences
        resumeIndex = startAt.coerceIn(0, maxOf(0, currentSentences.size - 1))

        // Pre-analyse the emotional tone of every sentence off the main thread.
        scope.launch(Dispatchers.Default) {
            emotionProfiles = emotionAnalyzer.analyzeBatch(currentSentences)
            startPlayback(resumeIndex)
        }
    }

    private fun startPlayback(fromIndex: Int) {
        // A previous run must not continue - otherwise two voices would talk
        // over each other.
        playbackJob?.cancel()
        playbackJob = null

        val start = fromIndex.coerceIn(0, (currentSentences.size - 1).coerceAtLeast(0))
        _isPlaying.value = true
        _currentSentenceIndex.value = start
        _currentWordOffset.value = null

        // Keep the narration alive (and controllable) outside the app.
        runCatching { TtsForegroundService.start(context) }

        playbackJob = scope.launch(Dispatchers.IO) {
            var sentenceIndex = start

            while (sentenceIndex < currentSentences.size && _isPlaying.value) {
                val sentence = currentSentences[sentenceIndex]
                val emotionProfile = emotionProfiles.getOrElse(sentenceIndex) { neutralProfile() }

                _currentSentenceIndex.value = sentenceIndex
                _currentWordOffset.value = null
                _ttsState.value = TtsState.Speaking(
                    currentSentenceIndex = sentenceIndex,
                    totalSentences = currentSentences.size,
                    progress = sentenceIndex.toFloat() / currentSentences.size,
                )

                val engine = activeEngine
                var result = engine.speak(sentence.text, emotionProfile) { progress ->
                    when (progress) {
                        is TtsProgress.WordBoundary -> _currentWordOffset.value = progress.wordStart
                        is TtsProgress.SentenceBoundary -> Unit
                        is TtsProgress.Started -> Unit
                        is TtsProgress.Completed -> Unit
                        is TtsProgress.ChunkPlayed -> Unit
                        is TtsProgress.Error -> Unit
                    }
                }

                // The neural voice could not be loaded or failed - fall back to
                // the phone's own voice so the narration continues.
                if (result is TtsResult.Error && engine === neuralEngine && _isPlaying.value) {
                    preferredProvider = TtsProvider.LOCAL_ANDROID
                    result = systemEngine.speak(sentence.text, emotionProfile) { progress ->
                        when (progress) {
                            is TtsProgress.WordBoundary -> _currentWordOffset.value = progress.wordStart
                            else -> Unit
                        }
                    }
                }

                // Paused or stopped while this sentence was being spoken.
                if (!_isPlaying.value) break

                if (result is TtsResult.Error && !result.recoverable) {
                    _ttsState.value = TtsState.Error(result.message, recoverable = false)
                    break
                }

                sentenceIndex++
                resumeIndex = sentenceIndex

                // A short breath between sentences.
                if (sentenceIndex < currentSentences.size && _isPlaying.value) {
                    delay(120)
                }
            }

            if (_isPlaying.value) {
                _isPlaying.value = false
                _ttsState.value = TtsState.Idle(isReady = true)
                _currentSentenceIndex.value = resumeIndex.coerceAtMost(maxOf(0, currentSentences.size - 1))
                _currentWordOffset.value = null
            }
        }
    }

    private fun neutralProfile() = EmotionProfile(
        primary = EmotionType.NEUTRAL,
        intensity = 0f,
        prosody = ProsodyParams(),
    )

    fun pause() {
        _isPlaying.value = false
        systemEngine.pause()
        neuralEngine.pause()
        _ttsState.value = TtsState.Paused(currentSentenceIndex = _currentSentenceIndex.value)
    }

    fun resume() {
        if (!_isPlaying.value && currentChapter != null && currentSentences.isNotEmpty()) {
            resumeIndex = _currentSentenceIndex.value.coerceAtLeast(0)
            _isPlaying.value = true
            // The paused sentence is spoken again from the beginning, so the
            // engine has to be reset before the playback starts.
            systemEngine.stop()
            neuralEngine.stop()
            startPlayback(resumeIndex)
        }
    }

    fun stop() {
        _isPlaying.value = false
        playbackJob?.cancel()
        playbackJob = null
        systemEngine.stop()
        neuralEngine.stop()
        _ttsState.value = TtsState.Stopped
        _currentSentenceIndex.value = -1
        _currentWordOffset.value = null
        runCatching { TtsForegroundService.stop(context) }
    }

    fun seekToSentence(index: Int) {
        if (index in 0 until currentSentences.size) {
            resumeIndex = index
            _currentSentenceIndex.value = index
            if (_isPlaying.value) {
                playbackJob?.cancel()
                systemEngine.stop()
                neuralEngine.stop()
                startPlayback(index)
            }
        }
    }

    fun nextSentence() {
        val next = _currentSentenceIndex.value + 1
        if (next < currentSentences.size) seekToSentence(next) else stop()
    }

    fun previousSentence() {
        val previous = _currentSentenceIndex.value - 1
        if (previous >= 0) seekToSentence(previous)
    }

    fun setSpeed(speed: Float) {
        systemEngine.setGlobalProsody(speed, 1f, 1f)
        neuralEngine.setGlobalProsody(speed, 1f, 1f)
    }

    fun setPitch(pitch: Float) {
        systemEngine.setGlobalProsody(1f, pitch, 1f)
        neuralEngine.setGlobalProsody(1f, pitch, 1f)
    }

    fun setVolume(volume: Float) {
        systemEngine.setGlobalProsody(1f, 1f, volume)
        neuralEngine.setGlobalProsody(1f, 1f, volume)
    }

    /** Release the speech engine (called when the app is torn down). */
    fun release() {
        stop()
        systemEngine.release()
        neuralEngine.release()
    }
}
