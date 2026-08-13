package com.novelreader.data

import android.content.Context
import android.net.Uri
import java.io.File

class FileStore(private val context: Context) {

    private val booksDir: File = File(context.filesDir, "books").apply { mkdirs() }
    private val coversDir: File = File(context.filesDir, "covers").apply { mkdirs() }

    fun importFromUri(uri: Uri, fileName: String): String {
        val dest = File(booksDir, "${System.currentTimeMillis()}_$fileName")
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("无法读取所选文件")
        return dest.absolutePath
    }
    fun writeFile(content: ByteArray, fileName: String): String {
        val dest = File(booksDir, "${System.currentTimeMillis()}_$fileName")
        dest.writeBytes(content)
        return dest.absolutePath
    }

    fun readBytes(path: String): ByteArray = File(path).readBytes()

    fun fileSize(path: String): Long = File(path).length()

    fun writeCover(bookId: Long, bytes: ByteArray): String {
        val dest = File(coversDir, "cover_$bookId.jpg")
        dest.writeBytes(bytes)
        return dest.absolutePath
    }

    fun delete(path: String?) {
        if (path != null) File(path).delete()
    }
}
