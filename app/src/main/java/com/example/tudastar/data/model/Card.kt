package com.example.tudastar.data.model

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

data class MemoryPair(
    val a: String,
    val b: String
)

data class ScrambleWord(
    val word: String,
    val hint: String,
    val lang: String = "hu"
)
