package com.bookreader.app.presentation.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.Paragraph
import com.bookreader.app.domain.model.ProcessedChapter
import com.bookreader.app.domain.model.TtsState
import com.bookreader.app.presentation.theme.BookShapes
import com.bookreader.app.presentation.theme.BookTheme
import com.bookreader.app.presentation.theme.BookTypography

/**
 * The reading view: a paper-like page with the spoken sentence highlighted.
 */
@Composable
fun BookReaderScreen(
    viewModel: BookReaderViewModel,
    bookId: Long,
    onBackPress: () -> Unit,
) {
    val book by viewModel.book.collectAsStateWithLifecycle()
    val chapters by viewModel.chapters.collectAsStateWithLifecycle()
    val chapterIndex by viewModel.currentChapterIndex.collectAsStateWithLifecycle()
    val content by viewModel.currentChapterContent.collectAsStateWithLifecycle()
    val currentContent = content
    val currentSentenceIndex by viewModel.currentSentenceIndex.collectAsStateWithLifecycle()
    val currentWordOffset by viewModel.currentWordOffset.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val readingProgress by viewModel.readingProgress.collectAsStateWithLifecycle()
    val currentChapterTitle by viewModel.currentChapterTitle.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    val fontSize = preferences?.fontSize ?: 18f
    val lineSpacing = preferences?.lineSpacing ?: 1.5f
    val marginDp = (preferences?.marginSize ?: 24f).dp

    var ttsExpanded by remember { mutableStateOf(false) }
    var showChapters by remember { mutableStateOf(false) }
    // The OCR text of a comic is rough - the reader can hide it and read the
    // pictures only.
    var showOcrText by remember { mutableStateOf(true) }

    LaunchedEffect(bookId) {
        viewModel.initialize(bookId)
    }

    Box(modifier = Modifier.fillMaxSize().background(BookTheme.bookColors.paper)) {
        Column(modifier = Modifier.fillMaxSize()) {

            TopReadingBar(
                title = currentChapterTitle,
                progress = readingProgress,
                onBackPress = onBackPress,
                onChaptersClick = { showChapters = true },
                onPreviousPage = { viewModel.previousChapter() },
                onNextPage = { viewModel.nextChapter() },
                canGoPrevious = chapterIndex > 0,
                canGoNext = chapterIndex < chapters.lastIndex,
                showOcrToggle = book?.format == com.bookreader.app.domain.model.BookFormat.EPUB &&
                    currentContent?.chapter?.imagePath != null,
                showOcrText = showOcrText,
                onToggleOcrText = { showOcrText = !showOcrText },
            )

            // weight(1f) instead of fillMaxSize(): a fillMaxSize() box inside a
            // Column takes the whole height and pushes the TTS panel off screen.
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                PageTextureOverlay()

                if (currentContent != null) {
                    ReadingContent(
                        content = currentContent,
                        currentSentenceIndex = currentSentenceIndex,
                        onSentenceClick = { index ->
                            viewModel.onTtsAction(BookReaderViewModel.TtsAction.SeekToSentence(index))
                        },
                        fontSize = fontSize,
                        lineSpacing = lineSpacing,
                        margin = marginDp,
                        onNextPage = { viewModel.nextChapter() },
                        onPreviousPage = { viewModel.previousChapter() },
                        pageTurnOnSwipe = currentContent.chapter.imagePath != null ||
                            book?.format == com.bookreader.app.domain.model.BookFormat.PDF,
                        // Only comics have rough OCR text - a PDF page has the
                        // real text of the book.
                        secondaryText = currentContent.chapter.imagePath != null &&
                            book?.format == com.bookreader.app.domain.model.BookFormat.EPUB,
                        showSecondaryText = showOcrText,
                        // The word that is being spoken right now.
                        currentWordOffset = currentWordOffset,
                    )
                } else if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BookTheme.bookColors.gold)
                    }
                } else {
                    EmptyChapterView()
                }
            }

            AnimatedVisibility(visible = true) {
                TtsControlPanel(
                    ttsState = ttsState,
                    totalSentences = content?.sentences?.size ?: 0,
                    onAction = viewModel::onTtsAction,
                    expanded = ttsExpanded,
                    onExpandToggle = { ttsExpanded = !ttsExpanded },
                )
            }
        }

        // Chapter picker
        Box(modifier = Modifier.align(Alignment.TopEnd)) {
            DropdownMenu(
                expanded = showChapters,
                onDismissRequest = { showChapters = false },
            ) {
                chapters.forEachIndexed { index, chapter ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = chapter.title,
                                style = BookTypography.bodyMedium,
                                color = if (index == chapterIndex) {
                                    BookTheme.bookColors.gold
                                } else {
                                    BookTheme.bookColors.ink
                                },
                            )
                        },
                        onClick = {
                            showChapters = false
                            if (index != chapterIndex) {
                                viewModel.goToChapter(index)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TopReadingBar(
    title: String,
    progress: Float,
    onBackPress: () -> Unit,
    onChaptersClick: () -> Unit,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    /** Comics only: the OCR text can be hidden. */
    showOcrToggle: Boolean = false,
    showOcrText: Boolean = true,
    onToggleOcrText: () -> Unit = {},
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = BookTypography.bodyMedium,
                color = BookTheme.bookColors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            IconButton(onClick = onBackPress) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = BookTheme.bookColors.ink,
                )
            }
        },
        actions = {
            IconButton(onClick = onPreviousPage, enabled = canGoPrevious) {
                Icon(
                    Icons.Default.ChevronLeft,
                    contentDescription = "Previous page",
                    tint = BookTheme.bookColors.ink,
                )
            }
            Box(
                modifier = Modifier.width(110.dp).padding(end = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = BookTheme.bookColors.gold,
                    trackColor = BookTheme.bookColors.paper.copy(alpha = 0.3f),
                )
            }
            IconButton(onClick = onNextPage, enabled = canGoNext) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = "Next page",
                    tint = BookTheme.bookColors.ink,
                )
            }
            IconButton(onClick = onChaptersClick) {
                Icon(
                    Icons.Default.ExpandMore,
                    contentDescription = "Chapters",
                    tint = BookTheme.bookColors.ink,
                )
            }
            if (showOcrToggle) {
                IconButton(onClick = onToggleOcrText) {
                    Icon(
                        if (showOcrText) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = if (showOcrText) {
                            "Hide the recognised text"
                        } else {
                            "Show the recognised text"
                        },
                        tint = if (showOcrText) {
                            BookTheme.bookColors.ink
                        } else {
                            BookTheme.bookColors.inkLight
                        },
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = BookTheme.bookColors.paper.copy(alpha = 0.95f),
            titleContentColor = BookTheme.bookColors.ink,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PageTextureOverlay() {
    Canvas(modifier = Modifier.fillMaxSize().alpha(0.035f)) {
        val step = 6
        var x = 0
        var y = 0
        while (x < size.width.toInt()) {
            y = 0
            while (y < size.height.toInt()) {
                if ((x + y) % 12 == 0) {
                    drawRect(
                        color = Color.White,
                        topLeft = androidx.compose.ui.geometry.Offset(x.toFloat(), y.toFloat()),
                        size = androidx.compose.ui.geometry.Size(2f, 2f),
                    )
                }
                y += step
            }
            x += step
        }
    }
}

@Composable
private fun EmptyChapterView() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = "This chapter has no readable text.",
            style = BookTypography.bodyMedium,
            color = BookTheme.bookColors.inkLight,
        )
    }
}

@Composable
fun ReadingContent(
    content: ProcessedChapter,
    currentSentenceIndex: Int,
    onSentenceClick: (Int) -> Unit,
    fontSize: Float = 18f,
    lineSpacing: Float = 1.5f,
    margin: androidx.compose.ui.unit.Dp = 24.dp,
    onNextPage: (() -> Unit)? = null,
    onPreviousPage: (() -> Unit)? = null,
    /** Comics and PDFs are paged documents: a swipe turns the page. */
    pageTurnOnSwipe: Boolean = content.chapter.imagePath != null,
    /** Comic pages only have rough OCR text - it is shown as a caption. */
    secondaryText: Boolean = false,
    /** Hides the OCR text of a comic (the pictures stay). */
    showSecondaryText: Boolean = true,
    /** Character offset of the word that is being spoken right now. */
    currentWordOffset: Int? = null,
) {
    val listState = rememberLazyListState()

    // Comic books / illustrated books: one chapter is one page, so a swipe
    // turns the page instead of scrolling.
    val isComicPage = pageTurnOnSwipe

    val textStyle = remember(fontSize, lineSpacing) {
        BookTypography.readingText.copy(
            fontSize = fontSize.sp,
            lineHeight = (fontSize * lineSpacing * 1.65f).sp,
        )
    }

    // Comic pages only have rough OCR text - it is shown as a small caption
    // below the artwork instead of as the main text.
    val bodyStyle = remember(textStyle, secondaryText) {
        if (secondaryText) {
            textStyle.copy(
                fontSize = (textStyle.fontSize.value * 0.78f).sp,
                lineHeight = (textStyle.fontSize.value * 0.78f * 1.45f).sp,
            )
        } else {
            textStyle
        }
    }

    // Sentence index -> paragraph index, so we can follow the narration.
    val sentenceToParagraph = remember(content) {
        val map = HashMap<Int, Int>()
        var sentence = 0
        content.paragraphs.forEachIndexed { paragraphIndex, paragraph ->
            paragraph.sentences.forEach { localSentence ->
                map[sentence] = paragraphIndex
                sentence++
            }
        }
        map
    }

    LaunchedEffect(currentSentenceIndex, content) {
        if (currentSentenceIndex > 0) {
            val paragraphIndex = sentenceToParagraph[currentSentenceIndex] ?: return@LaunchedEffect
            listState.animateScrollToItem(paragraphIndex)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .pageTurn(
                listState = listState,
                onSwipeNext = if (isComicPage) onNextPage else null,
                onSwipePrevious = if (isComicPage) onPreviousPage else null,
            )
            .padding(horizontal = margin, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 120.dp),
    ) {
        // Comic books / illustrated books: show the artwork of this page.
        content.chapter.imagePath?.let { imagePath ->
            item(key = "chapter-image") {
                AsyncImage(
                    model = java.io.File(imagePath),
                    contentDescription = content.chapter.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp)),
                    contentScale = ContentScale.Fit,
                )
            }
        }

        // PDF pages are rendered on demand - show a hint while that happens.
        if (isComicPage && content.chapter.imagePath == null) {
            item(key = "chapter-image-loading") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = BookTheme.bookColors.gold)
                        Text(
                            text = "Preparing page…",
                            style = BookTypography.bodyMedium,
                            color = BookTheme.bookColors.inkLight,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }
        }

        var sentenceCursor = 0
        // The OCR text of a comic can be switched off - then only the
        // pictures are shown.
        val showCaptions = !secondaryText || showSecondaryText
        if (secondaryText && showSecondaryText && content.paragraphs.isNotEmpty()) {
            item(key = "caption-label") {
                Text(
                    text = "Recognised text (may contain mistakes)",
                    style = BookTypography.labelMedium,
                    color = BookTheme.bookColors.inkLight,
                )
            }
        }
        if (showCaptions) {
            content.paragraphs.forEach { paragraph ->
                val paragraphStart = sentenceCursor
                sentenceCursor += paragraph.sentences.size
                item(key = "paragraph-$paragraphStart") {
                    ParagraphText(
                        paragraph = paragraph,
                        globalSentenceOffset = paragraphStart,
                        currentSentenceIndex = currentSentenceIndex,
                        onSentenceClick = onSentenceClick,
                        textStyle = bodyStyle,
                        currentWordOffset = currentWordOffset,
                    )
                }
            }
        }
    }
}

@Composable
fun ParagraphText(
    paragraph: Paragraph,
    globalSentenceOffset: Int,
    currentSentenceIndex: Int,
    onSentenceClick: (Int) -> Unit,
    textStyle: androidx.compose.ui.text.TextStyle = BookTypography.readingText,
    /** Character offset of the word that is being spoken right now. */
    currentWordOffset: Int? = null,
) {
    val colors = BookTheme.bookColors

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        paragraph.sentences.forEachIndexed { localIndex, sentence ->
            val globalIndex = globalSentenceOffset + localIndex
            val isCurrent = globalIndex == currentSentenceIndex
            val isRead = globalIndex < currentSentenceIndex

            // The word that is being spoken is marked inside the sentence.
            val wordRange = if (isCurrent) wordRangeAt(sentence.text, currentWordOffset) else null

            val annotated = buildAnnotatedString {
                withStyle(
                    when {
                        isCurrent -> SpanStyle(
                            background = colors.highlight,
                            color = colors.highlightText,
                            fontWeight = FontWeight.SemiBold,
                        )
                        isRead -> SpanStyle(color = colors.textRead)
                        else -> SpanStyle(color = colors.ink)
                    }
                ) {
                    if (wordRange == null) {
                        append(sentence.text)
                    } else {
                        append(sentence.text.substring(0, wordRange.first))
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline,
                            )
                        ) {
                            append(sentence.text.substring(wordRange.first, wordRange.last + 1))
                        }
                        append(sentence.text.substring(wordRange.last + 1))
                    }
                }
            }

            Text(
                text = annotated,
                style = textStyle,
                textAlign = TextAlign.Justify,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSentenceClick(globalIndex) }
                    .padding(vertical = 1.dp),
            )
        }
    }
}

/** Finds the word that contains [offset] and returns its character range. */
private fun wordRangeAt(text: String, offset: Int?): IntRange? {
    if (offset == null || offset < 0 || offset >= text.length) return null
    var start = offset
    while (start > 0 && !text[start - 1].isWhitespace()) start--
    var end = offset
    while (end < text.length && !text[end].isWhitespace()) end++
    if (end <= start) return null
    return start until end
}

@Composable
fun TtsControlPanel(
    ttsState: TtsState,
    totalSentences: Int,
    onAction: (BookReaderViewModel.TtsAction) -> Unit,
    expanded: Boolean,
    onExpandToggle: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        color = BookTheme.bookColors.paperDark,
        shape = BookShapes.sheetRound,
        shadowElevation = 16.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onAction(BookReaderViewModel.TtsAction.PreviousSentence) },
                    enabled = ttsState is TtsState.Speaking || ttsState is TtsState.Paused,
                ) {
                    Icon(
                        Icons.Default.SkipPrevious,
                        contentDescription = "Previous sentence",
                        tint = BookTheme.bookColors.ink,
                    )
                }

                when (ttsState) {
                    is TtsState.Speaking -> {
                        IconButton(
                            onClick = { onAction(BookReaderViewModel.TtsAction.Pause) },
                            modifier = Modifier.size(56.dp),
                        ) {
                            Icon(
                                Icons.Default.Pause,
                                contentDescription = "Pause",
                                tint = BookTheme.bookColors.gold,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    is TtsState.Initializing -> {
                        Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                color = BookTheme.bookColors.gold,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    else -> {
                        IconButton(
                            onClick = { onAction(BookReaderViewModel.TtsAction.Play) },
                            modifier = Modifier.size(56.dp),
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = "Read aloud",
                                tint = BookTheme.bookColors.gold,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { onAction(BookReaderViewModel.TtsAction.NextSentence) },
                    enabled = ttsState is TtsState.Speaking || ttsState is TtsState.Paused,
                ) {
                    Icon(
                        Icons.Default.SkipNext,
                        contentDescription = "Next sentence",
                        tint = BookTheme.bookColors.ink,
                    )
                }
            }

            val sentenceIndex = when (ttsState) {
                is TtsState.Speaking -> ttsState.currentSentenceIndex
                is TtsState.Paused -> ttsState.currentSentenceIndex
                else -> -1
            }

            if (sentenceIndex >= 0 && totalSentences > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { (sentenceIndex.toFloat() / totalSentences).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = BookTheme.bookColors.gold,
                        trackColor = BookTheme.bookColors.paper.copy(alpha = 0.3f),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Sentence ${sentenceIndex + 1} of $totalSentences",
                            style = BookTypography.labelSmall,
                            color = BookTheme.bookColors.inkLight,
                        )
                        Text(
                            text = "${((sentenceIndex.toFloat() / totalSentences) * 100).toInt()}%",
                            style = BookTypography.labelSmall,
                            color = BookTheme.bookColors.gold,
                        )
                    }
                }
            }

            if (expanded) {
                SpeedControl(
                    onSpeedChange = { speed ->
                        onAction(BookReaderViewModel.TtsAction.SetSpeed(speed))
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onAction(BookReaderViewModel.TtsAction.Stop) },
                    enabled = ttsState is TtsState.Speaking || ttsState is TtsState.Paused,
                ) {
                    Icon(
                        Icons.Default.Stop,
                        contentDescription = "Stop narration",
                        tint = BookTheme.bookColors.inkLight,
                    )
                }
                IconButton(onClick = onExpandToggle) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Hide narration options" else "Show narration options",
                        tint = BookTheme.bookColors.inkLight,
                    )
                }
            }
        }
    }
}

@Composable
fun SpeedControl(onSpeedChange: (Float) -> Unit) {
    var speed by remember { mutableStateOf(1.0f) }

    Row(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            Icons.Default.Speed,
            contentDescription = "Narration speed",
            tint = BookTheme.bookColors.inkLight,
        )
        Text(
            text = "${"%.1f".format(speed)}x",
            style = BookTypography.labelMedium,
            color = BookTheme.bookColors.gold,
        )
        Slider(
            value = speed,
            onValueChange = {
                speed = it
                onSpeedChange(it)
            },
            valueRange = 0.5f..2.0f,
            steps = 5,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        )
    }
}
