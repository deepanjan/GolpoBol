package com.bookreader.app.presentation.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as lazyListItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.bookreader.app.R
import com.bookreader.app.data.storage.StorageManager
import com.bookreader.app.domain.model.Book
import com.bookreader.app.domain.model.BookFormat
import com.bookreader.app.presentation.theme.BookTheme
import com.bookreader.app.presentation.theme.BookTypography

/**
 * The cover is stored as a string (a "file://" URI). Coil needs a real [Uri]
 * (or a File) to load it - a plain string would be treated as a web address.
 */
private fun Book.coverModel(): Any? =
    coverUri?.let { runCatching { android.net.Uri.parse(it) }.getOrNull() }

/**
 * The library: every imported book shown as a spine with its cover.
 */
@Composable
fun BookGalleryScreen(
    viewModel: BookGalleryViewModel,
    onBookClick: (Book) -> Unit,
    onImportClick: () -> Unit,
    onSettingsClick: () -> Unit = {},
) {
    val books by viewModel.books.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortBy by viewModel.sortBy.collectAsStateWithLifecycle()
    val filterFormat by viewModel.filterFormat.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val storageInfo by viewModel.storageInfo.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    var expandedSort by remember { mutableStateOf(false) }
    var expandedFilter by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var bookToDelete by remember { mutableStateOf<Book?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(BookTheme.bookColors.paper)) {
        Column(modifier = Modifier.fillMaxSize()) {

            TopAppBar(
                title = {
                    Text(
                        text = "Golpo Bol",
                        style = BookTypography.displaySmall,
                        color = BookTheme.bookColors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    IconButton(onClick = { showSearch = !showSearch }) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Search books",
                            tint = BookTheme.bookColors.ink,
                        )
                    }
                    Box {
                        IconButton(onClick = { expandedSort = true }) {
                            Icon(
                                Icons.Default.Sort,
                                contentDescription = "Sort books",
                                tint = BookTheme.bookColors.ink,
                            )
                        }
                        DropdownMenu(
                            expanded = expandedSort,
                            onDismissRequest = { expandedSort = false },
                        ) {
                            BookGalleryViewModel.SortBy.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.name.replace('_', ' ').lowercase()
                                                .replaceFirstChar { it.uppercase() },
                                            style = BookTypography.bodyMedium,
                                        )
                                    },
                                    onClick = {
                                        viewModel.onSortByChange(option)
                                        expandedSort = false
                                    },
                                )
                            }
                        }
                    }
                    Box {
                        IconButton(onClick = { expandedFilter = true }) {
                            Icon(
                                Icons.Default.FilterList,
                                contentDescription = "Filter books",
                                tint = BookTheme.bookColors.ink,
                            )
                        }
                        DropdownMenu(
                            expanded = expandedFilter,
                            onDismissRequest = { expandedFilter = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("All formats", style = BookTypography.bodyMedium) },
                                onClick = {
                                    viewModel.onFilterFormatChange(null)
                                    expandedFilter = false
                                },
                            )
                            BookFormat.entries.forEach { format ->
                                DropdownMenuItem(
                                    text = {
                                        Text(format.name, style = BookTypography.bodyMedium)
                                    },
                                    onClick = {
                                        viewModel.onFilterFormatChange(format)
                                        expandedFilter = false
                                    },
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            viewModel.onViewModeChange(
                                if (viewMode == BookGalleryViewModel.ViewMode.GRID) {
                                    BookGalleryViewModel.ViewMode.LIST
                                } else {
                                    BookGalleryViewModel.ViewMode.GRID
                                }
                            )
                        }
                    ) {
                        Icon(
                            imageVector = if (viewMode == BookGalleryViewModel.ViewMode.GRID) {
                                Icons.Default.List
                            } else {
                                Icons.Default.GridView
                            },
                            contentDescription = "Toggle layout",
                            tint = BookTheme.bookColors.ink,
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = BookTheme.bookColors.ink,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BookTheme.bookColors.paperDark,
                    titleContentColor = BookTheme.bookColors.ink,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            if (showSearch) {
                TextField(
                    value = searchQuery,
                    onValueChange = viewModel::onSearchQueryChange,
                    label = { Text("Search books", style = BookTypography.bodyMedium) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            storageInfo?.let { info ->
                StorageInfoBar(storageInfo = info, onRefresh = viewModel::refreshStorageInfo)
            }

            if (books.isEmpty()) {
                EmptyStateView(onImportClick = onImportClick)
            } else if (viewMode == BookGalleryViewModel.ViewMode.GRID) {
                BookGrid(
                    books = books,
                    onBookClick = onBookClick,
                    onLongPress = { bookToDelete = it },
                )
            } else {
                BookList(
                    books = books,
                    onBookClick = onBookClick,
                    onLongPress = { bookToDelete = it },
                )
            }

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = BookTheme.bookColors.gold)
                }
            }
        }

        FloatingAddButton(
            onClick = onImportClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp),
        )

        error?.let { message ->
            ErrorBanner(
                message = message,
                onDismiss = { viewModel.clearError() },
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            )
        }
    }

    bookToDelete?.let { book ->
        AlertDialog(
            onDismissRequest = { bookToDelete = null },
            title = {
                Text(
                    text = "Remove \"${book.title}\"?",
                    style = BookTypography.labelLarge,
                    color = BookTheme.bookColors.ink,
                )
            },
            text = {
                Text(
                    text = "The book and its reading progress will be deleted from this device.",
                    style = BookTypography.bodyMedium,
                    color = BookTheme.bookColors.inkLight,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteBook(book)
                        bookToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BookTheme.bookColors.gold,
                        contentColor = BookTheme.bookColors.ink,
                    ),
                ) {
                    Text("Delete", style = BookTypography.labelLarge)
                }
            },
            dismissButton = {
                Button(onClick = { bookToDelete = null }) {
                    Text("Cancel", style = BookTypography.labelLarge)
                }
            },
        )
    }
}

@Composable
private fun FloatingAddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(60.dp),
        shape = RoundedCornerShape(18.dp),
        color = BookTheme.bookColors.gold,
        contentColor = BookTheme.bookColors.ink,
        shadowElevation = 10.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Add, contentDescription = "Add book")
        }
    }
}

@Composable
fun BookGrid(
    books: List<Book>,
    onBookClick: (Book) -> Unit,
    onLongPress: (Book) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        gridItems(books, key = { it.id }) { book ->
            BookSpineItem(
                book = book,
                onClick = { onBookClick(book) },
                onLongPress = { onLongPress(book) },
            )
        }
    }
}

@Composable
fun BookList(
    books: List<Book>,
    onBookClick: (Book) -> Unit,
    onLongPress: (Book) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        lazyListItems(books, key = { it.id }) { book ->
            BookListItem(
                book = book,
                onClick = { onBookClick(book) },
                onLongPress = { onLongPress(book) },
            )
        }
    }
}

@Composable
fun BookSpineItem(
    book: Book,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {    Surface(
        modifier = Modifier
            .width(140.dp)
            .height(200.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress),
        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
        color = BookTheme.bookColors.paperDark,
        shadowElevation = 8.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (book.coverUri != null) {
                AsyncImage(
                    model = book.coverModel(),
                    contentDescription = "Cover of ${book.title}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(id = R.drawable.placeholder_cover),
                    error = painterResource(id = R.drawable.placeholder_cover),
                )
            } else {
                PlaceholderCover(title = book.title, author = book.author)
            }

            // Spine gradient so the title stays readable on any cover.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                BookTheme.bookColors.shadow.copy(alpha = 0.75f),
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = book.title,
                    style = BookTypography.labelLarge.copy(fontSize = 12.sp),
                    color = BookTheme.bookColors.paper,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = book.author,
                    style = BookTypography.labelSmall.copy(fontSize = 10.sp),
                    color = BookTheme.bookColors.paper.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (book.readingProgress > 0f) {
                    LinearProgressIndicator(
                        progress = { book.readingProgress },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        color = BookTheme.bookColors.gold,
                        trackColor = BookTheme.bookColors.paper.copy(alpha = 0.3f),
                    )
                }
            }

            if (book.isFavorite) {
                Box(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Favorite",
                        tint = BookTheme.bookColors.gold,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Box(modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
                Text(
                    text = book.format.name,
                    style = BookTypography.labelSmall.copy(fontSize = 8.sp),
                    color = BookTheme.bookColors.paper,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(BookTheme.bookColors.ink.copy(alpha = 0.7f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
fun BookListItem(
    book: Book,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongPress),
        shape = RoundedCornerShape(12.dp),
        color = BookTheme.bookColors.paperDark,
        shadowElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 60.dp, height = 90.dp)
                    .clip(RoundedCornerShape(4.dp))
            ) {
                if (book.coverUri != null) {
                    AsyncImage(
                        model = book.coverModel(),
                        contentDescription = "Cover of ${book.title}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(id = R.drawable.placeholder_cover),
                        error = painterResource(id = R.drawable.placeholder_cover),
                    )
                } else {
                    PlaceholderCover(
                        title = book.title,
                        author = book.author,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = book.title,
                        style = BookTypography.bodyMedium,
                        color = BookTheme.bookColors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (book.isFavorite) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = "Favorite",
                            tint = BookTheme.bookColors.gold,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = book.author,
                    style = BookTypography.bodySmall,
                    color = BookTheme.bookColors.inkLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${book.format.name} • ${book.totalChapters} chapters",
                        style = BookTypography.labelSmall,
                        color = BookTheme.bookColors.inkLight.copy(alpha = 0.7f),
                    )
                    Text(
                        text = "${(book.readingProgress * 100).toInt()}%",
                        style = BookTypography.labelMedium,
                        color = BookTheme.bookColors.gold,
                    )
                }

                LinearProgressIndicator(
                    progress = { book.readingProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = BookTheme.bookColors.gold,
                    trackColor = BookTheme.bookColors.paper.copy(alpha = 0.3f),
                )
            }
        }
    }
}

@Composable
fun PlaceholderCover(
    title: String,
    author: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BookTheme.bookColors.leather)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = BookTypography.labelLarge.copy(fontSize = 15.sp),
                color = BookTheme.bookColors.paper,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Box(modifier = Modifier.height(8.dp))
            Text(
                text = author,
                style = BookTypography.labelMedium.copy(fontSize = 12.sp),
                color = BookTheme.bookColors.paper.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun EmptyStateView(onImportClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            Icon(
                imageVector = Icons.Default.MenuBook,
                contentDescription = null,
                tint = BookTheme.bookColors.inkLight.copy(alpha = 0.5f),
                modifier = Modifier.size(80.dp),
            )
            Text(
                text = "Your library is empty",
                style = BookTypography.displayMedium,
                color = BookTheme.bookColors.inkLight,
            )
            Text(
                text = "Add your first book to start reading",
                style = BookTypography.bodyMedium,
                color = BookTheme.bookColors.inkLight.copy(alpha = 0.7f),
            )
            Button(
                onClick = onImportClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BookTheme.bookColors.gold,
                    contentColor = BookTheme.bookColors.ink,
                ),
            ) {
                Text("Add Book", style = BookTypography.labelLarge)
            }
        }
    }
}

@Composable
fun StorageInfoBar(
    storageInfo: StorageManager.StorageInfo,
    onRefresh: () -> Unit,
) {
    val available = storageInfo.formatBytes(storageInfo.totalAvailable)
    val isLow = storageInfo.isLowSpace

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .background(
                if (isLow) {
                    BookTheme.bookColors.ink.copy(alpha = 0.12f)
                } else {
                    BookTheme.bookColors.paperDark
                },
                RoundedCornerShape(8.dp),
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Storage,
                    contentDescription = null,
                    tint = if (isLow) BookTheme.bookColors.ink else BookTheme.bookColors.gold,
                    modifier = Modifier.size(18.dp),
                )
                Box(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isLow) "Low storage • $available left" else "Available: $available",
                    style = BookTypography.labelMedium,
                    color = BookTheme.bookColors.inkLight,
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = "Refresh storage info",
                    tint = BookTheme.bookColors.inkLight,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun ErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                BookTheme.bookColors.ink.copy(alpha = 0.12f),
                RoundedCornerShape(8.dp),
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = message,
            style = BookTypography.bodyMedium,
            color = BookTheme.bookColors.ink,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDismiss) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Dismiss",
                tint = BookTheme.bookColors.inkLight,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
