package com.novelreader.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reading_progress")
data class ReadingProgress(
    @PrimaryKey val bookId: Long,
    val chapterIndex: Int = 0,
    val paragraphIndex: Int = 0,
    val pageIndex: Int = 0,
    val scrollOffset: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)
