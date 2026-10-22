package com.example.tudastar.logic.exam

import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.QuizQuestion

data class ExamConfig(
    val category: Category?,
    val grade: Int = 4,
    val questionCount: Int = 10,
    val timeLimitMinutes: Int = 15
)

data class ExamQuestionItem(
    val cardId: String,
    val cardTitle: String,
    val category: Category,
    val question: QuizQuestion,
    var selectedAnswer: Int? = null
)

data class ExamMistake(
    val cardId: String,
    val cardTitle: String,
    val category: Category,
    val questionText: String,
    val wrongAnswerText: String,
    val correctAnswerText: String,
    val explanation: String
)

data class ExamResult(
    val totalQuestions: Int,
    val correctCount: Int,
    val percentage: Int,
    val schoolGrade: Int,
    val gradeTitle: String,
    val praiseMessage: String,
    val mistakes: List<ExamMistake>,
    val earnedStars: Int
)

object ExamEvaluator {

    fun evaluate(items: List<ExamQuestionItem>): ExamResult {
        var correct = 0
        val mistakes = mutableListOf<ExamMistake>()

        for (item in items) {
            val q = item.question
            if (item.selectedAnswer == q.answer) {
                correct++
            } else {
                val wrongText = if (item.selectedAnswer != null && item.selectedAnswer in q.options.indices) {
                    q.options[item.selectedAnswer!!]
                } else {
                    "Nem válaszolt"
                }
                val correctText = q.options.getOrElse(q.answer) { "" }
                mistakes.add(
                    ExamMistake(
                        cardId = item.cardId,
                        cardTitle = item.cardTitle,
                        category = item.category,
                        questionText = q.question,
                        wrongAnswerText = wrongText,
                        correctAnswerText = correctText,
                        explanation = q.explanation
                    )
                )
            }
        }

        val total = items.size
        val percent = if (total > 0) (correct * 100) / total else 0

        // Magyar általános iskolai 1-5 érdemjegy skála
        val (grade, title, message) = when {
            percent >= 85 -> Triple(5, "Jeles (5)", "Fantasztikus! Biztos tudással vághatsz neki a valódi dolgozatnak!")
            percent >= 70 -> Triple(4, "Jó (4)", "Szép eredmény! Pár apróságot még ismételj át, és meglesz az ötös!")
            percent >= 55 -> Triple(3, "Közepes (3)", "Nem rossz, de a hibázott témákat érdemes még egyszer átolvasnod!")
            percent >= 40 -> Triple(2, "Elégséges (2)", "Átmentél, de gyakorolj még a kártyákkal a biztos sikerhez!")
            else -> Triple(1, "Gyakorolj még (1)", "Ne csüggedj! Olvasd el újra a kártyákat és töltsd ki még egyszer a próbatesztet!")
        }

        val stars = when (grade) {
            5 -> 50
            4 -> 35
            3 -> 20
            else -> 10
        }

        return ExamResult(
            totalQuestions = total,
            correctCount = correct,
            percentage = percent,
            schoolGrade = grade,
            gradeTitle = title,
            praiseMessage = message,
            mistakes = mistakes,
            earnedStars = stars
        )
    }
}
