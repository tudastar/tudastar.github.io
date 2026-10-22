package com.example.tudastar.data.model

enum class QuizKind {
    EXAM,
    CARD_QUIZ
}

data class QuizResultEntry(
    val id: Long,
    val createdAt: Long,
    val kind: QuizKind,
    val category: Category?,
    val cardId: String?,
    val total: Int,
    val correct: Int,
    val grade: Int?,
    val durationSec: Int
) {
    val percentage: Int get() = if (total > 0) correct * 100 / total else 0
}

data class WeakTopic(
    val cardId: String,
    val title: String,
    val category: Category,
    val mistakes: Int
)

/** A Szülői sarok statisztikái, kizárólag valós, mentett adatokból. */
data class LearningStats(
    val cardsRead: Int,
    val totalCards: Int,
    val curriculumCardsRead: Int,
    val curriculumCardsTotal: Int,
    val examsTaken: Int,
    val cardQuizzesTaken: Int,
    val averageExamGrade: Double?,
    val recentExams: List<QuizResultEntry>,
    val weakTopics: List<WeakTopic>
) {
    val quizzesCompleted: Int get() = examsTaken + cardQuizzesTaken
}
