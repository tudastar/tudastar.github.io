package com.example.tudastar.data.model

import kotlin.random.Random

data class Card(
    val id: String,
    val category: Category,
    val pack: Int,
    val title: String,
    val summary: String,
    val everyday: String,
    val explanation: String,
    val example: String,
    val didYouKnow: String,
    val takeaways: List<String>,
    val readTime: Int,
    val quiz: List<QuizQuestion>,
    val isCurriculum: Boolean = false,
    val availableFrom: String? = null,
    val isBookmarked: Boolean = false,
    val isRead: Boolean = false,
    val readCount: Int = 0,
    val userNote: String? = null
) {
    /** A gyerek által írt, a szülő által jóváhagyott saját kártya. */
    val isCustom: Boolean get() = id.startsWith("own_")
}

data class QuizQuestion(
    val id: String,
    val cardId: String = "",
    val question: String,
    val options: List<String>,
    val answer: Int,
    val explanation: String
)

/**
 * A válaszlehetőségeket véletlen sorrendbe teszi, a helyes válasz indexét pedig ehhez igazítja,
 * hogy a gyerek ne a pozícióra, hanem a tartalomra emlékezzen.
 */
fun QuizQuestion.withShuffledOptions(random: Random = Random.Default): QuizQuestion {
    val order = options.indices.shuffled(random)
    return copy(options = order.map { options[it] }, answer = order.indexOf(answer))
}

data class MemoryPair(
    val a: String,
    val b: String
)

data class ScrambleWord(
    val word: String,
    val hint: String,
    val lang: String = "hu"
)

/** Gyakorlókérdés a kártya adataival (kártyakvíz, ismétlés, villámkvíz). */
data class PracticeQuestion(
    val question: QuizQuestion,
    val cardId: String,
    val cardTitle: String,
    val category: Category,
    val reviewBox: Int? = null
)

fun Card.practiceQuestions(): List<PracticeQuestion> =
    quiz.map { PracticeQuestion(it, id, title, category) }

/** A gyerek által írt kártya (a szülő hagyja jóvá a Szülői sarokban). */
data class CustomCard(
    val id: Long,
    val category: Category,
    val title: String,
    val text: String,
    val question: String,
    val options: List<String>,
    val answer: Int,
    val approved: Boolean,
    val createdAt: Long
) {
    val cardId: String get() = "own_$id"

    /** Jóváhagyás után ebből lesz a tananyagba kerülő tanulókártya. */
    fun toCard(): Card = Card(
        id = cardId,
        category = category,
        pack = 99,
        title = title,
        summary = text.split(Regex("(?<=[.!?])\\s+")).first().take(160),
        everyday = "",
        explanation = text,
        example = "",
        didYouKnow = "",
        takeaways = emptyList(),
        readTime = 1,
        quiz = listOf(QuizQuestion("${cardId}_q1", cardId, question, options, answer, "Ezt a kérdést te írtad!"))
    )
}
