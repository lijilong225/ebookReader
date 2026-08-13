package com.novelreader.data

import android.content.Context
import android.net.Uri
import com.novelreader.parser.EpubParser
import com.novelreader.parser.ParsedBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

sealed class ImportResult {
    data class Success(val book: Book) : ImportResult()
    data class Duplicate(val book: Book?) : ImportResult()
    data class Unsupported(val reason: String) : ImportResult()
    data class Failed(val reason: String) : ImportResult()
}

class BookRepository(private val context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val bookDao = db.bookDao()
    private val fileStore = FileStore(context)

    fun observeBooks(): Flow<List<Book>> = bookDao.observeAll()

    suspend fun importBook(uri: Uri, fileName: String): ImportResult {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val format = when (ext) {
            "txt" -> BookFormat.TXT
            "epub" -> BookFormat.EPUB
            "pdf" -> BookFormat.PDF
            else -> return ImportResult.Unsupported("不支持的格式: .$ext")
        }
        return withContext(Dispatchers.IO) {
            try {
                val filePath = fileStore.importFromUri(uri, fileName)
                if (bookDao.getByFilePath(filePath) != null) {
                    fileStore.delete(filePath)
                    return@withContext ImportResult.Duplicate(null)
                }
                val existing = bookDao.getAll().firstOrNull { it.title == fileName }
                if (existing != null) {
                    fileStore.delete(filePath)
                    return@withContext ImportResult.Duplicate(existing)
                }
                val fileSize = fileStore.fileSize(filePath)
                val book = Book(
                    title = fileName.removeSuffix(".$ext"),
                    format = format,
                    filePath = filePath,
                    fileSize = fileSize
                )
                val id = bookDao.insert(book)
                val inserted = bookDao.getById(id) ?: book.copy(id = id)

                if (format == BookFormat.EPUB) {
                    try {
                        val bytes = fileStore.readBytes(filePath)
                        val parsed = EpubParser().parse(bytes, fileName)
                        parsed.coverBytes?.let { cover ->
                            val coverPath = fileStore.writeCover(id, cover)
                            val updated = inserted.copy(coverPath = coverPath, author = inserted.author ?: parsed.author)
                            bookDao.delete(inserted)
                            bookDao.insert(updated)
                        }
                    } catch (_: Exception) {
                    }
                }
                ImportResult.Success(bookDao.getById(id) ?: inserted)
            } catch (e: Exception) {
                ImportResult.Failed(e.message ?: "导入失败")
            }
        }
    }

    suspend fun getBook(id: Long): Book? = bookDao.getById(id)

    suspend fun deleteBook(book: Book) {
        db.progressDao().deleteByBookId(book.id)
        bookDao.delete(book)
        fileStore.delete(book.filePath)
        fileStore.delete(book.coverPath)
    }

    suspend fun readFile(path: String): ByteArray = withContext(Dispatchers.IO) {
        fileStore.readBytes(path)
    }
}
