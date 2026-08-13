package com.novelreader.parser

import android.net.Uri
import com.novelreader.data.BookFormat

data class Chapter(
    val index: Int,
    val title: String,
    val paragraphs: List<String>,
    val pageIndex: Int = 0
)

data class TocEntry(
    val title: String,
    val chapterIndex: Int,
    val level: Int
)

data class ParsedBook(
    val title: String,
    val author: String? = null,
    val coverUri: Uri? = null,
    val coverBytes: ByteArray? = null,
    val chapters: List<Chapter>,
    val toc: List<TocEntry>,
    val format: BookFormat
)

interface ReaderParser {
    fun supports(format: BookFormat): Boolean
    suspend fun parse(content: ByteArray, fileName: String): ParsedBook
}
