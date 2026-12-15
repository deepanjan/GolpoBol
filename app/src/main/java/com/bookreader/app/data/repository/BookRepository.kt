package com.bookreader.app.data.repository

import com.bookreader.app.data.db.BookDao
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.Chapter
import com.bookreader.app.domain.model.ReadingSession
import com.bookreader.app.domain.model.UserPreferences
import com.bookreader.app.domain.model.VoiceProfile
import com.bookreader.app.domain.repository.BookRepository as BookRepositoryInterface
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookRepositoryImpl @Inject constructor(
    private val bookDao: BookDao
) : BookRepositoryInterface {

    override suspend fun insertBook(book: Book): Long = bookDao.insertBook(book)

    override suspend fun updateBook(book: Book) = bookDao.updateBook(book)

    override suspend fun deleteBook(bookId: Long) = bookDao.deleteBookById(bookId)

    override fun getBookById(bookId: Long): Flow<Book?> = bookDao.getBookById(bookId)

    override fun getAllBooks(): Flow<List<Book>> = bookDao.getAllBooks()

    override fun getBooksByFormat(format: String): Flow<List<Book>> = bookDao.getBooksByFormat(format)

    override fun searchBooks(query: String): Flow<List<Book>> = bookDao.searchBooks(query)

    override fun getFavoriteBooks(): Flow<List<Book>> = bookDao.getFavoriteBooks()

    override suspend fun getBookCount(): Int = bookDao.getBookCount()

    override suspend fun getTotalSentences(): Long = bookDao.getTotalSentences()

    // Chapter operations
    override suspend fun insertChapter(chapter: Chapter): Long = bookDao.insertChapter(chapter)

    override suspend fun insertChapters(chapters: List<Chapter>): List<Long> = bookDao.insertChapters(chapters)

    override suspend fun updateChapter(chapter: Chapter) = bookDao.updateChapter(chapter)

    override suspend fun deleteChaptersByBookId(bookId: Long) = bookDao.deleteChaptersByBookId(bookId)

    override fun getChaptersByBookId(bookId: Long): Flow<List<Chapter>> = bookDao.getChaptersByBookId(bookId)

    override fun getChapterByOrder(bookId: Long, order: Int): Flow<Chapter?> = bookDao.getChapterByOrder(bookId, order)

    override fun getChapterById(chapterId: Long): Flow<Chapter?> = bookDao.getChapterById(chapterId)

    override suspend fun getChapterCount(bookId: Long): Int = bookDao.getChapterCount(bookId)

    // Reading Session operations
    override suspend fun insertReadingSession(session: ReadingSession): Long = bookDao.insertReadingSession(session)

    override fun getRecentSessions(bookId: Long, limit: Int): Flow<List<ReadingSession>> = bookDao.getRecentSessions(bookId, limit)

    override fun getLastSession(bookId: Long, chapterId: Long): Flow<ReadingSession?> = bookDao.getLastSession(bookId, chapterId)

    override suspend fun getTotalReadingTime(bookId: Long): Long = bookDao.getTotalReadingTime(bookId)

    // Voice Profile operations
    override suspend fun insertVoiceProfile(profile: VoiceProfile): Long = bookDao.insertVoiceProfile(profile)

    override suspend fun updateVoiceProfile(profile: VoiceProfile) = bookDao.updateVoiceProfile(profile)

    override suspend fun deleteVoiceProfile(profile: VoiceProfile) = bookDao.deleteVoiceProfile(profile)

    override fun getDefaultVoiceProfile(): Flow<VoiceProfile?> = bookDao.getDefaultVoiceProfile()

    override fun getAllVoiceProfiles(): Flow<List<VoiceProfile>> = bookDao.getAllVoiceProfiles()

    override fun getVoiceProfileById(id: Long): Flow<VoiceProfile?> = bookDao.getVoiceProfileById(id)

    // User Preferences
    override suspend fun insertPreferences(prefs: UserPreferences) = bookDao.insertPreferences(prefs)

    override suspend fun updatePreferences(prefs: UserPreferences) = bookDao.updatePreferences(prefs)

    override fun getPreferences(): Flow<UserPreferences?> = bookDao.getPreferences()
}