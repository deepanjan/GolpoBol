package com.bookreader.app.domain.repository

import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.Chapter
import com.bookreader.app.domain.model.ReadingSession
import com.bookreader.app.domain.model.UserPreferences
import com.bookreader.app.domain.model.VoiceProfile
import kotlinx.coroutines.flow.Flow

interface BookRepository {
    // Book operations
    suspend fun insertBook(book: Book): Long
    suspend fun updateBook(book: Book): Int
    suspend fun deleteBook(bookId: Long): Int
    fun getBookById(bookId: Long): Flow<Book?>
    fun getAllBooks(): Flow<List<Book>>
    fun getBooksByFormat(format: String): Flow<List<Book>>
    fun searchBooks(query: String): Flow<List<Book>>
    fun getFavoriteBooks(): Flow<List<Book>>
    suspend fun getBookCount(): Int
    suspend fun getTotalSentences(): Long

    // Chapter operations
    suspend fun insertChapter(chapter: Chapter): Long
    suspend fun insertChapters(chapters: List<Chapter>): List<Long>
    suspend fun updateChapter(chapter: Chapter): Int
    suspend fun deleteChaptersByBookId(bookId: Long): Int
    fun getChaptersByBookId(bookId: Long): Flow<List<Chapter>>
    fun getChapterByOrder(bookId: Long, order: Int): Flow<Chapter?>
    fun getChapterById(chapterId: Long): Flow<Chapter?>
    suspend fun getChapterCount(bookId: Long): Int

    // Reading Session operations
    suspend fun insertReadingSession(session: ReadingSession): Long
    fun getRecentSessions(bookId: Long, limit: Int): Flow<List<ReadingSession>>
    fun getLastSession(bookId: Long, chapterId: Long): Flow<ReadingSession?>
    suspend fun getTotalReadingTime(bookId: Long): Long

    // Voice Profile operations
    suspend fun insertVoiceProfile(profile: VoiceProfile): Long
    suspend fun updateVoiceProfile(profile: VoiceProfile): Int
    suspend fun deleteVoiceProfile(profile: VoiceProfile): Int
    fun getDefaultVoiceProfile(): Flow<VoiceProfile?>
    fun getAllVoiceProfiles(): Flow<List<VoiceProfile>>
    fun getVoiceProfileById(id: Long): Flow<VoiceProfile?>

    // User Preferences
    suspend fun insertPreferences(prefs: UserPreferences): Long
    suspend fun updatePreferences(prefs: UserPreferences): Int
    fun getPreferences(): Flow<UserPreferences?>
}