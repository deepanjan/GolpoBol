package com.bookreader.app.domain.parser

import com.bookreader.app.domain.model.Chapter
import com.bookreader.app.domain.model.Paragraph
import com.bookreader.app.domain.model.ProcessedChapter
import com.bookreader.app.domain.model.Sentence

/**
 * Shared helpers that turn a raw [Chapter] into paragraphs and sentences.
 * Used by every book format so that sentence indexing is consistent.
 */
object ChapterProcessor {

    private val SENTENCE_BOUNDARY = Regex("(?<=[.!?])\\s+(?=[A-Z\"'(])")

    fun processChapter(chapter: Chapter, chapterIndex: Int): ProcessedChapter {
        val paragraphs = splitIntoParagraphs(chapter.content)
        val allSentences = mutableListOf<Sentence>()
        var globalSentenceIndex = 0

        val processedParagraphs = paragraphs.mapIndexed { paraIndex, paragraphText ->
            val sentences = splitIntoSentences(
                paragraphText = paragraphText,
                chapterIndex = chapterIndex,
                paragraphIndex = paraIndex,
                globalSentenceOffset = globalSentenceIndex,
            )
            globalSentenceIndex += sentences.size

            val startOffset = if (allSentences.isEmpty()) 0 else allSentences.last().endOffset
            val endOffset = startOffset + paragraphText.length

            allSentences.addAll(sentences)

            Paragraph(
                text = paragraphText,
                startOffset = startOffset,
                endOffset = endOffset,
                sentences = sentences,
                chapterIndex = chapterIndex,
            )
        }

        return ProcessedChapter(
            chapter = chapter,
            paragraphs = processedParagraphs,
            sentences = allSentences,
        )
    }

    fun splitIntoParagraphs(text: String): List<String> =
        text.split("\n\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .filter { it.length > 20 }

    fun splitIntoSentences(
        paragraphText: String,
        chapterIndex: Int,
        paragraphIndex: Int,
        globalSentenceOffset: Int,
    ): List<Sentence> {
        val sentences = paragraphText.split(SENTENCE_BOUNDARY)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .mapIndexed { localIndex, sentenceText ->
                val startOffset = if (sentenceText.isEmpty()) 0 else paragraphText.indexOf(sentenceText)
                val endOffset = startOffset + sentenceText.length
                Sentence(
                    text = sentenceText,
                    startOffset = startOffset,
                    endOffset = endOffset,
                    paragraphIndex = paragraphIndex,
                    sentenceIndex = globalSentenceOffset + localIndex,
                    emotionHint = null,
                )
            }
        return sentences
    }

    fun countWords(text: String): Int = text.split(Regex("\\s+")).count { it.isNotBlank() }

    fun estimateReadingMinutes(sentenceCount: Int): Int = maxOf(1, sentenceCount * 10 / 200)
}
