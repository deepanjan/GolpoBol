package com.bookreader.app.data.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.bookreader.app.domain.usecase.ParseBookUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Parses a freshly imported book in the background so the UI stays responsive
 * for large EPUB/PDF files.
 *
 * Dependencies are pulled through a Hilt [EntryPoint] so the worker can be
 * created by the default WorkManager factory (context + params constructor).
 */
class ParseBookWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val tag = "ParseBookWorker"

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WorkerEntryPoint {
        fun parseBookUseCase(): ParseBookUseCase
    }

    override suspend fun doWork(): Result {
        val bookId = inputData.getLong(KEY_BOOK_ID, -1L)
        if (bookId == -1L) {
            Log.e(tag, "No book_id provided")
            return Result.failure()
        }

        return try {
            setProgress(androidx.work.Data.Builder().putInt(KEY_PROGRESS, 10).build())

            val parseBookUseCase = EntryPointAccessors
                .fromApplication(applicationContext, WorkerEntryPoint::class.java)
                .parseBookUseCase()

            val bookContent = parseBookUseCase.parseInBackground(bookId)

            setProgress(androidx.work.Data.Builder().putInt(KEY_PROGRESS, 100).build())

            Log.d(tag, "Parsed book $bookId (${bookContent.totalSentences} sentences)")
            Result.success()
        } catch (e: Exception) {
            Log.e(tag, "Failed to parse book $bookId", e)
            Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "ParseBookWorker"
        const val KEY_BOOK_ID = "book_id"
        const val KEY_PROGRESS = "progress"
    }
}
