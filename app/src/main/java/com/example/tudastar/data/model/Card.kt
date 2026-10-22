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
    val userNote: String? = null,
    val natGradeTag: String = category.natGrade
)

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
