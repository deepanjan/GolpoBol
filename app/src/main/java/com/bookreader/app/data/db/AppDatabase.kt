package com.bookreader.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.bookreader.app.data.db.converters.Converters
import com.bookreader.app.data.db.migrations.DatabaseMigrations
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.Chapter
import com.bookreader.app.domain.model.ReadingSession
import com.bookreader.app.domain.model.UserPreferences
import com.bookreader.app.domain.model.VoiceProfile

@Database(
    entities = [
        Book::class,
        Chapter::class,
        ReadingSession::class,
        VoiceProfile::class,
        UserPreferences::class,
    ],
    version = 3, // v3: chapters gained imagePath (comic / illustrated pages)
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bookreader.db"
                )
                    .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS.toTypedArray())
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}