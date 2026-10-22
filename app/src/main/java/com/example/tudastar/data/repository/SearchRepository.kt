package com.example.tudastar.data.repository

import android.content.Context
import com.example.tudastar.data.local.TudastarDatabaseHelper
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.MemoryPair
import com.example.tudastar.data.model.ScrambleWord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SearchRepository(context: Context) {

    private val dbHelper = TudastarDatabaseHelper.getInstance(context)

    suspend fun search(query: String, category: Category? = null): List<Card> = withContext(Dispatchers.IO) {
        dbHelper.searchCards(query, category)
    }

    suspend fun getCardsByCategory(category: Category): List<Card> = withContext(Dispatchers.IO) {
        dbHelper.getCardsByCategory(category)
    }

    suspend fun getCardById(id: String): Card? = withContext(Dispatchers.IO) {
        dbHelper.getCardById(id)
    }

    suspend fun getBookmarks(): List<Card> = withContext(Dispatchers.IO) {
        dbHelper.getBookmarks()
    }

    suspend fun toggleBookmark(cardId: String): Boolean = withContext(Dispatchers.IO) {
        dbHelper.toggleBookmark(cardId)
    }

    suspend fun markAsRead(cardId: String) = withContext(Dispatchers.IO) {
        dbHelper.markAsRead(cardId)
    }

    suspend fun saveNote(cardId: String, note: String) = withContext(Dispatchers.IO) {
        dbHelper.saveUserNote(cardId, note)
    }

    suspend fun getMemoryPairs(category: Category? = null): List<MemoryPair> = withContext(Dispatchers.IO) {
        dbHelper.getMemoryPairs(category)
    }

    suspend fun getScrambleWords(category: Category? = null): List<ScrambleWord> = withContext(Dispatchers.IO) {
        dbHelper.getScrambleWords(category)
    }
}
