package com.example.tudastar.logic.progress

import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.QuizKind
import com.example.tudastar.data.repository.SearchRepository
import com.example.tudastar.logic.companion.CompanionManager
import com.example.tudastar.logic.exam.ExamQuestionItem
import com.example.tudastar.logic.exam.ExamResult

data class Reward(
    val stars: Int,
    val xp: Int,
    val leveledUp: Boolean
) {
    /** Rövid, gyereknek szóló üzenet (pl. Toast-hoz), vagy null, ha nem járt jutalom. */
    fun message(): String? {
        if (stars == 0 && xp == 0) return null
        val base = if (stars > 0) "+$stars ⭐ és +$xp XP a pajtásodnak!" else "+$xp XP a pajtásodnak!"
        return if (leveledUp) "$base 🎉 Szintlépés!" else base
    }
}

/**
 * A tanulásért járó jutalmak egy helyen: olvasás, kártyakvíz, próbadolgozat.
 * Az eredményeket el is menti, hogy a Szülői sarok valós statisztikát mutasson.
 */
class LearningRewards(
    private val repository: SearchRepository,
    private val companionManager: CompanionManager
) {

    companion object {
        const val READ_STARS = 3
        const val READ_XP = 10
        const val CARD_QUIZ_STARS_PER_CORRECT = 2
        const val CARD_QUIZ_REPEAT_STARS = 1
        const val CARD_QUIZ_XP_PER_CORRECT = 5
        const val EXAM_XP_PER_CORRECT = 3
        const val TIMELINE_WIN_STARS = 5
        const val TIMELINE_WIN_XP = 10
    }

    /** Jutalom csak az első elolvasásért jár. */
    suspend fun onCardRead(card: Card): Reward {
        if (!repository.markAsRead(card.id)) return Reward(0, 0, false)
        return grant(READ_STARS, READ_XP)
    }

    /** Az első kitöltés helyes válaszonként 2 csillagot ér, az ismétlés 1 csillagot (ha volt jó válasz). */
    suspend fun onCardQuizFinished(card: Card, correct: Int, total: Int, mistakeQuestionIds: List<String>): Reward {
        val firstTime = !repository.hasCompletedCardQuiz(card.id)
        repository.saveQuizResult(
            kind = QuizKind.CARD_QUIZ,
            category = card.category,
            cardId = card.id,
            total = total,
            correct = correct,
            grade = null,
            durationSec = 0,
            mistakes = mistakeQuestionIds.map { card.id to it }
        )
        repository.markAsRead(card.id)
        val stars = when {
            firstTime -> correct * CARD_QUIZ_STARS_PER_CORRECT
            correct > 0 -> CARD_QUIZ_REPEAT_STARS
            else -> 0
        }
        return grant(stars, correct * CARD_QUIZ_XP_PER_CORRECT)
    }

    suspend fun onExamFinished(
        category: Category?,
        items: List<ExamQuestionItem>,
        result: ExamResult,
        durationSec: Int
    ): Reward {
        repository.saveQuizResult(
            kind = QuizKind.EXAM,
            category = category,
            cardId = null,
            total = result.totalQuestions,
            correct = result.correctCount,
            grade = result.schoolGrade,
            durationSec = durationSec,
            mistakes = items.filter { it.selectedAnswer != it.question.answer }.map { it.cardId to it.question.id }
        )
        return grant(result.earnedStars, result.correctCount * EXAM_XP_PER_CORRECT)
    }

    fun onTimelineWon(): Reward = grant(TIMELINE_WIN_STARS, TIMELINE_WIN_XP)

    private fun grant(stars: Int, xp: Int): Reward {
        if (stars == 0 && xp == 0) return Reward(0, 0, false)
        val leveledUp = companionManager.rewardLearning(stars, xp)
        return Reward(stars, xp, leveledUp)
    }
}
