package com.example.tudastar.data.local

import android.content.Context
import android.util.Log
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.MemoryPair
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.data.model.ScrambleWord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * A JSON tananyagfájlok betöltése az adatbázisba.
 *
 * Ha a JSON-tartalom változik (javítás, új kártyák), növeld a CONTENT_VERSION értékét:
 * a következő indításkor a tartalom újratöltődik, a könyvjelzők, jegyzetek és eredmények megmaradnak.
 */
object DatabaseInitializer {

    private const val TAG = "DatabaseInitializer"

    /** A beépített tananyag verziója. Növeld minden JSON-módosítás után! */
    const val CONTENT_VERSION = 2

    private val mutex = Mutex()

    suspend fun initializeIfNeeded(context: Context): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val helper = TudastarDatabaseHelper.getInstance(context)
            if (helper.getContentVersion() == CONTENT_VERSION && helper.countCards() > 0) {
                Log.d(TAG, "A tananyag naprakész (v$CONTENT_VERSION).")
                return@withLock false
            }

            Log.d(TAG, "Tananyag betöltése JSON assetekből (v$CONTENT_VERSION)...")
            val startedAt = System.currentTimeMillis()
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                helper.clearContent(db)
                val assetManager = context.assets

                // 1. Alap tananyag (assets/content)
                for (fileName in assetManager.list("content").orEmpty().sorted()) {
                    if (fileName.endsWith(".json")) {
                        parseAndInsertFile(context, "content/$fileName", helper, db)
                    }
                }

                // 2. 2. féléves tananyag (assets/content_2felev), az availableFrom dátumtól látszik
                for (fileName in assetManager.list("content_2felev").orEmpty().sorted()) {
                    if (fileName.endsWith(".json")) {
                        parseAndInsertFile(context, "content_2felev/$fileName", helper, db, isExpansion = true)
                    }
                }

                helper.setContentVersion(CONTENT_VERSION, db)
                db.setTransactionSuccessful()
                Log.d(TAG, "A tananyag betöltése sikeresen befejeződött (${System.currentTimeMillis() - startedAt} ms).")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Hiba a tananyag betöltése során", e)
                false
            } finally {
                db.endTransaction()
            }
        }
    }

    private fun parseAndInsertFile(
        context: Context,
        assetPath: String,
        helper: TudastarDatabaseHelper,
        db: android.database.sqlite.SQLiteDatabase,
        isExpansion: Boolean = false
    ) {
        val jsonString = context.assets.open(assetPath).use { inputStream ->
            BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).readText()
        }

        val root = JSONObject(jsonString)
        val category = Category.fromString(root.optString("category", "ANIMALS"))
        val fileCurriculum = root.optBoolean("curriculum", false)
        val availableFrom = root.optString("availableFrom", "").ifBlank { null }

        val cardsList = mutableListOf<Card>()
        val cardsArray = root.optJSONArray("cards")
        if (cardsArray != null) {
            for (i in 0 until cardsArray.length()) {
                val cObj = cardsArray.getJSONObject(i)
                val id = if (isExpansion) "${cObj.optString("id")}_2f" else cObj.optString("id")

                val takeaways = mutableListOf<String>()
                val tArr = cObj.optJSONArray("takeaways")
                if (tArr != null) {
                    for (t in 0 until tArr.length()) {
                        takeaways.add(tArr.getString(t))
                    }
                }

                val quiz = mutableListOf<QuizQuestion>()
                val qArr = cObj.optJSONArray("quiz")
                if (qArr != null) {
                    for (q in 0 until qArr.length()) {
                        val qObj = qArr.getJSONObject(q)
                        val opts = mutableListOf<String>()
                        val oArr = qObj.optJSONArray("options")
                        if (oArr != null) {
                            for (o in 0 until oArr.length()) {
                                opts.add(oArr.getString(o))
                            }
                        }
                        quiz.add(
                            QuizQuestion(
                                id = qObj.optString("id", "${id}_q$q"),
                                cardId = id,
                                question = qObj.optString("question"),
                                options = opts,
                                answer = qObj.optInt("answer", 0),
                                explanation = qObj.optString("explanation")
                            )
                        )
                    }
                }

                cardsList.add(
                    Card(
                        id = id,
                        category = category,
                        pack = cObj.optInt("pack", 0),
                        title = cObj.optString("title"),
                        summary = cObj.optString("summary"),
                        everyday = cObj.optString("everyday"),
                        explanation = cObj.optString("explanation"),
                        example = cObj.optString("example"),
                        didYouKnow = cObj.optString("didYouKnow"),
                        takeaways = takeaways,
                        readTime = cObj.optInt("readTime", 3),
                        quiz = quiz,
                        isCurriculum = cObj.optBoolean("curriculum", fileCurriculum),
                        availableFrom = availableFrom
                    )
                )
            }
            helper.insertCardBatch(cardsList, db)
        }

        // Memóriapárok
        val pairsArray = root.optJSONArray("pairs")
        if (pairsArray != null) {
            val pairsList = mutableListOf<MemoryPair>()
            for (p in 0 until pairsArray.length()) {
                val pObj = pairsArray.getJSONObject(p)
                pairsList.add(MemoryPair(pObj.optString("a"), pObj.optString("b")))
            }
            helper.insertPairs(category, pairsList, db)
        }

        // Szókirakó szavak
        val wordsArray = root.optJSONArray("words")
        if (wordsArray != null) {
            val wordsList = mutableListOf<ScrambleWord>()
            for (w in 0 until wordsArray.length()) {
                val wObj = wordsArray.getJSONObject(w)
                wordsList.add(
                    ScrambleWord(
                        word = wObj.optString("word"),
                        hint = wObj.optString("hint"),
                        lang = wObj.optString("lang", "hu")
                    )
                )
            }
            helper.insertWords(category, wordsList, db)
        }
    }
}
