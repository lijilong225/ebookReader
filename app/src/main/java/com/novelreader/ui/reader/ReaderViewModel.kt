package com.novelreader.ui.reader

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.novelreader.data.Book
import com.novelreader.data.BookFormat
import com.novelreader.data.BookRepository
import com.novelreader.data.PreferencesRepository
import com.novelreader.data.ProgressRepository
import com.novelreader.data.ReadingProgress
import com.novelreader.data.TapLayout
import com.novelreader.parser.Chapter
import com.novelreader.parser.ParserRegistry
import com.novelreader.ui.theme.ReaderBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class ReaderState {
    object Loading : ReaderState()
    data class Ready(val parsed: ReaderContent) : ReaderState()
    data class Error(val message: String) : ReaderState()
}

data class ReaderContent(
    val book: Book,
    val title: String,
    val chapters: List<Chapter>,
    val pageCount: Int = 0,
    val isPdf: Boolean = false
)

data class ReaderUiState(
    val state: ReaderState = ReaderState.Loading,
    val currentChapterIndex: Int = 0,
    val currentParagraphIndex: Int = 0,
    val currentPage: Int = 0,
    val fontSize: Float = 18f,
    val lineSpacing: Float = 1.5f,
    val showControls: Boolean = false,
    val isDarkReader: Boolean = false,
    val background: ReaderBackground = ReaderBackground.BEIGE,
    val customBackgroundColor: Long = 0xFFFDF6E3,
    val customTextColor: Long = 0xFF212121,
    val tapLayout: TapLayout = TapLayout.THIRD
)

class ReaderViewModel(
    application: Application,
    private val bookId: Long
) : AndroidViewModel(application) {

    private val bookRepository = BookRepository(application)
    private val progressRepository = ProgressRepository(application)
    private val prefsRepo = PreferencesRepository(application)

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private val _saveEvents = MutableStateFlow(false)
    val saveEvents: StateFlow<Boolean> = _saveEvents.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = prefsRepo.prefs.first()
            _uiState.value = _uiState.value.copy(
                fontSize = prefs.fontSize,
                lineSpacing = prefs.lineSpacing,
                isDarkReader = prefs.isDarkReader,
                background = prefs.background,
                customBackgroundColor = prefs.customBackgroundColor,
                customTextColor = prefs.customTextColor,
                tapLayout = prefs.tapLayout
            )
            loadBook()
        }
    }

    private suspend fun loadBook() {
        val book = bookRepository.getBook(bookId)
        if (book == null) {
            _uiState.value = ReaderUiState(state = ReaderState.Error("书籍不存在"))
            return
        }
        val progress = progressRepository.getProgress(bookId)
        withContext(Dispatchers.IO) {
            try {
                when (book.format) {
                    BookFormat.PDF -> {
                        val bytes = bookRepository.readFile(book.filePath)
                        val pageCount = withContext(Dispatchers.Default) {
                            com.novelreader.parser.PdfParser.getPageCount(bytes)
                        }
                        val chapters = (0 until pageCount).map { i ->
                            Chapter(i, "第 ${i + 1} 页", emptyList(), pageIndex = i)
                        }
                        val initialPage = progress?.pageIndex ?: 0
                        _uiState.value = ReaderUiState(
                            state = ReaderState.Ready(
                                ReaderContent(book, book.title, chapters, pageCount = pageCount, isPdf = true)
                            ),
                            currentChapterIndex = initialPage,
                            currentPage = initialPage,
                            fontSize = _uiState.value.fontSize,
                            lineSpacing = _uiState.value.lineSpacing,
                            isDarkReader = _uiState.value.isDarkReader,
                            background = _uiState.value.background,
                            customBackgroundColor = _uiState.value.customBackgroundColor,
                            customTextColor = _uiState.value.customTextColor,
                            tapLayout = _uiState.value.tapLayout
                        )
                    }
                    else -> {
                        val bytes = bookRepository.readFile(book.filePath)
                        val parsed = ParserRegistry.parse(book.format, bytes, book.title)
                        val initialChapter = progress?.chapterIndex ?: 0
                        val initialParagraph = progress?.paragraphIndex ?: 0
                        _uiState.value = ReaderUiState(
                            state = ReaderState.Ready(
                                ReaderContent(book, parsed.title, parsed.chapters)
                            ),
                            currentChapterIndex = initialChapter.coerceIn(0, parsed.chapters.lastIndex),
                            currentParagraphIndex = initialParagraph,
                            fontSize = _uiState.value.fontSize,
                            lineSpacing = _uiState.value.lineSpacing,
                            isDarkReader = _uiState.value.isDarkReader,
                            background = _uiState.value.background,
                            customBackgroundColor = _uiState.value.customBackgroundColor,
                            customTextColor = _uiState.value.customTextColor,
                            tapLayout = _uiState.value.tapLayout
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = ReaderUiState(
                    state = ReaderState.Error(e.message ?: "书籍解析失败")
                )
            }
        }
    }

    fun nextChapter() {
        val state = _uiState.value
        val ready = state.state as? ReaderState.Ready ?: return
        if (ready.parsed.isPdf) {
            if (state.currentPage < ready.parsed.pageCount - 1) {
                _uiState.value = state.copy(
                    currentPage = state.currentPage + 1,
                    currentChapterIndex = state.currentPage + 1
                )
            }
        } else {
            if (state.currentChapterIndex < ready.parsed.chapters.lastIndex) {
                _uiState.value = state.copy(
                    currentChapterIndex = state.currentChapterIndex + 1,
                    currentParagraphIndex = 0
                )
            }
        }
    }

    fun prevChapter() {
        val state = _uiState.value
        val ready = state.state as? ReaderState.Ready ?: return
        if (ready.parsed.isPdf) {
            if (state.currentPage > 0) {
                _uiState.value = state.copy(
                    currentPage = state.currentPage - 1,
                    currentChapterIndex = state.currentPage - 1
                )
            }
        } else {
            if (state.currentChapterIndex > 0) {
                _uiState.value = state.copy(
                    currentChapterIndex = state.currentChapterIndex - 1,
                    currentParagraphIndex = 0
                )
            }
        }
    }

    fun setParagraph(paragraphIndex: Int) {
        _uiState.value = _uiState.value.copy(currentParagraphIndex = paragraphIndex)
    }

    fun goToChapter(index: Int) {
        val state = _uiState.value
        val ready = state.state as? ReaderState.Ready ?: return
        if (index in ready.parsed.chapters.indices) {
            if (ready.parsed.isPdf) {
                _uiState.value = state.copy(
                    currentChapterIndex = index,
                    currentPage = index
                )
            } else {
                _uiState.value = state.copy(
                    currentChapterIndex = index,
                    currentParagraphIndex = 0
                )
            }
        }
    }

    fun toggleControls() {
        _uiState.value = _uiState.value.copy(showControls = !_uiState.value.showControls)
    }

    fun setShowControls(show: Boolean) {
        _uiState.value = _uiState.value.copy(showControls = show)
    }

    fun updateFontSize(size: Float) {
        _uiState.value = _uiState.value.copy(fontSize = size)
        viewModelScope.launch { prefsRepo.setFontSize(size) }
    }

    fun updateLineSpacing(spacing: Float) {
        _uiState.value = _uiState.value.copy(lineSpacing = spacing)
        viewModelScope.launch { prefsRepo.setLineSpacing(spacing) }
    }

    fun toggleDarkReader() {
        val dark = !_uiState.value.isDarkReader
        _uiState.value = _uiState.value.copy(isDarkReader = dark)
        viewModelScope.launch { prefsRepo.setDarkReader(dark) }
    }

    fun setBackground(background: ReaderBackground) {
        _uiState.value = _uiState.value.copy(background = background)
        viewModelScope.launch { prefsRepo.setBackground(background) }
    }

    fun setCustomColors(background: Long, text: Long) {
        _uiState.value = _uiState.value.copy(
            customBackgroundColor = background,
            customTextColor = text
        )
        viewModelScope.launch { prefsRepo.setCustomColors(background, text) }
    }

    fun setTapLayout(layout: TapLayout) {
        _uiState.value = _uiState.value.copy(tapLayout = layout)
        viewModelScope.launch { prefsRepo.setTapLayout(layout) }
    }

    fun saveProgress() {
        val state = _uiState.value
        val ready = state.state as? ReaderState.Ready ?: return
        viewModelScope.launch {
            progressRepository.saveProgress(
                ReadingProgress(
                    bookId = bookId,
                    chapterIndex = state.currentChapterIndex,
                    paragraphIndex = state.currentParagraphIndex,
                    pageIndex = if (ready.parsed.isPdf) state.currentPage else 0,
                    scrollOffset = 0
                )
            )
            _saveEvents.value = true
        }
    }

    fun consumeSaveEvent() {
        _saveEvents.value = false
    }

    companion object {
        fun factory(application: Application, bookId: Long): androidx.lifecycle.ViewModelProvider.Factory =
            object : androidx.lifecycle.ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    return ReaderViewModel(application, bookId) as T
                }
            }
    }
}
