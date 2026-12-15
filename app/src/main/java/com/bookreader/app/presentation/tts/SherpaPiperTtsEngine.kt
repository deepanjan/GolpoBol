package com.bookreader.app.presentation.tts

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.PlaybackParams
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
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * **Neural on-device voice** (Piper / VITS) running through sherpa-onnx.
 *
 * Everything happens on the phone: the model (`en_US-amy-low`, 63 MB) is part
 * of the APK and is executed by the bundled native library - no network, no
 * cloud service.
 *
 * The emotional tone of a sentence is expressed with the knobs the model
 * offers:
 *  * **rate** - the model generates the audio faster / slower,
 *  * **pitch** - the audio is played back slightly faster / slower which
 *    raises / lowers the voice (the generation speed is corrected so the
 *    duration stays the same),
 *  * **volume** - the AudioTrack volume,
 *  * **pauses** - short silences before and after the sentence.
 *
 * If the model or the native library cannot be loaded the engine reports an
 * error and the app falls back to the Android system voice.
 */
@Singleton
class SherpaPiperTtsEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : TtsEngine {

    private val tag = "SherpaPiper"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow<TtsState>(TtsState.Idle(isReady = false))
    override val state: StateFlow<TtsState> = _state.asStateFlow()

    private val _availableVoices = mutableListOf<Voice>()
    override val availableVoices: List<Voice> get() = _availableVoices.toList()

    override var currentVoice: Voice? = null
        private set

    private var tts: OfflineTts? = null
    private var isInitialized = false

    /** Global prosody multipliers applied on top of the per-sentence emotion. */
    private var globalSpeed = 1.0f
    private var globalPitch = 1.0f
    private var globalVolume = 1.0f

    @Volatile
    private var activeTrack: AudioTrack? = null

    private val stopped = AtomicBoolean(false)

    init {
        // Nothing is loaded here - the 63 MB model is only loaded when the
        // user actually starts the narration (see [prepare]).
    }

    /**
     * Loads the model in the background so the first sentence is spoken
     * without a delay.
     */
    fun prepare() {
        scope.launch {
            if (!isInitialized) initialize()
        }
    }

    override suspend fun initialize(): TtsResult = withContext(Dispatchers.IO) {
        if (isInitialized) return@withContext TtsResult.Success(0)

        _state.value = TtsState.Initializing(progress = 0f)
        try {
            val engine = createEngine()

            tts = engine
            isInitialized = true

            _availableVoices.clear()
            _availableVoices.add(
                Voice(
                    id = "piper-amy-low",
                    name = "Amy (neural voice)",
                    language = "en-US",
                    gender = VoiceGender.FEMALE,
                    style = VoiceStyle.STORYTELLER,
                    provider = TtsProvider.LOCAL_PIPER,
                    emotionSupport = true,
                    sampleRate = 22050,
                    modelSizeMb = 77,
                )
            )
            currentVoice = _availableVoices.first()

            _state.value = TtsState.Idle(isReady = true)
            TtsResult.Success(0)
        } catch (e: Throwable) {
            Log.e(tag, "Could not initialise the neural voice", e)
            _state.value = TtsState.Error("Neural voice unavailable", recoverable = true)
            TtsResult.Error("Neural voice unavailable: ${e.message}")
        }
    }

    override suspend fun speak(
        text: String,
        profile: EmotionProfile,
        onProgress: (TtsProgress) -> Unit,
    ): TtsResult {
        var engine = tts
        if (engine == null) {
            val initResult = initialize()
            if (initResult is TtsResult.Error) return initResult
            engine = tts
        }
        if (engine == null) return TtsResult.Error("Neural voice is not ready")

        val clean = text.trim()
        if (clean.isEmpty()) return TtsResult.Success(0L)

        val prosody = profile.prosody
        // Pitch is emulated with the playback rate; the generation speed is
        // corrected so that the length of the sentence does not change.
        val pitchFactor = (globalPitch * (1f + prosody.pitchShift / 100f)).coerceIn(0.6f, 1.6f)
        val speed = (globalSpeed * prosody.rateScale).coerceIn(0.5f, 2.0f)
        val volume = (globalVolume * prosody.volumeScale).coerceIn(0f, 1f)
        val generateSpeed = (speed / pitchFactor).coerceIn(0.4f, 2.5f)

        val utteranceId = "piper-${System.currentTimeMillis()}"
        onProgress(TtsProgress.Started(utteranceId))
        _state.value = TtsState.Speaking(currentSentenceIndex = 0, totalSentences = 1, progress = 0f)

        val audio = withContext(Dispatchers.Default) {
            try {
                engine.generate(clean, 0, generateSpeed)
            } catch (e: Throwable) {
                Log.e(tag, "Generation failed", e)
                null
            }
        }
        if (audio == null) return TtsResult.Error("The neural voice could not speak this sentence")

        val samples = audio.samples
        if (samples.isEmpty()) return TtsResult.Success(0L)

        if (prosody.pauseBeforeMs > 0) delay(prosody.pauseBeforeMs.toLong())

        val finished = play(
            samples = samples,
            sampleRate = audio.sampleRate,
            playbackRate = pitchFactor,
            volume = volume,
            text = clean,
            utteranceId = utteranceId,
            onProgress = onProgress,
        )

        if (prosody.pauseAfterMs > 0) delay(prosody.pauseAfterMs.toLong())

        if (!finished) {
            _state.value = TtsState.Idle(isReady = true)
            return TtsResult.Success(0L)
        }

        onProgress(TtsProgress.Completed(utteranceId))
        _state.value = TtsState.Idle(isReady = true)
        return TtsResult.Success(
            samples.size.toLong() * 1000L / audio.sampleRate.toLong().coerceAtLeast(1L)
        )
    }

    /** Piper does not understand SSML - the tags are removed and the text spoken. */
    override suspend fun speakSsml(
        ssml: String,
        onProgress: (TtsProgress) -> Unit,
    ): TtsResult = speak(
        SsmlGenerator.stripTags(ssml),
        com.bookreader.app.domain.model.EmotionProfile(
            primary = com.bookreader.app.domain.model.EmotionType.NEUTRAL,
            intensity = 0f,
            prosody = com.bookreader.app.domain.model.ProsodyParams(),
        ),
        onProgress,
    )

    private suspend fun play(
        samples: FloatArray,
        sampleRate: Int,
        playbackRate: Float,
        volume: Float,
        text: String,
        utteranceId: String,
        onProgress: (TtsProgress) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        val minBuffer = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_FLOAT,
        )
        val bufferSize = maxOf(minBuffer, CHUNK_SAMPLES * 4 * 4)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Throwable) {
            Log.e(tag, "Could not open the audio track", e)
            return@withContext false
        }

        activeTrack = track
        stopped.set(false)
        val words = splitWords(text)
        val totalFrames = samples.size

        try {
            track.setVolume(volume)
            if (playbackRate != 1f) {
                // AudioTrack.setPlaybackRate(float) is not part of the public
                // SDK, so PlaybackParams is used to change the speed (and with
                // it the pitch) of the voice.
                runCatching {
                    track.playbackParams = PlaybackParams().setSpeed(playbackRate)
                }
            }
            track.play()

            var offset = 0
            var lastWord = -1
            while (offset < samples.size && !stopped.get()) {
                val chunk = minOf(CHUNK_SAMPLES, samples.size - offset)
                val written = track.write(samples, offset, chunk, AudioTrack.WRITE_BLOCKING)
                if (written < 0) break
                offset += written

                val head = track.playbackHeadPosition.toLong() and 0xFFFFFFFFL
                val fraction = if (totalFrames > 0) {
                    (head.toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                if (words.isNotEmpty()) {
                    val wordIndex = (fraction * words.size).toInt().coerceIn(0, words.lastIndex)
                    if (wordIndex != lastWord) {
                        lastWord = wordIndex
                        val word = words[wordIndex]
                        onProgress(
                            TtsProgress.WordBoundary(
                                utteranceId = utteranceId,
                                wordIndex = wordIndex,
                                wordStart = word.second,
                                wordEnd = word.third,
                            )
                        )
                    }
                }
                onProgress(TtsProgress.ChunkPlayed(offset.toLong(), samples.size.toLong()))
            }

            // Wait until the buffered audio has been played out.
            if (!stopped.get()) {
                val deadline = System.currentTimeMillis() + 30_000
                while (System.currentTimeMillis() < deadline) {
                    val head = track.playbackHeadPosition.toLong() and 0xFFFFFFFFL
                    if (head >= totalFrames || stopped.get()) break
                    delay(20)
                }
            }
            !stopped.get()
        } catch (e: Throwable) {
            Log.e(tag, "Playback failed", e)
            false
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
            activeTrack = null
        }
    }

    /** Splits the text into words with their character offsets. */
    private fun splitWords(text: String): List<Triple<String, Int, Int>> {
        val result = mutableListOf<Triple<String, Int, Int>>()
        var index = 0
        while (index < text.length) {
            while (index < text.length && text[index].isWhitespace()) index++
            if (index >= text.length) break
            val start = index
            while (index < text.length && !text[index].isWhitespace()) index++
            result.add(Triple(text.substring(start, index), start, index))
        }
        return result
    }

    override fun pause() {
        runCatching { activeTrack?.pause() }
        _state.value = TtsState.Paused(currentSentenceIndex = 0)
    }

    override fun resume() {
        runCatching { activeTrack?.play() }
        _state.value = TtsState.Idle(isReady = true)
    }

    override fun stop() {
        stopped.set(true)
        val track = activeTrack
        runCatching { track?.stop() }
        _state.value = TtsState.Stopped
    }

    override fun setVoice(voiceId: String): Boolean {
        val voice = _availableVoices.firstOrNull { it.id == voiceId } ?: return false
        currentVoice = voice
        return true
    }

    override fun setGlobalProsody(speed: Float, pitch: Float, volume: Float) {
        globalSpeed = speed.coerceIn(0.25f, 4f)
        globalPitch = pitch.coerceIn(0.25f, 4f)
        globalVolume = volume.coerceIn(0f, 1f)
    }

    /** Frees the native model (about 200 MB of RAM). */
    fun release() {
        stop()
        runCatching { tts?.release() }
        tts = null
        isInitialized = false
        _state.value = TtsState.Idle(isReady = false)
    }

    /**
     * Creates the sherpa-onnx voice.
     *
     * The model is read straight out of the APK. If that does not work on a
     * device, the model is copied to the file system and loaded from there.
     */
    private fun createEngine(): OfflineTts {
        val espeakDir = prepareEspeakData()

        try {
            return OfflineTts(context.assets, buildConfig(ASSET_MODEL, ASSET_TOKENS, espeakDir.absolutePath))
        } catch (e: Throwable) {
            Log.w(tag, "Loading the model from the assets failed - copying it to the file system", e)
        }

        val modelDir = File(context.filesDir, "tts_models/vits-piper-en_US-amy-low")
        modelDir.mkdirs()
        val modelFile = File(modelDir, "en_US-amy-low.onnx")
        val tokensFile = File(modelDir, "tokens.txt")
        if (!modelFile.exists() || modelFile.length() < 1024L) {
            copyAssetFile(ASSET_MODEL, modelFile)
        }
        if (!tokensFile.exists()) {
            copyAssetFile(ASSET_TOKENS, tokensFile)
        }
        return OfflineTts(
            context.assets,
            buildConfig(modelFile.absolutePath, tokensFile.absolutePath, espeakDir.absolutePath),
        )
    }

    private fun buildConfig(model: String, tokens: String, espeakDir: String): OfflineTtsConfig {
        val vits = OfflineTtsVitsModelConfig(
            model = model,
            lexicon = "",
            tokens = tokens,
            dataDir = espeakDir,
            dictDir = "",
            noiseScale = 0.667f,
            noiseScaleW = 0.8f,
            lengthScale = 1.0f,
        )
        val modelConfig = OfflineTtsModelConfig(
            vits = vits,
            numThreads = 2,
            debug = false,
            provider = "cpu",
        )
        return OfflineTtsConfig(
            model = modelConfig,
            ruleFsts = "",
            ruleFars = "",
            maxNumSentences = 1,
            silenceScale = 0.2f,
        )
    }

    /** Copies a single file out of the APK. */
    private fun copyAssetFile(assetPath: String, target: File) {
        target.parentFile?.mkdirs()
        context.assets.open(assetPath).use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
    }

    /**
     * The espeak-ng data (the phoneme tables Piper needs) has to be a real
     * directory on the file system, so it is copied out of the APK once.
     */
    private fun prepareEspeakData(): File {
        val target = File(context.filesDir, "tts_models/espeak-ng-data")
        if (!File(target, "phondata").exists()) {
            target.deleteRecursively()
            copyAssetDirectory(ASSET_ESPEAK, target)
        }
        return target
    }

    private fun copyAssetDirectory(assetPath: String, target: File) {
        val children = context.assets.list(assetPath) ?: return
        if (!target.exists()) target.mkdirs()
        for (child in children) {
            val childAsset = "$assetPath/$child"
            val childTarget = File(target, child)
            // A folder cannot be opened as a file - that is how folders are
            // recognised (the asset list has no trailing slash).
            val isDirectory = runCatching {
                context.assets.open(childAsset).close()
                false
            }.getOrDefault(true)

            if (isDirectory) {
                copyAssetDirectory(childAsset, childTarget)
            } else {
                context.assets.open(childAsset).use { input ->
                    childTarget.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
    }

    private companion object {
        const val ASSET_MODEL_DIR = "tts-models/vits-piper-en_US-amy-low"
        const val ASSET_MODEL = "$ASSET_MODEL_DIR/en_US-amy-low.onnx"
        const val ASSET_TOKENS = "$ASSET_MODEL_DIR/tokens.txt"
        const val ASSET_ESPEAK = "$ASSET_MODEL_DIR/espeak-ng-data"
        const val CHUNK_SAMPLES = 4096
    }
}
