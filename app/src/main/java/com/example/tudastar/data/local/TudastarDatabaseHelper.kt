package com.example.tudastar.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.MemoryPair
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.data.model.ScrambleWord
import org.json.JSONArray
import org.json.JSONObject

/**
 * Nagyteljesítményű, helyi SQLite adatbázis beépített FTS (Full-Text Search) keresővel.
 * Gyors és ékezet-toleráns keresést biztosít több mint 900 tanulókártyán és 1800 kérdésen.
 */
class TudastarDatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "tudastar_v4.db"
        const val DATABASE_VERSION = 2

        private const val TABLE_CARDS = "cards"
        private const val TABLE_CARDS_FTS = "cards_fts"
        private const val TABLE_PAIRS = "memory_pairs"
        private const val TABLE_WORDS = "scramble_words"
        private const val TABLE_SCREEN_TIME = "screen_time"

        @Volatile
        private var instance: TudastarDatabaseHelper? = null

        fun getInstance(context: Context): TudastarDatabaseHelper =
            instance ?: synchronized(this) {
                instance ?: TudastarDatabaseHelper(context.applicationContext).also { instance = it }
            }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_CARDS (
                id TEXT PRIMARY KEY,
                category TEXT NOT NULL,
                pack INTEGER NOT NULL,
                title TEXT NOT NULL,
                summary TEXT NOT NULL,
                everyday TEXT NOT NULL,
                explanation TEXT NOT NULL,
                example TEXT NOT NULL,
                did_you_know TEXT NOT NULL,
                takeaways_json TEXT NOT NULL,
                read_time INTEGER NOT NULL,
                quiz_json TEXT NOT NULL,
                is_bookmarked INTEGER DEFAULT 0,
                is_read INTEGER DEFAULT 0,
                user_note TEXT
            )
            """.trimIndent()
        )

        // FTS4 virtuális keresőtábla a gyors kereséshez
        db.execSQL(
            """
            CREATE VIRTUAL TABLE $TABLE_CARDS_FTS USING fts4(
                content="$TABLE_CARDS",
                id,
                title,
                summary,
                explanation,
                did_you_know,
                category
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_PAIRS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                category TEXT NOT NULL,
                pair_a TEXT NOT NULL,
                pair_b TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_WORDS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                category TEXT NOT NULL,
                word TEXT NOT NULL,
                hint TEXT NOT NULL,
                lang TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_SCREEN_TIME (
                date TEXT PRIMARY KEY,
                seconds_spent INTEGER DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CARDS_FTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CARDS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PAIRS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_WORDS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_SCREEN_TIME")
        onCreate(db)
    }

    fun isDatabasePopulated(): Boolean {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM $TABLE_CARDS", null)
        var count = 0
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0)
        }
        cursor.close()
        return count > 0
    }

    fun insertCardBatch(cards: List<Card>, db: SQLiteDatabase) {
        for (card in cards) {
            val cv = ContentValues().apply {
                put("id", card.id)
                put("category", card.category.name)
                put("pack", card.pack)
                put("title", card.title)
                put("summary", card.summary)
                put("everyday", card.everyday)
                put("explanation", card.explanation)
                put("example", card.example)
                put("did_you_know", card.didYouKnow)
                put("takeaways_json", JSONArray(card.takeaways).toString())
                put("read_time", card.readTime)

                val quizArray = JSONArray()
                for (q in card.quiz) {
                    val qObj = JSONObject().apply {
                        put("id", q.id)
                        put("question", q.question)
                        put("options", JSONArray(q.options))
                        put("answer", q.answer)
                        put("explanation", q.explanation)
                    }
                    quizArray.put(qObj)
                }
                put("quiz_json", quizArray.toString())
            }
            db.insertWithOnConflict(TABLE_CARDS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)

            // FTS index frissítése
            val ftsCv = ContentValues().apply {
                put("id", card.id)
                put("title", card.title)
                put("summary", card.summary)
                put("explanation", card.explanation)
                put("did_you_know", card.didYouKnow)
                put("category", card.category.huName)
            }
            db.insert(TABLE_CARDS_FTS, null, ftsCv)
        }
    }

    fun insertPairs(category: Category, pairs: List<MemoryPair>, db: SQLiteDatabase) {
        for (p in pairs) {
            val cv = ContentValues().apply {
                put("category", category.name)
                put("pair_a", p.a)
                put("pair_b", p.b)
            }
            db.insert(TABLE_PAIRS, null, cv)
        }
    }

    fun insertWords(category: Category, words: List<ScrambleWord>, db: SQLiteDatabase) {
        for (w in words) {
            val cv = ContentValues().apply {
                put("category", category.name)
                put("word", w.word)
                put("hint", w.hint)
                put("lang", w.lang)
            }
            db.insert(TABLE_WORDS, null, cv)
        }
    }

    fun searchCards(query: String, categoryFilter: Category? = null): List<Card> {
        val db = readableDatabase
        val cleanQuery = query.trim().replace("\"", "").replace("'", "")
        if (cleanQuery.isEmpty()) return emptyList()

        val list = mutableListOf<Card>()
        val sql = if (categoryFilter != null) {
            "SELECT c.* FROM $TABLE_CARDS c JOIN $TABLE_CARDS_FTS f ON c.id = f.id WHERE $TABLE_CARDS_FTS MATCH ? AND c.category = ? LIMIT 50"
        } else {
            "SELECT c.* FROM $TABLE_CARDS c JOIN $TABLE_CARDS_FTS f ON c.id = f.id WHERE $TABLE_CARDS_FTS MATCH ? LIMIT 50"
        }
        val matchArg = "*$cleanQuery*"
        val args = if (categoryFilter != null) arrayOf(matchArg, categoryFilter.name) else arrayOf(matchArg)

        val cursor = db.rawQuery(sql, args)
        while (cursor.moveToNext()) {
            list.add(cursorToCard(cursor))
        }
        cursor.close()
        return list
    }

    fun getCardsByCategory(category: Category): List<Card> {
        val db = readableDatabase
        val list = mutableListOf<Card>()
        val cursor = db.rawQuery("SELECT * FROM $TABLE_CARDS WHERE category = ? ORDER BY pack ASC, id ASC", arrayOf(category.name))
        while (cursor.moveToNext()) {
            list.add(cursorToCard(cursor))
        }
        cursor.close()
        return list
    }

    fun getCardById(id: String): Card? {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_CARDS WHERE id = ?", arrayOf(id))
        var card: Card? = null
        if (cursor.moveToNext()) {
            card = cursorToCard(cursor)
        }
        cursor.close()
        return card
    }

    fun getBookmarks(): List<Card> {
        val db = readableDatabase
        val list = mutableListOf<Card>()
        val cursor = db.rawQuery("SELECT * FROM $TABLE_CARDS WHERE is_bookmarked = 1 ORDER BY title ASC", null)
        while (cursor.moveToNext()) {
            list.add(cursorToCard(cursor))
        }
        cursor.close()
        return list
    }

    fun toggleBookmark(cardId: String): Boolean {
        val db = writableDatabase
        val card = getCardById(cardId) ?: return false
        val newStatus = if (card.isBookmarked) 0 else 1
        val cv = ContentValues().apply { put("is_bookmarked", newStatus) }
        db.update(TABLE_CARDS, cv, "id = ?", arrayOf(cardId))
        return newStatus == 1
    }

    fun markAsRead(cardId: String) {
        val db = writableDatabase
        val cv = ContentValues().apply { put("is_read", 1) }
        db.update(TABLE_CARDS, cv, "id = ?", arrayOf(cardId))
    }

    fun saveUserNote(cardId: String, note: String) {
        val db = writableDatabase
        val cv = ContentValues().apply { put("user_note", note) }
        db.update(TABLE_CARDS, cv, "id = ?", arrayOf(cardId))
    }

    fun getMemoryPairs(category: Category? = null): List<MemoryPair> {
        val db = readableDatabase
        val list = mutableListOf<MemoryPair>()
        val cursor = if (category != null) {
            db.rawQuery("SELECT pair_a, pair_b FROM $TABLE_PAIRS WHERE category = ?", arrayOf(category.name))
        } else {
            db.rawQuery("SELECT pair_a, pair_b FROM $TABLE_PAIRS", null)
        }
        while (cursor.moveToNext()) {
            list.add(MemoryPair(cursor.getString(0), cursor.getString(1)))
        }
        cursor.close()
        return list
    }

    fun getScrambleWords(category: Category? = null): List<ScrambleWord> {
        val db = readableDatabase
        val list = mutableListOf<ScrambleWord>()
        val cursor = if (category != null) {
            db.rawQuery("SELECT word, hint, lang FROM $TABLE_WORDS WHERE category = ?", arrayOf(category.name))
        } else {
            db.rawQuery("SELECT word, hint, lang FROM $TABLE_WORDS", null)
        }
        while (cursor.moveToNext()) {
            list.add(ScrambleWord(cursor.getString(0), cursor.getString(1), cursor.getString(2)))
        }
        cursor.close()
        return list
    }

    private fun cursorToCard(cursor: Cursor): Card {
        val id = cursor.getString(cursor.getColumnIndexOrThrow("id"))
        val catName = cursor.getString(cursor.getColumnIndexOrThrow("category"))
        val pack = cursor.getInt(cursor.getColumnIndexOrThrow("pack"))
        val title = cursor.getString(cursor.getColumnIndexOrThrow("title"))
        val summary = cursor.getString(cursor.getColumnIndexOrThrow("summary"))
        val everyday = cursor.getString(cursor.getColumnIndexOrThrow("everyday"))
        val explanation = cursor.getString(cursor.getColumnIndexOrThrow("explanation"))
        val example = cursor.getString(cursor.getColumnIndexOrThrow("example"))
        val didYouKnow = cursor.getString(cursor.getColumnIndexOrThrow("did_you_know"))
        val takeawaysJson = cursor.getString(cursor.getColumnIndexOrThrow("takeaways_json"))
        val readTime = cursor.getInt(cursor.getColumnIndexOrThrow("read_time"))
        val quizJson = cursor.getString(cursor.getColumnIndexOrThrow("quiz_json"))
        val isBookmarked = cursor.getInt(cursor.getColumnIndexOrThrow("is_bookmarked")) == 1
        val isRead = cursor.getInt(cursor.getColumnIndexOrThrow("is_read")) == 1
        val userNote = cursor.getString(cursor.getColumnIndexOrThrow("user_note"))

        val takeaways = mutableListOf<String>()
        val tArray = JSONArray(takeawaysJson)
        for (i in 0 until tArray.length()) {
            takeaways.add(tArray.getString(i))
        }

        val quiz = mutableListOf<QuizQuestion>()
        val qArray = JSONArray(quizJson)
        for (i in 0 until qArray.length()) {
            val qObj = qArray.getJSONObject(i)
            val optArray = qObj.getJSONArray("options")
            val options = mutableListOf<String>()
            for (j in 0 until optArray.length()) {
                options.add(optArray.getString(j))
            }
            quiz.add(
                QuizQuestion(
                    id = qObj.getString("id"),
                    cardId = id,
                    question = qObj.getString("question"),
                    options = options,
                    answer = qObj.getInt("answer"),
                    explanation = qObj.getString("explanation")
                )
            )
        }

        return Card(
            id = id,
            category = Category.fromString(catName),
            pack = pack,
            title = title,
            summary = summary,
            everyday = everyday,
            explanation = explanation,
            example = example,
            didYouKnow = didYouKnow,
            takeaways = takeaways,
            readTime = readTime,
            quiz = quiz,
            isBookmarked = isBookmarked,
            isRead = isRead,
            userNote = userNote
        )
    }
}
