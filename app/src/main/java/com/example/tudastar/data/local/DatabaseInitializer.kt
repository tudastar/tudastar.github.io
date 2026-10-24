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
import java.io.File
import java.io.InputStreamReader

/**
 * A tananyag betöltése az adatbázisba.
 *
 * Elsődleges út: az előre legyártott assets/db/content.db egy lépésben átmásolódik (gyors).
 * Tartalék: ha az nem érhető el, a JSON-fájlok feldolgozása (lassú, de mindig működik).
 *
 * Az újratöltés automatikus: az assets/db/content_manifest.json contentHash értéke változik, ha a JSON
 * változik (tools/build_content_db.py), és ilyenkor a tartalom újratöltődik. A könyvjelzők, jegyzetek és
 * eredmények külön táblákban vannak, így megmaradnak.
 */
object DatabaseInitializer {

    private const val TAG = "DatabaseInitializer"
    private const val CONTENT_DB_ASSET = "db/content.db"
    private const val MANIFEST_ASSET = "db/content_manifest.json"
    private const val META_CONTENT_HASH = "content_hash"

    private val mutex = Mutex()

    suspend fun initializeIfNeeded(context: Context, dbName: String): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val helper = TudastarDatabaseHelper.getInstance(context, dbName)
            val expectedHash = readManifestHash(context) ?: "json-fallback"
            if (helper.getMeta(META_CONTENT_HASH) == expectedHash && helper.countCards() > 0) {
                Log.d(TAG, "A tananyag naprakész.")
                return@withLock false
            }

            val startedAt = System.currentTimeMillis()
            val imported = expectedHash != "json-fallback" && importPrebuilt(context, helper, expectedHash)
            val ok = imported || loadFromJson(context, helper, expectedHash)
            Log.d(TAG, "Tananyag betöltése ${if (imported) "előre legyártott adatbázisból" else "JSON-ból"}: " +
                "${if (ok) "sikeres" else "SIKERTELEN"} (${System.currentTimeMillis() - startedAt} ms)")
            ok
        }
    }

    private fun readManifestHash(context: Context): String? = try {
        val text = context.assets.open(MANIFEST_ASSET).use { it.readBytes().toString(Charsets.UTF_8) }
        JSONObject(text).optString("contentHash").ifBlank { null }
    } catch (e: Exception) {
        Log.w(TAG, "Nincs tartalom-manifest, JSON-betöltés következik", e)
        null
    }

    private fun importPrebuilt(context: Context, helper: TudastarDatabaseHelper, contentHash: String): Boolean {
        val tempFile = File(context.noBackupFilesDir, "content_import.db")
        return try {
            context.assets.open(CONTENT_DB_ASSET).use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            }
            helper.importContentFrom(tempFile.absolutePath, contentHash)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Az előre legyártott tartalom importja nem sikerült", e)
            false
        } finally {
            tempFile.delete()
        }
    }

    private fun loadFromJson(context: Context, helper: TudastarDatabaseHelper, contentHash: String): Boolean {
        val db = helper.writableDatabase
        db.beginTransaction()
        return try {
            helper.ensureContentSchema(db)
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

            helper.syncCustomCards(db)
            helper.setMeta(META_CONTENT_HASH, contentHash, db)
            db.setTransactionSuccessful()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Hiba a tananyag JSON-betöltése során", e)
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
