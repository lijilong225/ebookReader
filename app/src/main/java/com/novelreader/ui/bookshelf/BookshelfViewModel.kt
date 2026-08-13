package com.novelreader.ui.bookshelf

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.novelreader.data.Book
import com.novelreader.data.BookRepository
import com.novelreader.data.ImportResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BookshelfUiState(
    val books: List<Book> = emptyList(),
    val isImporting: Boolean = false
)

class BookshelfViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BookRepository(application)

    private val _uiState = MutableStateFlow(BookshelfUiState())
    val uiState: StateFlow<BookshelfUiState> = _uiState.asStateFlow()

    private val _events = MutableStateFlow<BookshelfEvent?>(null)
    val events: StateFlow<BookshelfEvent?> = _events.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeBooks().collect { books ->
                _uiState.value = _uiState.value.copy(books = books)
            }
        }
    }

    fun importBook(uri: Uri, fileName: String?) {
        val name = fileName ?: "未命名书籍"
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isImporting = true)
            val result = repository.importBook(uri, name)
            _uiState.value = _uiState.value.copy(isImporting = false)
            _events.value = when (result) {
                is ImportResult.Success -> BookshelfEvent.ShowMessage("已导入《${result.book.title}》")
                is ImportResult.Duplicate -> BookshelfEvent.ShowMessage("该书已在书架中")
                is ImportResult.Unsupported -> BookshelfEvent.ShowMessage(result.reason)
                is ImportResult.Failed -> BookshelfEvent.ShowMessage("导入失败: ${result.reason}")
            }
        }
    }

    fun deleteBook(book: Book) {
        viewModelScope.launch {
            repository.deleteBook(book)
            _events.value = BookshelfEvent.ShowMessage("已删除《${book.title}》")
        }
    }

    fun consumeEvent() {
        _events.value = null
    }
}

sealed class BookshelfEvent {
    data class ShowMessage(val message: String) : BookshelfEvent()
}
