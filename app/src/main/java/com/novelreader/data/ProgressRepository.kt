package com.novelreader.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class ProgressRepository(context: Context) {

    private val progressDao = AppDatabase.getInstance(context).progressDao()

    suspend fun getProgress(bookId: Long): ReadingProgress? = progressDao.getByBookId(bookId)

    fun observeProgress(bookId: Long): Flow<ReadingProgress?> = progressDao.observeByBookId(bookId)

    suspend fun saveProgress(progress: ReadingProgress) {
        progressDao.upsert(progress)
    }

    suspend fun deleteProgress(bookId: Long) {
        progressDao.deleteByBookId(bookId)
    }
}
