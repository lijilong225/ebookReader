package com.novelreader.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(book: Book): Long

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getById(id: Long): Book?

    @Query("SELECT * FROM books ORDER BY importedAt DESC")
    fun observeAll(): Flow<List<Book>>

    @Query("SELECT * FROM books ORDER BY importedAt DESC")
    suspend fun getAll(): List<Book>

    @Query("SELECT * FROM books WHERE filePath = :filePath LIMIT 1")
    suspend fun getByFilePath(filePath: String): Book?

    @Query("SELECT * FROM books WHERE filePath = :filePath LIMIT 1")
    fun observeByFilePath(filePath: String): Flow<Book?>

    @Delete
    suspend fun delete(book: Book)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteById(id: Long)
}
