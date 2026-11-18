package com.example.tudastar.logic.games

import com.example.tudastar.data.model.PracticeQuestion
import kotlin.random.Random

/** Egy "Igaz vagy hamis?" állítás: egy kvízkérdés és egy hozzá mutatott válasz. */
data class TrueFalseStatement(
    val source: PracticeQuestion,
    val shownAnswer: String,
    val isTrue: Boolean
) {
    val correctAnswer: String get() = source.question.options[source.question.answer]
}

object TrueFalseGenerator {

    /** Fele-fele arányban a helyes vagy egy véletlen rossz válasz kerül az állításba. */
    fun statement(question: PracticeQuestion, random: Random = Random.Default): TrueFalseStatement {
        val q = question.question
        val wrongOptions = q.options.indices.filter { it != q.answer }
        val showTrue = wrongOptions.isEmpty() || random.nextBoolean()
        val shown = if (showTrue) q.options[q.answer] else q.options[wrongOptions.random(random)]
        return TrueFalseStatement(question, shown, showTrue)
    }

    fun round(questions: List<PracticeQuestion>, random: Random = Random.Default): List<TrueFalseStatement> =
        questions.map { statement(it, random) }
}
