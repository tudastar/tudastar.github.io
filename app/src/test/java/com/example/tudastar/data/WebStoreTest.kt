package com.example.tudastar.data

import com.example.tudastar.data.local.ContentData
import com.example.tudastar.data.local.ContentParser
import com.example.tudastar.data.local.MemoryTudastarStore
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.QuizKind
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A böngészős adattár (MemoryTudastarStore) a valódi tananyaggal: betöltés, keresés, haladás,
 * ismétlés, saját kártyák, valamint a mentés formátuma (azonos az Android SQLite exportjával).
 */
class WebStoreTest {

    private val assets = File("src/main/assets")

    private val content: ContentData by lazy {
        val files = listOf("content" to false, "content_2felev" to true).flatMap { (dir, expansion) ->
            File(assets, dir).listFiles { f -> f.name.endsWith(".json") }.orEmpty().sortedBy { it.name }
                .map { ContentParser.parseFile(it.readText(Charsets.UTF_8), expansion) }
        }
        ContentParser.merge(files)
    }

    private fun newStore(saved: String? = null, today: String = "2026-11-18", sink: (String) -> Unit = {}) =
        MemoryTudastarStore({ content }, { saved }, sink, today = { today }, now = { 1_000L })

    @Test
    fun `a teljes tananyag betoltodik, ugyanannyi kartya, mint az elore legyartott adatbazisban`() {
        val manifest = JSONObject(File(assets, "db/content_manifest.json").readText())
        assertEquals(manifest.getInt("cards"), content.cards.size)
        assertTrue(content.pairs.isNotEmpty())
        assertTrue(content.words.isNotEmpty())
        assertTrue(content.cards.any { it.id.endsWith("_2f") && it.availableFrom != null })
    }

    @Test
    fun `masodik feleves kartyak csak az elerhetoseg napjatol latszanak`() = runBlocking {
        val early = newStore(today = "2000-01-01").also { it.ensureContentLoaded() }
        val late = newStore(today = "2100-01-01").also { it.ensureContentLoaded() }
        assertTrue(early.getCards(null, false).none { it.id.endsWith("_2f") })
        assertEquals(content.cards.size, late.getCards(null, false).size)
    }

    @Test
    fun `ekezetfuggetlen kereses, a cimben talalt elol`() = runBlocking {
        val store = newStore().also { it.ensureContentLoaded() }
        val hits = store.searchCards("matyas", null, false)
        assertTrue(hits.isNotEmpty())
        assertTrue(hits.first().title.contains("Mátyás"))
        assertTrue(store.searchCards("   ", null, false).isEmpty())
        val matek = store.searchCards("szam", Category.MATH_LOGIC, false)
        assertTrue(matek.all { it.category == Category.MATH_LOGIC })
    }

    @Test
    fun `halado adatok mentese es visszaolvasasa`() = runBlocking {
        var saved: String? = null
        val store = newStore { saved = it }.also { it.ensureContentLoaded() }
        val card = store.getCards(Category.MATH_LOGIC, false).first()

        assertTrue(store.toggleBookmark(card.id))
        assertTrue(store.markAsRead(card.id))
        assertFalse(store.markAsRead(card.id))
        store.saveUserNote(card.id, "jegyzet")
        val q = card.quiz.first()
        store.insertQuizResult(QuizKind.EXAM, Category.MATH_LOGIC, null, 10, 8, 5, 60, listOf(card.id to q.id))
        store.addReviewItems(listOf(card.id to q.id), today = 100)
        val customId = store.insertCustomCard(Category.ANIMALS, "Saját", "Szöveg. Még egy.", "Kérdés?", listOf("a", "b"), 1)
        store.approveCustomCard(customId)

        // Újraindítás után (mint a böngésző újratöltése) minden megvan
        val reopened = newStore(saved).also { it.ensureContentLoaded() }
        val again = reopened.getCardById(card.id)!!
        assertTrue(again.isBookmarked && again.isRead)
        assertEquals(2, again.readCount)
        assertEquals("jegyzet", again.userNote)
        assertEquals(listOf(card.id), reopened.getBookmarks().map { it.id })
        assertEquals(1, reopened.countDueReview(100))
        assertEquals(0, reopened.countDueReview(99))
        assertNotNull(reopened.getCardById("own_$customId"))
        val stats = reopened.getLearningStats(5, 5)
        assertEquals(1, stats.cardsRead)
        assertEquals(1, stats.examsTaken)
        assertEquals(5.0, stats.averageExamGrade!!, 0.0)
        assertEquals(card.id, stats.weakTopics.single().cardId)
        assertEquals(listOf(Category.MATH_LOGIC), reopened.getWeakCategories(3))
    }

    @Test
    fun `androidos mentes visszaallithato a bongeszos taroloba`() = runBlocking {
        // Az Android TudastarDatabaseHelper.exportUserTables formája (a NULL mezők hiányoznak)
        val androidExport = """
            {"card_progress":[{"card_id":"mat4_tm01","is_bookmarked":1,"is_read":1,"read_count":3,"read_at":1700000000000}],
             "quiz_results":[{"id":7,"created_at":1700000000000,"kind":"CARD_QUIZ","card_id":"mat4_tm01","total":2,"correct":2,"duration_sec":0}],
             "quiz_mistakes":[],
             "custom_cards":[{"id":3,"category":"ANIMALS","title":"T","text":"x","question":"q","options_json":"[\"a\",\"b\"]","answer":0,"approved":1,"created_at":5}],
             "review_items":[{"question_id":"q1","card_id":"mat4_tm01","box":2,"due_day":20000}]}
        """.trimIndent()
        val store = newStore().also { it.ensureContentLoaded() }
        store.importUserTablesJson(androidExport)
        assertTrue(store.getCardById("mat4_tm01")!!.isBookmarked)
        assertTrue(store.hasCompletedCardQuiz("mat4_tm01"))
        assertEquals("T", store.getCardById("own_3")!!.title)
        assertEquals(1, store.countReviewTotal())
        // Új eredmény azonosítója a meglévők után folytatódik
        assertEquals(8L, store.insertQuizResult(QuizKind.EXAM, null, null, 1, 1, 5, 1, emptyList()))

        // A saját export az org.json-nal is olvasható (Androidon így kerül vissza az SQLite-ba)
        val exported = JSONObject(store.exportUserTablesJson())
        assertEquals(1, exported.getJSONArray("card_progress").length())
        assertEquals("mat4_tm01", exported.getJSONArray("card_progress").getJSONObject(0).getString("card_id"))
    }
}
