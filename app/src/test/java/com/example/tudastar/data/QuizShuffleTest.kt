package com.example.tudastar.data

import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.data.model.withShuffledOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizShuffleTest {

    private val question = QuizQuestion(
        id = "q1",
        question = "Melyik a legmagasabb hegyünk?",
        options = listOf("Írott-kő", "Kékes", "Galya-tető", "Zengő"),
        answer = 1,
        explanation = ""
    )

    @Test
    fun `kevert kerdesnel a helyes valasz szovege valtozatlan`() {
        repeat(50) { seed ->
            val shuffled = question.withShuffledOptions(Random(seed))
            assertEquals("Kékes", shuffled.options[shuffled.answer])
            assertEquals(question.options.toSet(), shuffled.options.toSet())
        }
    }

    @Test
    fun `a helyes valasz tobb pozicioba is kerul`() {
        val positions = (0 until 100).map { question.withShuffledOptions(Random(it)).answer }.toSet()
        assertTrue(positions.size >= 3)
    }
}
