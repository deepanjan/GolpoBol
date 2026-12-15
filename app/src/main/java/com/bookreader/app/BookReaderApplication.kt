package com.bookreader.app

import android.app.Application
import com.bookreader.app.domain.model.UserPreferences
import com.bookreader.app.domain.repository.BookRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class BookReaderApplication : Application() {

    @Inject
    lateinit var bookRepository: BookRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        // Make sure a preferences row always exists so the UI can read/write it.
        appScope.launch {
            if (bookRepository.getPreferences().first() == null) {
                bookRepository.insertPreferences(UserPreferences())
            }
        }
    }
}
