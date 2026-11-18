package com.example.tudastar.data.local

import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.MemoryPair
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.data.model.ScrambleWord
import com.example.tudastar.util.json.JSONObject

/** A teljes tananyag (az összes JSON-fájl) feldolgozva. */
class ContentData(
    val cards: List<Card>,
    val pairs: List<Pair<Category, MemoryPair>>,
    val words: List<Pair<Category, ScrambleWord>>
)

/**
 * A tananyag JSON-fájljainak feldolgozása (assets/content és assets/content_2felev).
 * Ugyanazt a szabályrendszert követi, mint az Android DatabaseInitializer JSON-betöltése és a
 * tools/build_content_db.py: a 2. féléves kártyák azonosítója "_2f" végződést kap.
 */
object ContentParser {

    class FileContent(
        val cards: List<Card>,
        val pairs: List<Pair<Category, MemoryPair>>,
        val words: List<Pair<Category, ScrambleWord>>
    )

    fun parseFile(jsonString: String, isExpansion: Boolean): FileContent {
        val root = JSONObject(jsonString)
        val category = Category.fromString(root.optString("category", "ANIMALS"))
        val fileCurriculum = root.optBoolean("curriculum", false)
        val availableFrom = root.optString("availableFrom", "").ifBlank { null }

        val cards = mutableListOf<Card>()
        root.optJSONArray("cards")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.getJSONObject(i)
                val id = if (isExpansion) "${c.optString("id")}_2f" else c.optString("id")
                val takeaways = c.optJSONArray("takeaways")?.let { t -> (0 until t.length()).map { t.getString(it) } }.orEmpty()
                val quiz = c.optJSONArray("quiz")?.let { qArr ->
                    (0 until qArr.length()).map { q ->
                        val qObj = qArr.getJSONObject(q)
                        val opts = qObj.optJSONArray("options")?.let { o -> (0 until o.length()).map { o.getString(it) } }.orEmpty()
                        QuizQuestion(
                            id = qObj.optString("id", "${id}_q$q"),
                            cardId = id,
                            question = qObj.optString("question"),
                            options = opts,
                            answer = qObj.optInt("answer", 0),
                            explanation = qObj.optString("explanation")
                        )
                    }
                }.orEmpty()
                cards += Card(
                    id = id,
                    category = category,
                    pack = c.optInt("pack", 0),
                    title = c.optString("title"),
                    summary = c.optString("summary"),
                    everyday = c.optString("everyday"),
                    explanation = c.optString("explanation"),
                    example = c.optString("example"),
                    didYouKnow = c.optString("didYouKnow"),
                    takeaways = takeaways,
                    readTime = c.optInt("readTime", 3),
                    quiz = quiz,
                    isCurriculum = c.optBoolean("curriculum", fileCurriculum),
                    availableFrom = availableFrom
                )
            }
        }

        val pairs = root.optJSONArray("pairs")?.let { arr ->
            (0 until arr.length()).map { arr.getJSONObject(it).let { p -> category to MemoryPair(p.optString("a"), p.optString("b")) } }
        }.orEmpty()

        val words = root.optJSONArray("words")?.let { arr ->
            (0 until arr.length()).map {
                val w = arr.getJSONObject(it)
                category to ScrambleWord(word = w.optString("word"), hint = w.optString("hint"), lang = w.optString("lang", "hu"))
            }
        }.orEmpty()

        return FileContent(cards, pairs, words)
    }

    /** Több fájl összefésülése: azonos azonosítójú kártyánál a későbbi felülírja a korábbit (mint az SQLite REPLACE). */
    fun merge(files: List<FileContent>): ContentData {
        val cards = LinkedHashMap<String, Card>()
        files.forEach { f -> f.cards.forEach { cards[it.id] = it } }
        return ContentData(cards.values.toList(), files.flatMap { it.pairs }, files.flatMap { it.words })
    }
}
