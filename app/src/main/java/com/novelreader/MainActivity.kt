package com.novelreader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.novelreader.data.PreferencesRepository
import com.novelreader.data.ThemeMode
import com.novelreader.ui.MainViewModel
import com.novelreader.ui.NovelReaderApp
import com.novelreader.ui.theme.NovelReaderTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefsRepo = PreferencesRepository(applicationContext)
        setContent {
            val mainVm: MainViewModel = viewModel(factory = MainViewModel.Factory(prefsRepo))
            val themeMode by mainVm.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            NovelReaderTheme(themeMode = themeMode) {
                NovelReaderApp(mainViewModel = mainVm)
            }
        }
    }
}
