package com.novelreader.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.novelreader.ui.bookshelf.BookshelfRoute
import com.novelreader.ui.reader.ReaderRoute
import com.novelreader.ui.settings.SettingsRoute

object Routes {
    const val BOOKSHELF = "bookshelf"
    const val READER = "reader/{bookId}"
    const val SETTINGS = "settings"

    fun reader(bookId: Long) = "reader/$bookId"
}

@Composable
fun NovelReaderApp(mainViewModel: MainViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        NavHost(
            navController = navController,
            startDestination = Routes.BOOKSHELF,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Routes.BOOKSHELF) {
                BookshelfRoute(
                    onOpenBook = { bookId -> navController.navigate(Routes.reader(bookId)) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    snackbarHostState = snackbarHostState
                )
            }
            composable(Routes.READER) { backStackEntry ->
                val bookId = backStackEntry.arguments?.getString("bookId")?.toLongOrNull() ?: 0L
                ReaderRoute(
                    bookId = bookId,
                    onBack = { navController.popBackStack() },
                    snackbarHostState = snackbarHostState
                )
            }
            composable(Routes.SETTINGS) {
                SettingsRoute(
                    onBack = { navController.popBackStack() },
                    onThemeChange = { mainViewModel.setThemeMode(it) }
                )
            }
        }
    }
}
