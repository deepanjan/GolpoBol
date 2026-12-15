package com.bookreader.app.data.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {
    
    // Migration from version 1 to 2 (future)
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Add new columns for future features
            database.execSQL("ALTER TABLE books ADD COLUMN reading_speed REAL DEFAULT 1.0")
            database.execSQL("ALTER TABLE books ADD COLUMN total_reading_time INTEGER DEFAULT 0")
            database.execSQL("ALTER TABLE books ADD COLUMN bookmarks TEXT DEFAULT '[]'")
            
            // Add indexes for better query performance
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_books_last_read ON books(lastReadDate DESC)")
            database.execSQL("CREATE INDEX IF NOT EXISTS idx_books_favorite_progress ON books(isFavorite, readingProgress)")
        }
    }
    
    // Migration from version 2 to 3
    // Adds the page-image column so comic books / illustrated books can show
    // their artwork in the reader.
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE chapters ADD COLUMN imagePath TEXT")
        }
    }
    
    val ALL_MIGRATIONS = listOf(MIGRATION_1_2, MIGRATION_2_3)
}