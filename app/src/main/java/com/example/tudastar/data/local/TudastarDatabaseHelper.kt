package com.example.tudastar.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.CustomCard
import com.example.tudastar.data.model.LearningStats
import com.example.tudastar.data.model.MemoryPair
import com.example.tudastar.data.model.QuizKind
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.data.model.QuizResultEntry
import com.example.tudastar.data.model.ScrambleWord
import com.example.tudastar.data.model.WeakTopic
import com.example.tudastar.data.local.TudastarStore
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Helyi SQLite adatbázis.
 *
 * Két részből áll:
 *  - TARTALOM (cards, memory_pairs, scramble_words): a JSON assetekből töltődik, és új tartalomverziónál
 *    (a content_manifest.json hash-e alapján) bármikor eldobható és újratölthető.
 *  - FELHASZNÁLÓI ADAT (card_progress, quiz_results, quiz_mistakes): könyvjelzők, olvasottság, jegyzetek,
 *    dolgozateredmények. Ezek tartalomfrissítéskor is megmaradnak.
 *
 * A keresés a search_text oszlopon fut, amely ékezet- és kisbetű-független (lásd SearchText).
 */
class TudastarDatabaseHelper(private val appContext: Context, private val dbName: String) :
    SQLiteOpenHelper(appContext, dbName, null, DATABASE_VERSION), TudastarStore {

    companion object {
        const val DATABASE_VERSION = 5

        private const val TAG = "TudastarDb"

        private const val TABLE_CARDS = "cards"
        private const val TABLE_PAIRS = "memory_pairs"
        private const val TABLE_WORDS = "scramble_words"
        private const val TABLE_PROGRESS = "card_progress"
        private const val TABLE_RESULTS = "quiz_results"
        private const val TABLE_MISTAKES = "quiz_mistakes"
        private const val TABLE_META = "meta"
        private const val TABLE_REVIEW = "review_items"
        private const val TABLE_CUSTOM = "custom_cards"

        /** A saját (gyerek által írt) kártyák azonosító-előtagja a cards táblában. */
        const val CUSTOM_ID_PREFIX = TudastarStore.CUSTOM_ID_PREFIX

        private const val SELECT_CARDS = """
            SELECT c.*,
                   IFNULL(p.is_bookmarked, 0) AS is_bookmarked,
                   IFNULL(p.is_read, 0) AS is_read,
                   IFNULL(p.read_count, 0) AS read_count,
                   p.user_note AS user_note
            FROM $TABLE_CARDS c
            LEFT JOIN $TABLE_PROGRESS p ON p.card_id = c.id
        """

        // A 2. féléves kártyák csak az availableFrom dátumtól látszanak
        private const val AVAILABLE = "(c.available_from IS NULL OR c.available_from <= ?)"

        private val instances = mutableMapOf<String, TudastarDatabaseHelper>()

        /** Profilonként egy adatbázis (a fájlnév: ProfileNames.database). */
        fun getInstance(context: Context, name: String): TudastarDatabaseHelper = synchronized(this) {
            instances.getOrPut(name) { TudastarDatabaseHelper(context.applicationContext, name) }
        }
    }

    override suspend fun ensureContentLoaded(): Boolean = DatabaseInitializer.initializeIfNeeded(appContext, dbName)

    override fun exportUserTablesJson(): String = exportUserTables().toString()

    override fun importUserTablesJson(json: String) = importUserTables(JSONObject(json))

    override fun onCreate(db: SQLiteDatabase) {
        createContentTables(db)
        createUserTables(db)
    }

    private fun createContentTables(db: SQLiteDatabase) {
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
                is_curriculum INTEGER NOT NULL DEFAULT 0,
                available_from TEXT,
                search_title TEXT NOT NULL,
                search_text TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_cards_category ON $TABLE_CARDS(category)")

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
    }

    private fun createUserTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_PROGRESS (
                card_id TEXT PRIMARY KEY,
                is_bookmarked INTEGER NOT NULL DEFAULT 0,
                is_read INTEGER NOT NULL DEFAULT 0,
                read_count INTEGER NOT NULL DEFAULT 0,
                read_at INTEGER,
                user_note TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_RESULTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                created_at INTEGER NOT NULL,
                kind TEXT NOT NULL,
                category TEXT,
                card_id TEXT,
                total INTEGER NOT NULL,
                correct INTEGER NOT NULL,
                grade INTEGER,
                duration_sec INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_MISTAKES (
                result_id INTEGER NOT NULL,
                card_id TEXT NOT NULL,
                question_id TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL("CREATE TABLE IF NOT EXISTS $TABLE_META (key TEXT PRIMARY KEY, value TEXT)")

        // A gyerek által írt saját kártyák (a szülő hagyja jóvá; jóváhagyva a cards táblába is bekerülnek)
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_CUSTOM (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                category TEXT NOT NULL,
                title TEXT NOT NULL,
                text TEXT NOT NULL,
                question TEXT NOT NULL,
                options_json TEXT NOT NULL,
                answer INTEGER NOT NULL,
                approved INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        // Ismétlendő (korábban hibázott) kérdések, Leitner-dobozokkal (lásd ReviewRules)
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_REVIEW (
                question_id TEXT PRIMARY KEY,
                card_id TEXT NOT NULL,
                box INTEGER NOT NULL DEFAULT 1,
                due_day INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 3) {
            // v2 -> v3: a felhasználói adatok kiköltöznek a cards táblából, hogy a tartalom
            // ezentúl adatvesztés nélkül újratölthető legyen.
            createUserTables(db)
            try {
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO $TABLE_PROGRESS (card_id, is_bookmarked, is_read, user_note)
                    SELECT id, IFNULL(is_bookmarked, 0), IFNULL(is_read, 0), user_note FROM $TABLE_CARDS
                    WHERE is_bookmarked = 1 OR is_read = 1 OR user_note IS NOT NULL
                    """.trimIndent()
                )
            } catch (e: Exception) {
                Log.w(TAG, "A régi könyvjelzők átmentése nem sikerült", e)
            }
            db.execSQL("DROP TABLE IF EXISTS cards_fts")
            db.execSQL("DROP TABLE IF EXISTS screen_time")
            dropContentTables(db)
            createContentTables(db)
        }
        if (oldVersion < 4) {
            // v3 -> v4: ismétlési tábla (a createUserTables csak a hiányzó táblákat hozza létre)
            createUserTables(db)
        }
        if (oldVersion < 5) {
            // v4 -> v5: olvasásszám (okos ajánlás) és saját kártyák
            if (!hasColumn(db, TABLE_PROGRESS, "read_count")) {
                db.execSQL("ALTER TABLE $TABLE_PROGRESS ADD COLUMN read_count INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE $TABLE_PROGRESS SET read_count = is_read")
            }
            createUserTables(db)
        }
    }

    private fun hasColumn(db: SQLiteDatabase, table: String, column: String): Boolean {
        db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            while (c.moveToNext()) if (c.getString(c.getColumnIndexOrThrow("name")) == column) return true
        }
        return false
    }

    private fun dropContentTables(db: SQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CARDS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PAIRS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_WORDS")
    }

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // ---------- TARTALOM BETÖLTÉSE ----------

    fun getMeta(key: String): String? {
        readableDatabase.rawQuery("SELECT value FROM $TABLE_META WHERE key = ?", arrayOf(key)).use { c ->
            return if (c.moveToFirst()) c.getString(0) else null
        }
    }

    fun setMeta(key: String, value: String, db: SQLiteDatabase = writableDatabase) {
        val cv = ContentValues().apply {
            put("key", key)
            put("value", value)
        }
        db.insertWithOnConflict(TABLE_META, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    /**
     * Az előre legyártott tartalomadatbázis (assets/db/content.db) átmásolása egy lépésben.
     * Az ATTACH nem futhat tranzakción belül, ezért a csatolás a tranzakció előtt történik.
     */
    fun importContentFrom(dbFilePath: String, contentHash: String) {
        val db = writableDatabase
        // A sémaellenőrzés a csatolás előtt fut, hogy a táblanevek ne lehessenek kétértelműek
        ensureContentSchema(db)
        db.execSQL("ATTACH DATABASE ? AS src", arrayOf(dbFilePath))
        try {
            db.beginTransaction()
            try {
                clearContent(db)
                val cardColumns = "id, category, pack, title, summary, everyday, explanation, example, did_you_know, " +
                    "takeaways_json, read_time, quiz_json, is_curriculum, available_from, search_title, search_text"
                db.execSQL("INSERT INTO main.$TABLE_CARDS ($cardColumns) SELECT $cardColumns FROM src.cards")
                db.execSQL("INSERT INTO main.$TABLE_PAIRS (category, pair_a, pair_b) SELECT category, pair_a, pair_b FROM src.memory_pairs")
                db.execSQL("INSERT INTO main.$TABLE_WORDS (category, word, hint, lang) SELECT category, word, hint, lang FROM src.scramble_words")
                syncCustomCards(db)
                setMeta("content_hash", contentHash, db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        } finally {
            db.execSQL("DETACH DATABASE src")
        }
    }

    fun countCards(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_CARDS", null).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    /**
     * Önjavítás: ha a tartalomtáblák szerkezete elavult vagy sérült (pl. félbeszakadt frissítés után),
     * újralétrehozza őket. A felhasználói táblákhoz (haladás, eredmények, ismétlés) nem nyúl.
     */
    fun ensureContentSchema(db: SQLiteDatabase) {
        val columns = mutableSetOf<String>()
        db.rawQuery("PRAGMA main.table_info($TABLE_CARDS)", null).use { c ->
            while (c.moveToNext()) columns += c.getString(c.getColumnIndexOrThrow("name"))
        }
        val required = setOf("id", "quiz_json", "is_curriculum", "available_from", "search_title", "search_text")
        if (!columns.containsAll(required)) {
            Log.w(TAG, "A tartalomtáblák szerkezete elavult vagy sérült, újralétrehozás (hiányzik: ${required - columns})")
            db.execSQL("DROP TABLE IF EXISTS main.cards_fts")
            db.execSQL("DROP TABLE IF EXISTS main.screen_time")
            dropContentTables(db)
            createContentTables(db)
        }
        createUserTables(db)
    }

    /** A tartalomtáblák ürítése új tartalomverzió betöltése előtt. A felhasználói adatok megmaradnak. */
    fun clearContent(db: SQLiteDatabase) {
        db.delete(TABLE_CARDS, null, null)
        db.delete(TABLE_PAIRS, null, null)
        db.delete(TABLE_WORDS, null, null)
    }

    fun insertCardBatch(cards: List<Card>, db: SQLiteDatabase) {
        for (card in cards) {
            val quizArray = JSONArray()
            for (q in card.quiz) {
                quizArray.put(
                    JSONObject().apply {
                        put("id", q.id)
                        put("question", q.question)
                        put("options", JSONArray(q.options))
                        put("answer", q.answer)
                        put("explanation", q.explanation)
                    }
                )
            }
            val searchSource = listOf(
                card.title, card.summary, card.explanation, card.didYouKnow, card.example,
                card.takeaways.joinToString(" "), card.category.huName
            ).joinToString(" ")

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
                put("quiz_json", quizArray.toString())
                put("is_curriculum", if (card.isCurriculum) 1 else 0)
                put("available_from", card.availableFrom)
                put("search_title", SearchText.normalize(card.title))
                put("search_text", SearchText.normalize(searchSource))
            }
            db.insertWithOnConflict(TABLE_CARDS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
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

    // ---------- KÁRTYÁK LEKÉRDEZÉSE ----------

    /**
     * Ékezetfüggetlen keresés: minden beírt szónak szerepelnie kell a kártyában.
     * A címben talált kártyák kerülnek előre.
     */
    override fun searchCards(query: String, categoryFilter: Category?, curriculumOnly: Boolean): List<Card> {
        val terms = SearchText.terms(query)
        if (terms.isEmpty()) return emptyList()

        val where = mutableListOf(AVAILABLE)
        val args = mutableListOf(today())
        for (term in terms) {
            where += "c.search_text LIKE ? ESCAPE '\\'"
            args += "%${escapeLike(term)}%"
        }
        if (categoryFilter != null) {
            where += "c.category = ?"
            args += categoryFilter.name
        }
        if (curriculumOnly) where += "c.is_curriculum = 1"

        val firstTerm = "%${escapeLike(terms.first())}%"
        val sql = "$SELECT_CARDS WHERE ${where.joinToString(" AND ")} " +
            "ORDER BY CASE WHEN c.search_title LIKE ? ESCAPE '\\' THEN 0 ELSE 1 END, c.title LIMIT 100"
        return queryCards(sql, (args + firstTerm).toTypedArray())
    }

    private fun escapeLike(term: String): String =
        term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

    /** Kártyák kategória szerint (null = minden kategória), csak a már elérhetők. */
    override fun getCards(category: Category?, curriculumOnly: Boolean): List<Card> {
        val where = mutableListOf(AVAILABLE)
        val args = mutableListOf(today())
        if (category != null) {
            where += "c.category = ?"
            args += category.name
        }
        if (curriculumOnly) where += "c.is_curriculum = 1"
        val sql = "$SELECT_CARDS WHERE ${where.joinToString(" AND ")} ORDER BY c.category ASC, c.pack ASC, c.id ASC"
        return queryCards(sql, args.toTypedArray())
    }

    override fun getCardById(id: String): Card? =
        queryCards("$SELECT_CARDS WHERE c.id = ?", arrayOf(id)).firstOrNull()

    override fun getBookmarks(): List<Card> =
        queryCards("$SELECT_CARDS WHERE p.is_bookmarked = 1 ORDER BY c.title ASC", null)

    private fun queryCards(sql: String, args: Array<String>?): List<Card> {
        val list = mutableListOf<Card>()
        readableDatabase.rawQuery(sql, args).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursorToCard(cursor))
            }
        }
        return list
    }

    // ---------- FELHASZNÁLÓI HALADÁS ----------

    // Az UPSERT (ON CONFLICT DO UPDATE) csak SQLite 3.24-től (Android 11) van, a minSdk 26 miatt
    // előbb létrehozzuk az üres sort, utána frissítünk.
    private fun ensureProgressRow(db: SQLiteDatabase, cardId: String) {
        db.execSQL("INSERT OR IGNORE INTO $TABLE_PROGRESS (card_id) VALUES (?)", arrayOf(cardId))
    }

    override fun toggleBookmark(cardId: String): Boolean {
        val db = writableDatabase
        ensureProgressRow(db, cardId)
        db.execSQL("UPDATE $TABLE_PROGRESS SET is_bookmarked = 1 - is_bookmarked WHERE card_id = ?", arrayOf(cardId))
        db.rawQuery("SELECT is_bookmarked FROM $TABLE_PROGRESS WHERE card_id = ?", arrayOf(cardId)).use { c ->
            return c.moveToFirst() && c.getInt(0) == 1
        }
    }

    /** Olvasottnak jelöli a kártyát és növeli az olvasásszámot. Igazat ad vissza, ha most olvasta el először. */
    override fun markAsRead(cardId: String): Boolean {
        val db = writableDatabase
        ensureProgressRow(db, cardId)
        val cv = ContentValues().apply {
            put("is_read", 1)
            put("read_at", System.currentTimeMillis())
        }
        val first = db.update(TABLE_PROGRESS, cv, "card_id = ? AND is_read = 0", arrayOf(cardId)) > 0
        db.execSQL("UPDATE $TABLE_PROGRESS SET read_count = read_count + 1 WHERE card_id = ?", arrayOf(cardId))
        return first
    }

    /** Témák, amelyekben a legtöbbet hibázott (az okos ajánláshoz). */
    override fun getWeakCategories(limit: Int): List<Category> {
        val list = mutableListOf<Category>()
        readableDatabase.rawQuery(
            """
            SELECT c.category, COUNT(*) AS n FROM $TABLE_MISTAKES m JOIN $TABLE_CARDS c ON c.id = m.card_id
            GROUP BY c.category ORDER BY n DESC LIMIT $limit
            """.trimIndent(), null
        ).use { c -> while (c.moveToNext()) list += Category.fromString(c.getString(0)) }
        return list
    }

    override fun saveUserNote(cardId: String, note: String) {
        val db = writableDatabase
        ensureProgressRow(db, cardId)
        val cv = ContentValues().apply { put("user_note", note.ifBlank { null }) }
        db.update(TABLE_PROGRESS, cv, "card_id = ?", arrayOf(cardId))
    }

    override fun getMemoryPairs(category: Category?): List<MemoryPair> {
        val list = mutableListOf<MemoryPair>()
        val cursor = if (category != null) {
            readableDatabase.rawQuery("SELECT pair_a, pair_b FROM $TABLE_PAIRS WHERE category = ?", arrayOf(category.name))
        } else {
            readableDatabase.rawQuery("SELECT pair_a, pair_b FROM $TABLE_PAIRS", null)
        }
        cursor.use {
            while (it.moveToNext()) {
                list.add(MemoryPair(it.getString(0), it.getString(1)))
            }
        }
        return list
    }

    override fun getScrambleWords(category: Category?): List<ScrambleWord> {
        val list = mutableListOf<ScrambleWord>()
        val cursor = if (category != null) {
            readableDatabase.rawQuery("SELECT word, hint, lang FROM $TABLE_WORDS WHERE category = ?", arrayOf(category.name))
        } else {
            readableDatabase.rawQuery("SELECT word, hint, lang FROM $TABLE_WORDS", null)
        }
        cursor.use {
            while (it.moveToNext()) {
                list.add(ScrambleWord(it.getString(0), it.getString(1), it.getString(2)))
            }
        }
        return list
    }

    // ---------- KVÍZ- ÉS DOLGOZATEREDMÉNYEK ----------

    /** Elmenti egy kvíz vagy próbadolgozat eredményét a hibázott kérdésekkel együtt. */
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
        val db = writableDatabase
        db.beginTransaction()
        try {
            val cv = ContentValues().apply {
                put("created_at", System.currentTimeMillis())
                put("kind", kind.name)
                put("category", category?.name)
                put("card_id", cardId)
                put("total", total)
                put("correct", correct)
                put("grade", grade)
                put("duration_sec", durationSec)
            }
            val resultId = db.insert(TABLE_RESULTS, null, cv)
            for ((mistakeCardId, questionId) in mistakes) {
                val mcv = ContentValues().apply {
                    put("result_id", resultId)
                    put("card_id", mistakeCardId)
                    put("question_id", questionId)
                }
                db.insert(TABLE_MISTAKES, null, mcv)
            }
            db.setTransactionSuccessful()
            return resultId
        } finally {
            db.endTransaction()
        }
    }

    // ---------- SAJÁT KÁRTYÁK ----------

    override fun insertCustomCard(category: Category, title: String, text: String, question: String, options: List<String>, answer: Int): Long {
        val cv = ContentValues().apply {
            put("category", category.name)
            put("title", title)
            put("text", text)
            put("question", question)
            put("options_json", JSONArray(options).toString())
            put("answer", answer)
            put("approved", 0)
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insert(TABLE_CUSTOM, null, cv)
    }

    override fun getCustomCards(): List<CustomCard> {
        val list = mutableListOf<CustomCard>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_CUSTOM ORDER BY created_at DESC", null).use { c ->
            while (c.moveToNext()) {
                val opts = JSONArray(c.getString(c.getColumnIndexOrThrow("options_json")))
                list += CustomCard(
                    id = c.getLong(c.getColumnIndexOrThrow("id")),
                    category = Category.fromString(c.getString(c.getColumnIndexOrThrow("category"))),
                    title = c.getString(c.getColumnIndexOrThrow("title")),
                    text = c.getString(c.getColumnIndexOrThrow("text")),
                    question = c.getString(c.getColumnIndexOrThrow("question")),
                    options = (0 until opts.length()).map { opts.getString(it) },
                    answer = c.getInt(c.getColumnIndexOrThrow("answer")),
                    approved = c.getInt(c.getColumnIndexOrThrow("approved")) == 1,
                    createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                )
            }
        }
        return list
    }

    /** Jóváhagyás: a kártya bekerül a tananyagba (cards tábla). */
    override fun approveCustomCard(id: Long) {
        val db = writableDatabase
        db.execSQL("UPDATE $TABLE_CUSTOM SET approved = 1 WHERE id = ?", arrayOf(id))
        getCustomCards().firstOrNull { it.id == id }?.let { insertCardBatch(listOf(it.toCard()), db) }
    }

    override fun deleteCustomCard(id: Long) {
        val db = writableDatabase
        db.delete(TABLE_CUSTOM, "id = ?", arrayOf(id.toString()))
        db.delete(TABLE_CARDS, "id = ?", arrayOf("$CUSTOM_ID_PREFIX$id"))
    }

    override fun getReadCategories(): List<Category> {
        val list = mutableListOf<Category>()
        readableDatabase.rawQuery(
            "SELECT DISTINCT c.category FROM $TABLE_CARDS c JOIN $TABLE_PROGRESS p ON p.card_id = c.id WHERE p.is_read = 1", null
        ).use { c -> while (c.moveToNext()) list += Category.fromString(c.getString(0)) }
        return list
    }

    // ---------- MENTÉS / VISSZAÁLLÍTÁS ----------

    private val userTables get() = listOf(TABLE_PROGRESS, TABLE_RESULTS, TABLE_MISTAKES, TABLE_CUSTOM, TABLE_REVIEW)

    /** A felhasználói táblák (haladás, eredmények, saját kártyák, ismétlés) JSON-ként; a tananyag nem kell bele. */
    fun exportUserTables(): JSONObject {
        val out = JSONObject()
        userTables.forEach { table ->
            val rows = JSONArray()
            readableDatabase.rawQuery("SELECT * FROM $table", null).use { c ->
                while (c.moveToNext()) {
                    val row = JSONObject()
                    for (i in 0 until c.columnCount) {
                        when (c.getType(i)) {
                            Cursor.FIELD_TYPE_INTEGER -> row.put(c.getColumnName(i), c.getLong(i))
                            Cursor.FIELD_TYPE_FLOAT -> row.put(c.getColumnName(i), c.getDouble(i))
                            Cursor.FIELD_TYPE_STRING -> row.put(c.getColumnName(i), c.getString(i))
                            else -> {}
                        }
                    }
                    rows.put(row)
                }
            }
            out.put(table, rows)
        }
        return out
    }

    /** Visszaállítás: a felhasználói táblák tartalma lecserélődik a mentésre. */
    fun importUserTables(data: JSONObject) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            userTables.forEach { table ->
                db.delete(table, null, null)
                val rows = data.optJSONArray(table) ?: return@forEach
                val columns = db.rawQuery("SELECT * FROM $table LIMIT 0", null).use { it.columnNames.toSet() }
                for (r in 0 until rows.length()) {
                    val row = rows.getJSONObject(r)
                    val cv = ContentValues()
                    row.keys().forEach { key ->
                        if (key !in columns) return@forEach
                        when (val v = row.get(key)) {
                            is Int -> cv.put(key, v.toLong())
                            is Long -> cv.put(key, v)
                            is Double -> cv.put(key, v)
                            is Boolean -> cv.put(key, if (v) 1 else 0)
                            else -> cv.put(key, v.toString())
                        }
                    }
                    db.insert(table, null, cv)
                }
            }
            db.delete(TABLE_CARDS, "id LIKE ?", arrayOf("$CUSTOM_ID_PREFIX%"))
            syncCustomCards(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Tartalom-újratöltés után a jóváhagyott saját kártyák visszakerülnek a tananyagba. */
    fun syncCustomCards(db: SQLiteDatabase) {
        val approved = getCustomCards().filter { it.approved }.map { it.toCard() }
        if (approved.isNotEmpty()) insertCardBatch(approved, db)
    }

    // ---------- ISMÉTLÉS (LEITNER) ----------

    /** Hibázott kérdések felvétele (vagy visszaállítása) az 1. dobozba, azonnal ismételhetően. */
    override fun addReviewItems(items: List<Pair<String, String>>, today: Long) {
        if (items.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            for ((cardId, questionId) in items) {
                val cv = ContentValues().apply {
                    put("question_id", questionId)
                    put("card_id", cardId)
                    put("box", 1)
                    put("due_day", today)
                }
                db.insertWithOnConflict(TABLE_REVIEW, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Esedékes ismétlések: (kártya-azonosító, kérdés-azonosító, doboz). */
    override fun getDueReviewItems(today: Long, limit: Int): List<Triple<String, String, Int>> {
        val list = mutableListOf<Triple<String, String, Int>>()
        readableDatabase.rawQuery(
            "SELECT card_id, question_id, box FROM $TABLE_REVIEW WHERE due_day <= ? ORDER BY due_day ASC, box ASC LIMIT $limit",
            arrayOf(today.toString())
        ).use { c ->
            while (c.moveToNext()) list += Triple(c.getString(0), c.getString(1), c.getInt(2))
        }
        return list
    }

    override fun countDueReview(today: Long): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_REVIEW WHERE due_day <= ?", arrayOf(today.toString()))
            .use { if (it.moveToFirst()) it.getInt(0) else 0 }

    override fun countReviewTotal(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_REVIEW", null)
            .use { if (it.moveToFirst()) it.getInt(0) else 0 }

    override fun rescheduleReview(questionId: String, box: Int, dueDay: Long) {
        val cv = ContentValues().apply {
            put("box", box)
            put("due_day", dueDay)
        }
        writableDatabase.update(TABLE_REVIEW, cv, "question_id = ?", arrayOf(questionId))
    }

    override fun removeReview(questionId: String) {
        writableDatabase.delete(TABLE_REVIEW, "question_id = ?", arrayOf(questionId))
    }

    override fun hasCompletedCardQuiz(cardId: String): Boolean {
        readableDatabase.rawQuery(
            "SELECT 1 FROM $TABLE_RESULTS WHERE kind = ? AND card_id = ? LIMIT 1",
            arrayOf(QuizKind.CARD_QUIZ.name, cardId)
        ).use { return it.moveToFirst() }
    }

    override fun getLearningStats(recentLimit: Int, weakLimit: Int): LearningStats {
        val db = readableDatabase
        val today = today()

        fun count(sql: String, args: Array<String>? = null): Int =
            db.rawQuery(sql, args).use { if (it.moveToFirst()) it.getInt(0) else 0 }

        val totalCards = count("SELECT COUNT(*) FROM $TABLE_CARDS c WHERE $AVAILABLE", arrayOf(today))
        val curriculumTotal = count("SELECT COUNT(*) FROM $TABLE_CARDS c WHERE $AVAILABLE AND c.is_curriculum = 1", arrayOf(today))
        val cardsRead = count(
            "SELECT COUNT(*) FROM $TABLE_PROGRESS p JOIN $TABLE_CARDS c ON c.id = p.card_id WHERE p.is_read = 1"
        )
        val curriculumRead = count(
            "SELECT COUNT(*) FROM $TABLE_PROGRESS p JOIN $TABLE_CARDS c ON c.id = p.card_id WHERE p.is_read = 1 AND c.is_curriculum = 1"
        )
        val exams = count("SELECT COUNT(*) FROM $TABLE_RESULTS WHERE kind = ?", arrayOf(QuizKind.EXAM.name))
        val cardQuizzes = count("SELECT COUNT(*) FROM $TABLE_RESULTS WHERE kind = ?", arrayOf(QuizKind.CARD_QUIZ.name))

        val avgGrade = db.rawQuery(
            "SELECT AVG(grade) FROM $TABLE_RESULTS WHERE kind = ? AND grade IS NOT NULL",
            arrayOf(QuizKind.EXAM.name)
        ).use { if (it.moveToFirst() && !it.isNull(0)) it.getDouble(0) else null }

        val recent = mutableListOf<QuizResultEntry>()
        db.rawQuery(
            "SELECT * FROM $TABLE_RESULTS WHERE kind = ? ORDER BY created_at DESC LIMIT $recentLimit",
            arrayOf(QuizKind.EXAM.name)
        ).use { c ->
            while (c.moveToNext()) {
                recent += QuizResultEntry(
                    id = c.getLong(c.getColumnIndexOrThrow("id")),
                    createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
                    kind = QuizKind.valueOf(c.getString(c.getColumnIndexOrThrow("kind"))),
                    category = c.getString(c.getColumnIndexOrThrow("category"))?.let { Category.fromString(it) },
                    cardId = c.getString(c.getColumnIndexOrThrow("card_id")),
                    total = c.getInt(c.getColumnIndexOrThrow("total")),
                    correct = c.getInt(c.getColumnIndexOrThrow("correct")),
                    grade = c.getColumnIndexOrThrow("grade").let { i -> if (c.isNull(i)) null else c.getInt(i) },
                    durationSec = c.getInt(c.getColumnIndexOrThrow("duration_sec"))
                )
            }
        }

        val weak = mutableListOf<WeakTopic>()
        db.rawQuery(
            """
            SELECT m.card_id, c.title, c.category, COUNT(*) AS n
            FROM $TABLE_MISTAKES m JOIN $TABLE_CARDS c ON c.id = m.card_id
            GROUP BY m.card_id ORDER BY n DESC, c.title ASC LIMIT $weakLimit
            """.trimIndent(),
            null
        ).use { c ->
            while (c.moveToNext()) {
                weak += WeakTopic(
                    cardId = c.getString(0),
                    title = c.getString(1),
                    category = Category.fromString(c.getString(2)),
                    mistakes = c.getInt(3)
                )
            }
        }

        return LearningStats(
            cardsRead = cardsRead,
            totalCards = totalCards,
            curriculumCardsRead = curriculumRead,
            curriculumCardsTotal = curriculumTotal,
            examsTaken = exams,
            cardQuizzesTaken = cardQuizzes,
            averageExamGrade = avgGrade,
            recentExams = recent,
            weakTopics = weak
        )
    }

    private fun cursorToCard(cursor: Cursor): Card {
        val id = cursor.getString(cursor.getColumnIndexOrThrow("id"))
        val takeawaysJson = cursor.getString(cursor.getColumnIndexOrThrow("takeaways_json"))
        val quizJson = cursor.getString(cursor.getColumnIndexOrThrow("quiz_json"))
        val availableIdx = cursor.getColumnIndexOrThrow("available_from")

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
            category = Category.fromString(cursor.getString(cursor.getColumnIndexOrThrow("category"))),
            pack = cursor.getInt(cursor.getColumnIndexOrThrow("pack")),
            title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
            summary = cursor.getString(cursor.getColumnIndexOrThrow("summary")),
            everyday = cursor.getString(cursor.getColumnIndexOrThrow("everyday")),
            explanation = cursor.getString(cursor.getColumnIndexOrThrow("explanation")),
            example = cursor.getString(cursor.getColumnIndexOrThrow("example")),
            didYouKnow = cursor.getString(cursor.getColumnIndexOrThrow("did_you_know")),
            takeaways = takeaways,
            readTime = cursor.getInt(cursor.getColumnIndexOrThrow("read_time")),
            quiz = quiz,
            isCurriculum = cursor.getInt(cursor.getColumnIndexOrThrow("is_curriculum")) == 1,
            availableFrom = if (cursor.isNull(availableIdx)) null else cursor.getString(availableIdx),
            isBookmarked = cursor.getInt(cursor.getColumnIndexOrThrow("is_bookmarked")) == 1,
            readCount = cursor.getInt(cursor.getColumnIndexOrThrow("read_count")),
            isRead = cursor.getInt(cursor.getColumnIndexOrThrow("is_read")) == 1,
            userNote = cursor.getString(cursor.getColumnIndexOrThrow("user_note"))
        )
    }
}
