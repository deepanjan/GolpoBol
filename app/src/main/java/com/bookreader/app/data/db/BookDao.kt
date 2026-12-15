package com.bookreader.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.Chapter
import com.bookreader.app.domain.model.ReadingSession
import com.bookreader.app.domain.model.UserPreferences
import com.bookreader.app.domain.model.VoiceProfile
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: Book): Long

    @Update
    suspend fun updateBook(book: Book): Int

    @Delete
    suspend fun deleteBook(book: Book): Int

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBookById(bookId: Long): Int

    @Query("SELECT * FROM books WHERE id = :bookId")
    fun getBookById(bookId: Long): Flow<Book?>

    @Query("SELECT * FROM books ORDER BY dateAdded DESC")
    fun getAllBooks(): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE format = :format ORDER BY dateAdded DESC")
    fun getBooksByFormat(format: String): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE title LIKE '%' || :query || '%' OR author LIKE '%' || :query || '%' ORDER BY dateAdded DESC")
    fun searchBooks(query: String): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE isFavorite = 1 ORDER BY dateAdded DESC")
    fun getFavoriteBooks(): Flow<List<Book>>

    @Query("SELECT COUNT(*) FROM books")
    suspend fun getBookCount(): Int

    @Query("SELECT SUM(totalSentences) FROM books")
    suspend fun getTotalSentences(): Long

    // Chapter operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: Chapter): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<Chapter>): List<Long>

    @Update
    suspend fun updateChapter(chapter: Chapter): Int

    @Delete
    suspend fun deleteChapter(chapter: Chapter): Int

    @Query("DELETE FROM chapters WHERE bookId = :bookId")
    suspend fun deleteChaptersByBookId(bookId: Long): Int

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY `order` ASC")
    fun getChaptersByBookId(bookId: Long): Flow<List<Chapter>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId AND `order` = :order")
    fun getChapterByOrder(bookId: Long, order: Int): Flow<Chapter?>

    @Query("SELECT * FROM chapters WHERE id = :chapterId")
    fun getChapterById(chapterId: Long): Flow<Chapter?>

    @Query("SELECT COUNT(*) FROM chapters WHERE bookId = :bookId")
    suspend fun getChapterCount(bookId: Long): Int

    // Reading Session operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingSession(session: ReadingSession): Long

    @Query("SELECT * FROM reading_sessions WHERE bookId = :bookId ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentSessions(bookId: Long, limit: Int): Flow<List<ReadingSession>>

    @Query("SELECT * FROM reading_sessions WHERE bookId = :bookId AND chapterId = :chapterId ORDER BY timestamp DESC LIMIT 1")
    fun getLastSession(bookId: Long, chapterId: Long): Flow<ReadingSession?>

    @Query("SELECT SUM(durationSeconds) FROM reading_sessions WHERE bookId = :bookId")
    suspend fun getTotalReadingTime(bookId: Long): Long

    // Voice Profile operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVoiceProfile(profile: VoiceProfile): Long

    @Update
    suspend fun updateVoiceProfile(profile: VoiceProfile): Int

    @Delete
    suspend fun deleteVoiceProfile(profile: VoiceProfile): Int

    @Query("SELECT * FROM voice_profiles WHERE isDefault = 1")
    fun getDefaultVoiceProfile(): Flow<VoiceProfile?>

    @Query("SELECT * FROM voice_profiles ORDER BY isDefault DESC, name ASC")
    fun getAllVoiceProfiles(): Flow<List<VoiceProfile>>

    @Query("SELECT * FROM voice_profiles WHERE id = :id")
    fun getVoiceProfileById(id: Long): Flow<VoiceProfile?>

    // User Preferences
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreferences(prefs: UserPreferences): Long

    @Update
    suspend fun updatePreferences(prefs: UserPreferences): Int

    @Query("SELECT * FROM user_preferences WHERE key = 'default'")
    fun getPreferences(): Flow<UserPreferences?>
}