package com.example.tudastar.data.local

import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.CustomCard
import com.example.tudastar.data.model.LearningStats
import com.example.tudastar.data.model.MemoryPair
import com.example.tudastar.data.model.QuizKind
import com.example.tudastar.data.model.QuizResultEntry
import com.example.tudastar.data.model.ScrambleWord
import com.example.tudastar.data.model.WeakTopic
import com.example.tudastar.platform.Time
import com.example.tudastar.util.json.JSONArray
import com.example.tudastar.util.json.JSONObject

/**
 * Az adattár memóriában (a böngészős változathoz): a tananyag egyszer töltődik be, a felhasználói adatok
 * minden változás után JSON-ként mentődnek ([persist], böngészőben localStorage).
 *
 * A lekérdezések pontosan az Android SQLite-változat (TudastarDatabaseHelper) szabályait követik
 * (szűrés, sorrend, korlátok), a mentett formátum pedig az ottani exportUserTables-szel azonos.
 */
class MemoryTudastarStore(
    private val loadContent: suspend () -> ContentData,
    private val loadSaved: () -> String?,
    private val persist: (String) -> Unit,
    private val today: () -> String = { Time.dayKey() },
    private val now: () -> Long = { Time.nowMillis() }
) : TudastarStore {

    private class Progress(
        var isBookmarked: Boolean = false,
        var isRead: Boolean = false,
        var readCount: Int = 0,
        var readAt: Long? = null,
        var userNote: String? = null
    )

    private class Mistake(val resultId: Long, val cardId: String, val questionId: String)

    private class Review(val cardId: String, var box: Int, var dueDay: Long)

    private var content: ContentData? = null
    private var contentCards: Map<String, Card> = emptyMap()
    private var searchIndex: Map<String, Pair<String, String>> = emptyMap() // id -> (search_title, search_text)

    private val progress = LinkedHashMap<String, Progress>()
    private val results = mutableListOf<QuizResultEntry>()
    private val mistakes = mutableListOf<Mistake>()
    private val custom = mutableListOf<CustomCard>()
    private val review = LinkedHashMap<String, Review>()
    private var nextResultId = 1L
    private var nextCustomId = 1L

    init {
        loadSaved()?.let { runCatching { readUserTables(JSONObject(it)) } }
    }

    // ---------- TARTALOM ----------

    override suspend fun ensureContentLoaded(): Boolean {
        if (content != null) return false
        val data = loadContent()
        content = data
        rebuildCards()
        return true
    }

    /** A tananyag + a jóváhagyott saját kártyák (az SQLite cards táblájának megfelelője). */
    private fun rebuildCards() {
        val map = LinkedHashMap<String, Card>()
        content?.cards?.forEach { map[it.id] = it }
        custom.filter { it.approved }.forEach { map[it.cardId] = it.toCard() }
        contentCards = map
        searchIndex = map.mapValues { (_, card) ->
            val source = listOf(
                card.title, card.summary, card.explanation, card.didYouKnow, card.example,
                card.takeaways.joinToString(" "), card.category.huName
            ).joinToString(" ")
            SearchText.normalize(card.title) to SearchText.normalize(source)
        }
    }

    private fun Card.withProgress(): Card {
        val p = progress[id] ?: return this
        return copy(isBookmarked = p.isBookmarked, isRead = p.isRead, readCount = p.readCount, userNote = p.userNote)
    }

    private fun Card.isAvailable(day: String): Boolean = availableFrom == null || availableFrom <= day

    private val cardOrder = compareBy<Card>({ it.category.name }, { it.pack }, { it.id })

    override fun searchCards(query: String, categoryFilter: Category?, curriculumOnly: Boolean): List<Card> {
        val terms = SearchText.terms(query)
        if (terms.isEmpty()) return emptyList()
        val day = today()
        return contentCards.values
            .filter { card ->
                val text = searchIndex[card.id]?.second.orEmpty()
                card.isAvailable(day) && terms.all { it in text } &&
                    (categoryFilter == null || card.category == categoryFilter) &&
                    (!curriculumOnly || card.isCurriculum)
            }
            .sortedWith(compareBy<Card>({ if (terms.first() in searchIndex[it.id]?.first.orEmpty()) 0 else 1 }, { it.title }))
            .take(100)
            .map { it.withProgress() }
    }

    override fun getCards(category: Category?, curriculumOnly: Boolean): List<Card> {
        val day = today()
        return contentCards.values
            .filter { it.isAvailable(day) && (category == null || it.category == category) && (!curriculumOnly || it.isCurriculum) }
            .sortedWith(cardOrder)
            .map { it.withProgress() }
    }

    override fun getCardById(id: String): Card? = contentCards[id]?.withProgress()

    override fun getBookmarks(): List<Card> =
        progress.filter { it.value.isBookmarked }.keys.mapNotNull { contentCards[it] }
            .sortedBy { it.title }
            .map { it.withProgress() }

    // ---------- HALADÁS ----------

    override fun toggleBookmark(cardId: String): Boolean {
        val p = progress.getOrPut(cardId) { Progress() }
        p.isBookmarked = !p.isBookmarked
        save()
        return p.isBookmarked
    }

    override fun markAsRead(cardId: String): Boolean {
        val p = progress.getOrPut(cardId) { Progress() }
        val first = !p.isRead
        if (first) {
            p.isRead = true
            p.readAt = now()
        }
        p.readCount += 1
        save()
        return first
    }

    override fun saveUserNote(cardId: String, note: String) {
        progress.getOrPut(cardId) { Progress() }.userNote = note.ifBlank { null }
        save()
    }

    override fun getWeakCategories(limit: Int): List<Category> =
        mistakes.mapNotNull { contentCards[it.cardId]?.category }
            .groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }
            .take(limit).map { it.key }

    override fun getReadCategories(): List<Category> =
        progress.filter { it.value.isRead }.keys.mapNotNull { contentCards[it]?.category }.distinct()

    override fun getMemoryPairs(category: Category?): List<MemoryPair> =
        content?.pairs.orEmpty().filter { category == null || it.first == category }.map { it.second }

    override fun getScrambleWords(category: Category?): List<ScrambleWord> =
        content?.words.orEmpty().filter { category == null || it.first == category }.map { it.second }

    // ---------- EREDMÉNYEK ----------

    override fun insertQuizResult(
        kind: QuizKind,
        category: Category?,
        cardId: String?,
        total: Int,
        correct: Int,
        grade: Int?,
        durationSec: Int,
        mistakes: List<Pair<String, String>>
    ): Long {
        val id = nextResultId++
        results += QuizResultEntry(id, now(), kind, category, cardId, total, correct, grade, durationSec)
        mistakes.forEach { (c, q) -> this.mistakes += Mistake(id, c, q) }
        save()
        return id
    }

    override fun hasCompletedCardQuiz(cardId: String): Boolean =
        results.any { it.kind == QuizKind.CARD_QUIZ && it.cardId == cardId }

    override fun getLearningStats(recentLimit: Int, weakLimit: Int): LearningStats {
        val day = today()
        val available = contentCards.values.filter { it.isAvailable(day) }
        val readIds = progress.filter { it.value.isRead }.keys.filter { it in contentCards }
        val exams = results.filter { it.kind == QuizKind.EXAM }
        val grades = exams.mapNotNull { it.grade }

        val weak = mistakes.filter { it.cardId in contentCards }
            .groupingBy { it.cardId }.eachCount()
            .map { (id, n) -> contentCards.getValue(id).let { WeakTopic(id, it.title, it.category, n) } }
            .sortedWith(compareByDescending<WeakTopic> { it.mistakes }.thenBy { it.title })
            .take(weakLimit)

        return LearningStats(
            cardsRead = readIds.size,
            totalCards = available.size,
            curriculumCardsRead = readIds.count { contentCards[it]?.isCurriculum == true },
            curriculumCardsTotal = available.count { it.isCurriculum },
            examsTaken = exams.size,
            cardQuizzesTaken = results.count { it.kind == QuizKind.CARD_QUIZ },
            averageExamGrade = if (grades.isEmpty()) null else grades.average(),
            recentExams = exams.sortedByDescending { it.createdAt }.take(recentLimit),
            weakTopics = weak
        )
    }

    // ---------- SAJÁT KÁRTYÁK ----------

    override fun insertCustomCard(category: Category, title: String, text: String, question: String, options: List<String>, answer: Int): Long {
        val id = nextCustomId++
        custom += CustomCard(id, category, title, text, question, options, answer, approved = false, createdAt = now())
        save()
        return id
    }

    override fun getCustomCards(): List<CustomCard> = custom.sortedByDescending { it.createdAt }

    override fun approveCustomCard(id: Long) {
        val i = custom.indexOfFirst { it.id == id }
        if (i < 0) return
        custom[i] = custom[i].copy(approved = true)
        rebuildCards()
        save()
    }

    override fun deleteCustomCard(id: Long) {
        custom.removeAll { it.id == id }
        rebuildCards()
        save()
    }

    // ---------- ISMÉTLÉS ----------

    override fun addReviewItems(items: List<Pair<String, String>>, today: Long) {
        if (items.isEmpty()) return
        items.forEach { (cardId, questionId) ->
            review.remove(questionId)
            review[questionId] = Review(cardId, 1, today)
        }
        save()
    }

    override fun getDueReviewItems(today: Long, limit: Int): List<Triple<String, String, Int>> =
        review.entries.filter { it.value.dueDay <= today }
            .sortedWith(compareBy({ it.value.dueDay }, { it.value.box }))
            .take(limit)
            .map { Triple(it.value.cardId, it.key, it.value.box) }

    override fun countDueReview(today: Long): Int = review.values.count { it.dueDay <= today }

    override fun countReviewTotal(): Int = review.size

    override fun rescheduleReview(questionId: String, box: Int, dueDay: Long) {
        review[questionId]?.let {
            it.box = box
            it.dueDay = dueDay
            save()
        }
    }

    override fun removeReview(questionId: String) {
        if (review.remove(questionId) != null) save()
    }

    // ---------- MENTÉS / VISSZAÁLLÍTÁS ----------

    private fun save() = persist(exportUserTablesJson())

    private fun Boolean.toInt() = if (this) 1 else 0

    override fun exportUserTablesJson(): String {
        val out = JSONObject()
        out.put("card_progress", JSONArray().also { arr ->
            progress.forEach { (id, p) ->
                arr.put(
                    JSONObject().put("card_id", id).put("is_bookmarked", p.isBookmarked.toInt()).put("is_read", p.isRead.toInt())
                        .put("read_count", p.readCount).put("read_at", p.readAt).put("user_note", p.userNote)
                )
            }
        })
        out.put("quiz_results", JSONArray().also { arr ->
            results.forEach { r ->
                arr.put(
                    JSONObject().put("id", r.id).put("created_at", r.createdAt).put("kind", r.kind.name).put("category", r.category?.name)
                        .put("card_id", r.cardId).put("total", r.total).put("correct", r.correct).put("grade", r.grade)
                        .put("duration_sec", r.durationSec)
                )
            }
        })
        out.put("quiz_mistakes", JSONArray().also { arr ->
            mistakes.forEach { arr.put(JSONObject().put("result_id", it.resultId).put("card_id", it.cardId).put("question_id", it.questionId)) }
        })
        out.put("custom_cards", JSONArray().also { arr ->
            custom.forEach { c ->
                arr.put(
                    JSONObject().put("id", c.id).put("category", c.category.name).put("title", c.title).put("text", c.text)
                        .put("question", c.question).put("options_json", JSONArray(c.options).toString()).put("answer", c.answer)
                        .put("approved", c.approved.toInt()).put("created_at", c.createdAt)
                )
            }
        })
        out.put("review_items", JSONArray().also { arr ->
            review.forEach { (q, r) -> arr.put(JSONObject().put("question_id", q).put("card_id", r.cardId).put("box", r.box).put("due_day", r.dueDay)) }
        })
        return out.toString()
    }

    override fun importUserTablesJson(json: String) {
        readUserTables(JSONObject(json))
        rebuildCards()
        save()
    }

    private fun readUserTables(data: JSONObject) {
        progress.clear(); results.clear(); mistakes.clear(); custom.clear(); review.clear()

        data.optJSONArray("card_progress")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("card_id").ifBlank { null } ?: continue
                progress[id] = Progress(
                    isBookmarked = o.optInt("is_bookmarked") == 1,
                    isRead = o.optInt("is_read") == 1,
                    readCount = o.optInt("read_count"),
                    readAt = if (o.isNull("read_at")) null else o.optLong("read_at"),
                    userNote = if (o.isNull("user_note")) null else o.optString("user_note")
                )
            }
        }
        data.optJSONArray("quiz_results")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val kind = runCatching { QuizKind.valueOf(o.optString("kind")) }.getOrNull() ?: continue
                results += QuizResultEntry(
                    id = o.optLong("id"),
                    createdAt = o.optLong("created_at"),
                    kind = kind,
                    category = if (o.isNull("category")) null else Category.fromString(o.optString("category")),
                    cardId = if (o.isNull("card_id")) null else o.optString("card_id"),
                    total = o.optInt("total"),
                    correct = o.optInt("correct"),
                    grade = if (o.isNull("grade")) null else o.optInt("grade"),
                    durationSec = o.optInt("duration_sec")
                )
            }
        }
        data.optJSONArray("quiz_mistakes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                mistakes += Mistake(o.optLong("result_id"), o.optString("card_id"), o.optString("question_id"))
            }
        }
        data.optJSONArray("custom_cards")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val opts = runCatching { JSONArray(o.optString("options_json", "[]")) }.getOrElse { JSONArray() }
                custom += CustomCard(
                    id = o.optLong("id"),
                    category = Category.fromString(o.optString("category")),
                    title = o.optString("title"),
                    text = o.optString("text"),
                    question = o.optString("question"),
                    options = (0 until opts.length()).map { opts.getString(it) },
                    answer = o.optInt("answer"),
                    approved = o.optInt("approved") == 1,
                    createdAt = o.optLong("created_at")
                )
            }
        }
        data.optJSONArray("review_items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val q = o.optString("question_id").ifBlank { null } ?: continue
                review[q] = Review(o.optString("card_id"), o.optInt("box", 1), o.optLong("due_day"))
            }
        }
        nextResultId = (results.maxOfOrNull { it.id } ?: 0L) + 1
        nextCustomId = (custom.maxOfOrNull { it.id } ?: 0L) + 1
    }
}
