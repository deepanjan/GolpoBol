package com.bookreader.app.presentation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bookreader.app.domain.model.AppTheme
import com.bookreader.app.presentation.gallery.BookGalleryScreen
import com.bookreader.app.presentation.gallery.BookGalleryViewModel
import com.bookreader.app.presentation.reader.BookReaderScreen
import com.bookreader.app.presentation.reader.BookReaderViewModel
import com.bookreader.app.presentation.settings.SettingsScreen
import com.bookreader.app.presentation.theme.BookTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    /** Asks for notification access so the narration controls can be shown. */
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* optional */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        requestNotificationPermission()

        // The import launcher needs an Activity to register its file picker.
        viewModel.setActivity(this)
        viewModel.loadStorageInfo()

        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val themeType = preferences?.theme ?: AppTheme.SYSTEM

            BookTheme(themeType = themeType) {
                val navController = rememberNavController()

                // Open a book once it finished importing.
                LaunchedEffect(Unit) {
                    viewModel.openBook.collect { bookId ->
                        navController.navigate("reader/$bookId")
                    }
                }

                NavHost(navController = navController, startDestination = "gallery") {
                    composable("gallery") {
                        val galleryViewModel: BookGalleryViewModel = hiltViewModel()
                        BookGalleryScreen(
                            viewModel = galleryViewModel,
                            onBookClick = { book ->
                                navController.navigate("reader/${book.id}")
                            },
                            onImportClick = { viewModel.onImportClick() },
                            onSettingsClick = { navController.navigate("settings") },
                        )
                    }
                    composable(
                        route = "reader/{bookId}",
                        arguments = listOf(navArgument("bookId") { type = NavType.LongType })
                    ) { entry ->
                        val bookId = entry.arguments?.getLong("bookId") ?: return@composable
                        BookReaderScreen(
                            viewModel = hiltViewModel<BookReaderViewModel>(),
                            bookId = bookId,
                            onBackPress = { navController.popBackStack() },
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            viewModel = hiltViewModel(),
                            onBackPress = { navController.popBackStack() },
                        )
                    }
                }
            }
        }

        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun handleIntent(intent: Intent?) {
        intent?.let { intent ->
            if (Intent.ACTION_VIEW == intent.action) {
                intent.data?.let { uri ->
                    lifecycleScope.launch {
                        viewModel.handleIncomingFile(uri)
                    }
                }
            }
        }
    }
}
