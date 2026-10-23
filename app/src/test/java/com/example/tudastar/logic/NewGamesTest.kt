package com.example.tudastar.logic

import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.PracticeQuestion
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.logic.companion.PetData
import com.example.tudastar.logic.companion.isUnlockedFor
import com.example.tudastar.logic.games.LetterHuntRound
import com.example.tudastar.logic.games.TrueFalseGenerator
import com.example.tudastar.logic.progress.DailyQuestRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NewGamesTest {

    private val question = PracticeQuestion(
        QuizQuestion("q1", "c1", "Hány lába van a póknak?", listOf("6", "8", "10", "4"), 1, ""),
        "c1", "A pókok", Category.ANIMALS
    )

    @Test
    fun `igaz-hamis allitas igazsagerteke helyes`() {
        var trues = 0
        repeat(200) { seed ->
            val s = TrueFalseGenerator.statement(question, Random(seed))
            assertEquals(s.shownAnswer == "8", s.isTrue)
            assertEquals("8", s.correctAnswer)
            if (s.isTrue) trues++
        }
        assertTrue("Nagyjából fele legyen igaz: $trues", trues in 70..130)
    }

    @Test
    fun `betuvadasz megfejtes es lufik`() {
        val round = LetterHuntRound("Kés")
        assertEquals("_ _ _", round.masked())
        assertTrue(round.guess('k'))
        assertFalse(round.guess('a'))
        assertEquals(5, round.livesLeft)
        assertTrue(round.guess('É'))
        assertTrue(round.guess('s'))
        assertTrue(round.isWon)
        assertEquals("K É S", round.masked())
        assertEquals(3, round.stars())
    }

    @Test
    fun `betuvadasz vesztes`() {
        val round = LetterHuntRound("ÉG", maxLives = 2)
        round.guess('X')
        round.guess('Y')
        assertTrue(round.isLost)
        assertEquals(0, round.stars())
        // vége után a tipp már nem számít
        round.guess('É')
        assertFalse(round.isWon)
    }

    @Test
    fun `temasorrend es arak`() {
        assertEquals(
            listOf(Category.MATH_LOGIC, Category.HUNGARIAN, Category.NATURE_SCIENCE, Category.ENGLISH),
            Category.displayOrder.take(4)
        )
        assertEquals(Category.entries.toSet(), Category.displayOrder.toSet())
        assertTrue(Category.displayOrder.take(4).all { it.unlockPrice == 0 })
        assertTrue(Category.displayOrder.drop(4).all { it.unlockPrice > 0 })
    }

    @Test
    fun `tema feloldas szabalyai`() {
        val pet = PetData(unlockedTopics = setOf("SPACE"))
        assertTrue(Category.MATH_LOGIC.isUnlockedFor(pet, allTopicsFree = false))
        assertTrue(Category.SPACE.isUnlockedFor(pet, allTopicsFree = false))
        assertFalse(Category.HISTORY.isUnlockedFor(pet, allTopicsFree = false))
        assertTrue(Category.HISTORY.isUnlockedFor(pet, allTopicsFree = true))
    }

    @Test
    fun `napi jatekcsillag hatar`() {
        assertEquals(15, DailyQuestRules.allowedGameStars(alreadyToday = 0, requested = 15))
        assertEquals(5, DailyQuestRules.allowedGameStars(alreadyToday = 55, requested = 15))
        assertEquals(0, DailyQuestRules.allowedGameStars(alreadyToday = 60, requested = 15))
    }
}
