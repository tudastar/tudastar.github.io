package com.example.tudastar.data.repository

import android.content.Context
import com.example.tudastar.data.local.TudastarDatabaseHelper
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.CustomCard
import com.example.tudastar.data.model.LearningStats
import com.example.tudastar.data.model.MemoryPair
import com.example.tudastar.data.model.PracticeQuestion
import com.example.tudastar.data.model.QuizKind
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.data.model.ScrambleWord
import com.example.tudastar.data.model.practiceQuestions
import com.example.tudastar.data.model.withShuffledOptions
import com.example.tudastar.logic.progress.ReviewRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

class TudastarRepository(context: Context, dbName: String) {

    private val dbHelper = TudastarDatabaseHelper.getInstance(context, dbName)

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

    /** Véletlen gyakorlókérdések megkevert válaszokkal (villámkvíz). */
    suspend fun getRandomPracticeQuestions(count: Int, curriculumOnly: Boolean): List<PracticeQuestion> =
        withContext(Dispatchers.IO) {
            dbHelper.getCards(null, curriculumOnly)
                .flatMap { it.practiceQuestions() }
                .shuffled()
                .take(count)
                .map { it.copy(question = it.question.withShuffledOptions()) }
        }

    /** Gyakorlókérdések a megadott témákból, megkevert válaszokkal (Témakvíz, Igaz vagy hamis?). */
    suspend fun getPracticeQuestions(categories: Collection<Category>, count: Int): List<PracticeQuestion> =
        withContext(Dispatchers.IO) {
            categories.flatMap { dbHelper.getCards(it, curriculumOnly = false) }
                .flatMap { it.practiceQuestions() }
                .shuffled()
                .take(count)
                .map { it.copy(question = it.question.withShuffledOptions()) }
        }

    // ---------- OKOS AJÁNLÁS, SAJÁT KÁRTYÁK ----------

    suspend fun getWeakCategories(): List<Category> = withContext(Dispatchers.IO) { dbHelper.getWeakCategories() }

    /** Azok a témák, amelyekből már olvasott kártyát. */
    suspend fun getReadCategories(): List<Category> = withContext(Dispatchers.IO) { dbHelper.getReadCategories() }

    suspend fun addCustomCard(category: Category, title: String, text: String, question: String, options: List<String>, answer: Int): Long =
        withContext(Dispatchers.IO) { dbHelper.insertCustomCard(category, title, text, question, options, answer) }

    suspend fun getCustomCards(): List<CustomCard> = withContext(Dispatchers.IO) { dbHelper.getCustomCards() }

    suspend fun approveCustomCard(id: Long) = withContext(Dispatchers.IO) { dbHelper.approveCustomCard(id) }

    suspend fun deleteCustomCard(id: Long) = withContext(Dispatchers.IO) { dbHelper.deleteCustomCard(id) }

    // ---------- ISMÉTLÉS ----------

    private fun today(): Long = LocalDate.now().toEpochDay()

    /** Hibázott kérdések felvétele az ismétlendők közé: (kártya-azonosító, kérdés-azonosító). */
    suspend fun addToReview(items: List<Pair<String, String>>) = withContext(Dispatchers.IO) {
        dbHelper.addReviewItems(items, today())
    }

    suspend fun countDueReview(): Int = withContext(Dispatchers.IO) { dbHelper.countDueReview(today()) }

    suspend fun countReviewTotal(): Int = withContext(Dispatchers.IO) { dbHelper.countReviewTotal() }

    /** Az esedékes ismétlendő kérdések (legfeljebb [limit] db), megkevert válaszokkal. */
    suspend fun getDueReviewQuestions(limit: Int = 10): List<PracticeQuestion> = withContext(Dispatchers.IO) {
        val items = dbHelper.getDueReviewItems(today(), limit)
        val cards = mutableMapOf<String, Card?>()
        items.mapNotNull { (cardId, questionId, box) ->
            val card = cards.getOrPut(cardId) { dbHelper.getCardById(cardId) }
            val question = card?.quiz?.firstOrNull { it.id == questionId }
            if (card == null || question == null) {
                // A tartalomfrissítés óta eltűnt kérdés: kivesszük az ismétlendők közül
                dbHelper.removeReview(questionId)
                null
            } else {
                PracticeQuestion(question.withShuffledOptions(), card.id, card.title, card.category, box)
            }
        }
    }

    /** Egy ismétlés eredménye. Igazat ad vissza, ha a kérdés ezzel "megtanult" lett. */
    suspend fun recordReviewAnswer(questionId: String, box: Int, correct: Boolean): Boolean = withContext(Dispatchers.IO) {
        when (val outcome = ReviewRules.afterAnswer(box, correct, today())) {
            ReviewRules.Outcome.Learned -> {
                dbHelper.removeReview(questionId)
                true
            }
            is ReviewRules.Outcome.Reschedule -> {
                dbHelper.rescheduleReview(questionId, outcome.box, outcome.dueDay)
                false
            }
        }
    }
}
