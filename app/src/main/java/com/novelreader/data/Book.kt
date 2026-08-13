package com.novelreader.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class BookFormat(val ext: String) {
    TXT("txt"),
    EPUB("epub"),
    PDF("pdf")
}

@Entity(
    tableName = "books",
    indices = [Index(value = ["filePath"], unique = true)]
)
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String? = null,
    val format: BookFormat,
    val filePath: String,
    val coverPath: String? = null,
    val fileSize: Long = 0,
    val importedAt: Long = System.currentTimeMillis()
)
