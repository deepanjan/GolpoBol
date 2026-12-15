package com.bookreader.app.presentation.reader

import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.BookFormat
import com.bookreader.app.domain.model.Chapter
import com.bookreader.app.domain.model.ProcessedChapter
import com.bookreader.app.domain.model.TtsState
import com.bookreader.app.domain.model.UserPreferences
import com.bookreader.app.domain.parser.ChapterProcessor
import com.bookreader.app.domain.parser.PdfPageRenderer
import com.bookreader.app.domain.repository.BookRepository
import com.bookreader.app.domain.usecase.ParseBookUseCase
import com.bookreader.app.presentation.tts.TtsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BookReaderViewModel @Inject constructor(
    private val bookRepository: BookRepository,
    private val parseBookUseCase: ParseBookUseCase,
    private val pdfPageRenderer: PdfPageRenderer,
    private val ttsManager: TtsManager,
) : ViewModel() {

    private val _bookId = MutableStateFlow(0L)
    val bookId: StateFlow<Long> = _bookId.asStateFlow()

    private val _book = MutableStateFlow<Book?>(null)
    val book: StateFlow<Book?> = _book.asStateFlow()

    private val _chapters = MutableStateFlow<List<Chapter>>(emptyList())
    val chapters: StateFlow<List<Chapter>> = _chapters.asStateFlow()

    private val _currentChapterIndex = MutableStateFlow(0)
    val currentChapterIndex: StateFlow<Int> = _currentChapterIndex.asStateFlow()

    private val _currentChapterContent = MutableStateFlow<ProcessedChapter?>(null)
    val currentChapterContent: StateFlow<ProcessedChapter?> = _currentChapterContent.asStateFlow()

    // TTS state, owned by TtsManager
    val ttsState: StateFlow<TtsState> = ttsManager.ttsState
    val currentSentenceIndex: StateFlow<Int> = ttsManager.currentSentenceIndex
    /** Character offset of the word that is being spoken (inside the sentence). */
    val currentWordOffset: StateFlow<Int?> = ttsManager.currentWordOffset
    val isPlaying: StateFlow<Boolean> = ttsManager.isPlaying

    private val _showTtsControls = MutableStateFlow(true)
    val showTtsControls: StateFlow<Boolean> = _showTtsControls.asStateFlow()

    private val _readingProgress = MutableStateFlow(0f)
    val readingProgress: StateFlow<Float> = _readingProgress.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _preferences = MutableStateFlow<UserPreferences?>(null)
    val preferences: StateFlow<UserPreferences?> = _preferences.asStateFlow()

    private var initialized = false

    /** The chapter that is currently on screen (used to avoid reload loops). */
    private var loadedChapterId: Long? = null

    init {
        // Get the voice ready while the reader is opened.
        ttsManager.prepareVoice()
        viewModelScope.launch {
            bookRepository.getPreferences().collect { prefs ->
                _preferences.value = prefs
            }
        }
        viewModelScope.launch {
            ttsManager.currentSentenceIndex.collect { updateReadingProgress() }
        }
    }

    fun initialize(bookId: Long) {
        if (initialized && _bookId.value == bookId) return
        initialized = true
        _bookId.value = bookId
        loadBook(bookId)
    }

    private fun loadBook(bookId: Long) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Only the first emission is needed. Collecting the whole flow
                // would start a new chapter collector on every book update.
                val book = bookRepository.getBookById(bookId).first()
                if (book != null) {
                    _book.value = book
                    loadChapters(book.id)
                }
            } catch (e: Exception) {
                _error.value = "Failed to load book: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun loadChapters(bookId: Long) {
        viewModelScope.launch {
            bookRepository.getChaptersByBookId(bookId).collect { chapters ->
                _chapters.value = chapters
                if (chapters.isEmpty()) {
                    _currentChapterContent.value = null
                    loadedChapterId = null
                    return@collect
                }
                val lastChapterIndex = _book.value?.lastReadChapterId?.let { id ->
                    chapters.indexOfFirst { it.id == id }
                } ?: -1
                val target = if (lastChapterIndex >= 0) lastChapterIndex else 0

                // Only reload when the chapter actually changed. Otherwise every
                // database update would restart the loading (and re-parsing).
                if (chapters[target].id != loadedChapterId) {
                    _currentChapterIndex.value = target
                    loadChapterContent(chapters[target])
                }
            }
        }
    }

    private fun loadChapterContent(chapter: Chapter) {
        viewModelScope.launch {
            _isLoading.value = true
            loadedChapterId = chapter.id
            // If the narrator is running, it continues on the new page.
            val wasPlaying = ttsManager.isPlaying.value
            try {
                // A full parse is only needed when the database row has no
                // usable content at all (comic pages with almost no OCR text).
                // PDFs are never re-parsed: their pages are rendered on demand
                // and re-parsing a 250 page book would freeze the reader.
                val needsFullParse = _book.value?.format != BookFormat.PDF &&
                    chapter.imagePath == null &&
                    chapter.content.length <= 40

                if (needsFullParse) {
                    val content = parseBookUseCase.parseOnly(_bookId.value)
                    _currentChapterContent.value = content.chapters
                        .firstOrNull { it.chapter.order == chapter.order }
                        ?: ChapterProcessor.processChapter(chapter, _currentChapterIndex.value)
                } else {
                    _currentChapterContent.value = ChapterProcessor.processChapter(
                        chapter,
                        _currentChapterIndex.value,
                    )
                }

                if (wasPlaying) {
                    _currentChapterContent.value?.let { ttsManager.startReading(it, 0) }
                } else {
                    // Clears the highlight of the page we just left.
                    ttsManager.stop()
                }

                // PDF pages are rendered to an image on demand.
                renderPdfPageIfNeeded(chapter)
            } catch (e: Exception) {
                _error.value = "Failed to load chapter: ${e.message}"
                _currentChapterContent.value = ChapterProcessor.processChapter(
                    chapter,
                    _currentChapterIndex.value,
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * PDF books have no artwork in the database - the page image is rendered
     * when the page is opened and then shown above the text.
     */
    private fun renderPdfPageIfNeeded(chapter: Chapter) {
        val book = _book.value ?: return
        if (book.format != BookFormat.PDF) return
        if (chapter.imagePath != null) return

        viewModelScope.launch {
            val path = pdfPageRenderer.renderPage(book, chapter.order) ?: return@launch
            val current = _currentChapterContent.value ?: return@launch
            if (current.chapter.id != chapter.id) return@launch
            _currentChapterContent.value = current.copy(
                chapter = current.chapter.copy(imagePath = path),
            )
        }
    }

    // TTS controls - delegate to TtsManager
    fun onTtsAction(action: TtsAction) {
        when (action) {
            TtsAction.Play -> {
                _currentChapterContent.value?.let { content ->
                    ttsManager.startReading(content, ttsManager.startPosition)
                }
            }
            TtsAction.Pause -> ttsManager.pause()
            TtsAction.Stop -> ttsManager.stop()
            TtsAction.NextSentence -> ttsManager.nextSentence()
            TtsAction.PreviousSentence -> ttsManager.previousSentence()
            is TtsAction.SetSpeed -> ttsManager.setSpeed(action.speed)
            is TtsAction.SeekToSentence -> ttsManager.seekToSentence(action.sentenceIndex)
        }
    }

    fun nextChapter() {
        val list = _chapters.value
        if (_currentChapterIndex.value < list.size - 1) {
            _currentChapterIndex.value++
            loadChapterContent(list[_currentChapterIndex.value])
            saveReadingPosition()
        }
    }

    /** Jumps straight to a chapter (used by the chapter picker). */
    fun goToChapter(index: Int) {
        val list = _chapters.value
        if (index in list.indices) {
            _currentChapterIndex.value = index
            loadChapterContent(list[index])
            saveReadingPosition()
        }
    }

    fun previousChapter() {
        val list = _chapters.value
        if (_currentChapterIndex.value > 0) {
            _currentChapterIndex.value--
            loadChapterContent(list[_currentChapterIndex.value])
            saveReadingPosition()
        }
    }

    fun onTextLayout(layout: TextLayoutResult, targetSentenceIndex: Int) {
        // Auto-scroll is handled by the reader composable.
    }

    private fun updateReadingProgress() {
        val content = _currentChapterContent.value
        val sentenceIndex = currentSentenceIndex.value
        if (content != null && content.sentences.isNotEmpty()) {
            _readingProgress.value =
                (sentenceIndex.toFloat() + 1f) / content.sentences.size.toFloat()
        }
    }

    private fun saveReadingPosition() {
        viewModelScope.launch {
            val book = _book.value ?: return@launch
            val chapter = _chapters.value.getOrNull(_currentChapterIndex.value) ?: return@launch
            val updated = book.copy(
                lastReadPosition = currentSentenceIndex.value.toLong(),
                lastReadChapterId = chapter.id,
                lastReadDate = System.currentTimeMillis(),
                readingProgress = calculateOverallProgress(),
            )
            bookRepository.updateBook(updated)
            _book.value = updated
        }
    }

    private fun calculateOverallProgress(): Float {
        val totalWords = _chapters.value.sumOf { it.wordCount }
        val readWords = _chapters.value
            .take(_currentChapterIndex.value + 1)
            .sumOf { it.wordCount }
        return if (totalWords > 0) readWords.toFloat() / totalWords else 0f
    }

    val currentChapterTitle: StateFlow<String> =
        combine(_chapters, _currentChapterIndex) { chapters, index ->
            chapters.getOrNull(index)?.title ?: "Chapter ${index + 1}"
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), "Chapter 1")

    override fun onCleared() {
        super.onCleared()
        // The PDF renderer keeps a file open - close it when the reader goes.
        pdfPageRenderer.release()
    }

    sealed interface TtsAction {
        data object Play : TtsAction
        data object Pause : TtsAction
        data object Stop : TtsAction
        data object NextSentence : TtsAction
        data object PreviousSentence : TtsAction
        data class SetSpeed(val speed: Float) : TtsAction
        data class SeekToSentence(val sentenceIndex: Int) : TtsAction
    }
}
