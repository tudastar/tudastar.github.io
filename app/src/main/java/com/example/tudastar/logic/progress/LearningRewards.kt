package com.example.tudastar.logic.progress

import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.QuizKind
import com.example.tudastar.data.repository.TudastarRepository
import com.example.tudastar.logic.companion.CompanionManager
import com.example.tudastar.logic.exam.ExamQuestionItem
import com.example.tudastar.logic.exam.ExamResult

data class Reward(
    val stars: Int,
    val xp: Int,
    val leveledUp: Boolean,
    val questCompleted: Boolean = false,
    val gameCapReached: Boolean = false
) {
    /** Rövid, gyereknek szóló üzenet (pl. Toast-hoz), vagy null, ha nem járt jutalom. */
    fun message(): String? {
        if (stars == 0 && xp == 0) return null
        val parts = mutableListOf(if (stars > 0) "+$stars ⭐ és +$xp XP a pajtásodnak!" else "+$xp XP a pajtásodnak!")
        if (gameCapReached) parts += "(Mára elfogytak a játékcsillagok, holnap újra gyűjthetsz – tanulással most is szerezhetsz!)"
        if (questCompleted) parts += "🏅 Napi küldetés teljesítve!"
        if (leveledUp) parts += "🎉 Szintlépés!"
        return parts.joinToString(" ")
    }
}

/**
 * A tanulásért járó jutalmak egy helyen: olvasás, kártyakvíz, próbadolgozat, ismétlés, játékok.
 * Az eredményeket el is menti (Szülői sarok statisztika), a hibázott kérdéseket az ismétlendők közé
 * teszi, és vezeti a napi küldetést.
 */
class LearningRewards(
    private val repository: TudastarRepository,
    private val companionManager: CompanionManager,
    private val dailyQuest: DailyQuestManager
) {

    companion object {
        const val READ_STARS = 3
        const val READ_XP = 10
        const val CARD_QUIZ_STARS_PER_CORRECT = 2
        const val CARD_QUIZ_REPEAT_STARS = 1
        const val CARD_QUIZ_XP_PER_CORRECT = 5
        const val EXAM_XP_PER_CORRECT = 3
        const val REVIEW_STARS_PER_LEARNED = 2
        const val REVIEW_XP_PER_CORRECT = 4
        const val GAME_XP = 10
        const val GAME_MAX_STARS = 15
    }

    /** Jutalom csak az első elolvasásért jár. */
    suspend fun onCardRead(card: Card): Reward {
        if (!repository.markAsRead(card.id)) return Reward(0, 0, false)
        dailyQuest.onCardRead()
        return grant(READ_STARS, READ_XP)
    }

    /** Az első kitöltés helyes válaszonként 2 csillagot ér, az ismétlés 1 csillagot (ha volt jó válasz). */
    suspend fun onCardQuizFinished(card: Card, correct: Int, total: Int, mistakeQuestionIds: List<String>): Reward {
        val firstTime = !repository.hasCompletedCardQuiz(card.id)
        val mistakes = mistakeQuestionIds.map { card.id to it }
        repository.saveQuizResult(
            kind = QuizKind.CARD_QUIZ,
            category = card.category,
            cardId = card.id,
            total = total,
            correct = correct,
            grade = null,
            durationSec = 0,
            mistakes = mistakes
        )
        repository.addToReview(mistakes)
        if (repository.markAsRead(card.id)) dailyQuest.onCardRead()
        dailyQuest.onQuizDone()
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
        val mistakes = items.filter { it.selectedAnswer != it.question.answer }.map { it.cardId to it.question.id }
        repository.saveQuizResult(
            kind = QuizKind.EXAM,
            category = category,
            cardId = null,
            total = result.totalQuestions,
            correct = result.correctCount,
            grade = result.schoolGrade,
            durationSec = durationSec,
            mistakes = mistakes
        )
        repository.addToReview(mistakes)
        dailyQuest.onQuizDone()
        return grant(result.earnedStars, result.correctCount * EXAM_XP_PER_CORRECT)
    }

    /** Ismétlés vége: megtanult kérdésenként 2 csillag, jó válaszonként XP. */
    fun onReviewFinished(correct: Int, learned: Int): Reward {
        dailyQuest.onQuizDone()
        return grant(learned * REVIEW_STARS_PER_LEARNED, correct * REVIEW_XP_PER_CORRECT)
    }

    /**
     * Játék vége (memória, szókirakó, villámkvíz, fejszámolás, idővonal, igaz-hamis, betűvadász).
     * Játékonként legfeljebb 15, naponta legfeljebb 60 csillag jár.
     */
    suspend fun onGameFinished(stars: Int, mistakes: List<Pair<String, String>> = emptyList()): Reward {
        repository.addToReview(mistakes)
        dailyQuest.onGamePlayed()
        val requested = stars.coerceIn(0, GAME_MAX_STARS)
        val allowed = dailyQuest.takeGameStars(requested)
        return grant(allowed, GAME_XP).copy(gameCapReached = allowed < requested)
    }

    /** Témakvíz (sima feleletválasztós): helyes válaszonként 1 csillag, a hibák az ismétlendők közé kerülnek. */
    suspend fun onTopicQuizFinished(correct: Int, mistakes: List<Pair<String, String>>): Reward {
        repository.addToReview(mistakes)
        dailyQuest.onQuizDone()
        return grant(correct, correct * CARD_QUIZ_XP_PER_CORRECT)
    }

    private fun grant(stars: Int, xp: Int): Reward {
        var totalStars = stars
        var totalXp = xp
        val questCompleted = dailyQuest.claimIfComplete()
        if (questCompleted) {
            totalStars += DailyQuestRules.BONUS_STARS
            totalXp += DailyQuestRules.BONUS_XP
        }
        if (totalStars == 0 && totalXp == 0) return Reward(0, 0, false)
        val leveledUp = companionManager.rewardLearning(totalStars, totalXp)
        return Reward(totalStars, totalXp, leveledUp, questCompleted)
    }
}
