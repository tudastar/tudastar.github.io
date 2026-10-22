package com.example.tudastar.data.repository

import android.content.Context
import com.example.tudastar.data.local.TudastarDatabaseHelper
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.LearningStats
import com.example.tudastar.data.model.MemoryPair
import com.example.tudastar.data.model.QuizKind
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.data.model.ScrambleWord
import com.example.tudastar.data.model.withShuffledOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SearchRepository(context: Context) {

    private val dbHelper = TudastarDatabaseHelper.getInstance(context)

    suspend fun search(query: String, category: Category? = null, curriculumOnly: Boolean = false): List<Card> =
        withContext(Dispatchers.IO) {
            dbHelper.searchCards(query, category, curriculumOnly)
        }

    /** Kártyák kategória szerint; null = minden kategória. */
    suspend fun getCards(category: Category? = null, curriculumOnly: Boolean = false): List<Card> =
        withContext(Dispatchers.IO) {
            dbHelper.getCards(category, curriculumOnly)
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

    /** Igazat ad vissza, ha a kártyát most olvasta el először. */
    suspend fun markAsRead(cardId: String): Boolean = withContext(Dispatchers.IO) {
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

    /** Véletlen kérdések (megkevert válaszokkal) a párbajhoz és egyéb gyorsjátékokhoz. */
    suspend fun getRandomQuestions(count: Int, curriculumOnly: Boolean = false): List<QuizQuestion> =
        withContext(Dispatchers.IO) {
            dbHelper.getCards(null, curriculumOnly)
                .flatMap { it.quiz }
                .shuffled()
                .take(count)
                .map { it.withShuffledOptions() }
        }

    suspend fun saveQuizResult(
        kind: QuizKind,
        category: Category?,
        cardId: String?,
        total: Int,
        correct: Int,
        grade: Int?,
        durationSec: Int,
        mistakes: List<Pair<String, String>>
    ): Long = withContext(Dispatchers.IO) {
        dbHelper.insertQuizResult(kind, category, cardId, total, correct, grade, durationSec, mistakes)
    }

    suspend fun hasCompletedCardQuiz(cardId: String): Boolean = withContext(Dispatchers.IO) {
        dbHelper.hasCompletedCardQuiz(cardId)
    }

    suspend fun getLearningStats(): LearningStats = withContext(Dispatchers.IO) {
        dbHelper.getLearningStats()
    }
}
