package com.bookreader.app.presentation.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookreader.app.data.storage.StorageManager
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.BookFormat
import com.bookreader.app.domain.repository.BookRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BookGalleryViewModel @Inject constructor(
    private val bookRepository: BookRepository,
    private val storageManager: StorageManager,
) : ViewModel() {

    // UI State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery

    private val _sortBy = MutableStateFlow(SortBy.DATE_ADDED)
    val sortBy = _sortBy

    private val _filterFormat = MutableStateFlow<BookFormat?>(null)
    val filterFormat = _filterFormat

    private val _viewMode = MutableStateFlow(ViewMode.GRID)
    val viewMode = _viewMode

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error = _error

    private val _storageInfo = MutableStateFlow<StorageManager.StorageInfo?>(null)
    val storageInfo = _storageInfo

    // Combined book list with search, sort, filter
    val books = combine(
        bookRepository.getAllBooks(),
        searchQuery,
        sortBy,
        filterFormat,
    ) { books, query, sort, format ->
        var filtered = books
        
        // Search filter
        if (query.isNotBlank()) {
            val lowerQuery = query.lowercase()
            filtered = filtered.filter { book ->
                book.title.lowercase().contains(lowerQuery) ||
                book.author.lowercase().contains(lowerQuery)
            }
        }
        
        // Format filter
        format?.let { f ->
            filtered = filtered.filter { it.format == f }
        }
        
        // Sort
        filtered = when (sort) {
            SortBy.TITLE -> filtered.sortedBy { it.title.lowercase() }
            SortBy.AUTHOR -> filtered.sortedBy { it.author.lowercase() }
            SortBy.DATE_ADDED -> filtered.sortedByDescending { it.dateAdded }
            SortBy.PROGRESS -> filtered.sortedByDescending { it.readingProgress }
            SortBy.FORMAT -> filtered.sortedBy { it.format.name }
        }
        
        filtered
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    init {
        loadStorageInfo()
    }

    // Actions
    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onSortByChange(sort: SortBy) {
        _sortBy.value = sort
    }

    fun onFilterFormatChange(format: BookFormat?) {
        _filterFormat.value = format
    }

    fun onViewModeChange(mode: ViewMode) {
        _viewMode.value = mode
    }

    fun onBookClick(book: Book) {
        // Navigation handled by activity
    }

    fun onImportClick() {
        // Navigation handled by activity
    }

    fun onLongPressBook(book: Book) {
        // TODO: Show context menu (delete, export, etc.)
    }

    fun toggleFavorite(book: Book) {
        viewModelScope.launch {
            val updated = book.copy(isFavorite = !book.isFavorite)
            bookRepository.updateBook(updated)
        }
    }

    fun deleteBook(book: Book) {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            try {
                // Delete book files from storage
                storageManager.deleteBookFiles(book.id)
                // Delete from database
                bookRepository.deleteBook(book.id)
            } catch (e: Exception) {
                _error.value = "Failed to delete book: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun loadStorageInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            _storageInfo.value = storageManager.getAvailableSpace()
        }
    }

    fun refreshStorageInfo() {
        loadStorageInfo()
    }

    fun clearError() {
        _error.value = null
    }

    enum class SortBy {
        TITLE, AUTHOR, DATE_ADDED, PROGRESS, FORMAT
    }

    enum class ViewMode {
        GRID, LIST
    }
}