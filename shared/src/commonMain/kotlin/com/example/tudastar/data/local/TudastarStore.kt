package com.example.tudastar.data.local

import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.CustomCard
import com.example.tudastar.data.model.LearningStats
import com.example.tudastar.data.model.MemoryPair
import com.example.tudastar.data.model.QuizKind
import com.example.tudastar.data.model.ScrambleWord

/**
 * Egy gyerekprofil adattára: a tananyag (kártyák, memóriapárok, szókirakó) és a haladás
 * (könyvjelzők, olvasottság, jegyzetek, eredmények, ismétlés, saját kártyák).
 *
 * Androidon SQLite (TudastarDatabaseHelper), böngészőben memória + localStorage (WebTudastarStore).
 * A mentés formátuma (exportUserTablesJson) mindkettőnél ugyanaz, így egy telefonos mentés a böngészőben
 * is visszaállítható, és fordítva.
 */
interface TudastarStore {

    /** A tananyag betöltése, ha még nincs meg vagy elavult. Igazat ad, ha most töltődött be. */
    suspend fun ensureContentLoaded(): Boolean

    fun searchCards(query: String, categoryFilter: Category? = null, curriculumOnly: Boolean = false): List<Card>
    fun getCards(category: Category? = null, curriculumOnly: Boolean = false): List<Card>
    fun getCardById(id: String): Card?
    fun getBookmarks(): List<Card>

    fun toggleBookmark(cardId: String): Boolean
    fun markAsRead(cardId: String): Boolean
    fun saveUserNote(cardId: String, note: String)
    fun getWeakCategories(limit: Int = 3): List<Category>
    fun getReadCategories(): List<Category>

    fun getMemoryPairs(category: Category? = null): List<MemoryPair>
    fun getScrambleWords(category: Category? = null): List<ScrambleWord>

    fun insertQuizResult(
        kind: QuizKind,
        category: Category?,
        cardId: String?,
        total: Int,
        correct: Int,
        grade: Int?,
        durationSec: Int,
        mistakes: List<Pair<String, String>>
    ): Long

    fun hasCompletedCardQuiz(cardId: String): Boolean
    fun getLearningStats(recentLimit: Int = 5, weakLimit: Int = 5): LearningStats

    fun insertCustomCard(category: Category, title: String, text: String, question: String, options: List<String>, answer: Int): Long
    fun getCustomCards(): List<CustomCard>
    fun approveCustomCard(id: Long)
    fun deleteCustomCard(id: Long)

    fun addReviewItems(items: List<Pair<String, String>>, today: Long)
    fun getDueReviewItems(today: Long, limit: Int): List<Triple<String, String, Int>>
    fun countDueReview(today: Long): Int
    fun countReviewTotal(): Int
    fun rescheduleReview(questionId: String, box: Int, dueDay: Long)
    fun removeReview(questionId: String)

    /** A felhasználói táblák JSON-ként: {"card_progress":[{...}], "quiz_results":[...], ...}. */
    fun exportUserTablesJson(): String

    /** Visszaállítás: a felhasználói adatok lecserélődnek a mentésre. */
    fun importUserTablesJson(json: String)

    companion object {
        /** A saját (gyerek által írt) kártyák azonosító-előtagja. */
        const val CUSTOM_ID_PREFIX = "own_"
    }
}
