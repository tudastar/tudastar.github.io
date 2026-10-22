package com.example.tudastar.data.local

import android.content.Context
import android.util.Log
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.MemoryPair
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.data.model.ScrambleWord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Automatikus adatbázis-feltöltő, amely a meglévő 16 db gazdag JSON tananyagfájlt
 * egyetlen gyors SQLite tranzakcióban betölti és FTS keresőindexszel látja el.
 */
object DatabaseInitializer {

    private const val TAG = "DatabaseInitializer"

    suspend fun initializeIfNeeded(context: Context): Boolean = withContext(Dispatchers.IO) {
        val helper = TudastarDatabaseHelper.getInstance(context)
        if (helper.isDatabasePopulated()) {
            Log.d(TAG, "Adatbázis már fel van töltve, nincs szükség inicializálásra.")
            return@withContext false
        }

        Log.d(TAG, "Adatbázis inicializálása JSON assetekből...")
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val assetManager = context.assets

            // 1. Alap tananyag betöltése (assets/content)
            val contentFiles = assetManager.list("content") ?: emptyArray()
            for (fileName in contentFiles) {
                if (fileName.endsWith(".json")) {
                    parseAndInsertFile(context, "content/$fileName", helper, db)
                }
            }

            // 2. 2. féléves tananyag betöltése (assets/content_2felev)
            val felevFiles = assetManager.list("content_2felev") ?: emptyArray()
            for (fileName in felevFiles) {
                if (fileName.endsWith(".json")) {
                    parseAndInsertFile(context, "content_2felev/$fileName", helper, db, isExpansion = true)
                }
            }

            db.setTransactionSuccessful()
            Log.d(TAG, "Adatbázis inicializálása sikeresen befejeződött!")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Hiba az adatbázis feltöltése során", e)
            false
        } finally {
            db.endTransaction()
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
        val catName = root.optString("category", "ANIMALS")
        val category = Category.fromString(catName)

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
                        quiz = quiz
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
