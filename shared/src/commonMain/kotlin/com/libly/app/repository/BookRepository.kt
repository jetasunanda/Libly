package com.libly.app.repository

import com.libly.app.core.model.Book

interface BookRepository {
    suspend fun getBooks(): List<Book>

    suspend fun searchBooks(query: String): List<Book>

    suspend fun getBook(id: String): Book?

    suspend fun saveBook(book: Book)

    suspend fun markOpened(bookId: String, openedAt: Long)

    suspend fun deleteBook(bookId: String)
}
