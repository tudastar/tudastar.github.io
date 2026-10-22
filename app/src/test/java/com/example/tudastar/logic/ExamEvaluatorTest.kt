package com.example.tudastar.logic

import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.logic.exam.ExamEvaluator
import com.example.tudastar.logic.exam.ExamQuestionItem
import org.junit.Assert.assertEquals
import org.junit.Test

class ExamEvaluatorTest {

    private fun items(correct: Int, total: Int) = (0 until total).map { i ->
        ExamQuestionItem(
            cardId = "c$i",
            cardTitle = "Kártya $i",
            category = Category.MATH_LOGIC,
            question = QuizQuestion("q$i", "c$i", "Kérdés $i", listOf("a", "b", "c", "d"), 0, "magyarázat"),
            selectedAnswer = if (i < correct) 0 else 1
        )
    }

    @Test
    fun `osztalyzat hatarok`() {
        assertEquals(5, ExamEvaluator.evaluate(items(9, 10)).schoolGrade) // 90%
        assertEquals(4, ExamEvaluator.evaluate(items(7, 10)).schoolGrade) // 70%
        assertEquals(3, ExamEvaluator.evaluate(items(6, 10)).schoolGrade) // 60%
        assertEquals(2, ExamEvaluator.evaluate(items(4, 10)).schoolGrade) // 40%
        assertEquals(1, ExamEvaluator.evaluate(items(3, 10)).schoolGrade) // 30%
    }

    @Test
    fun `hibak listaja es csillag`() {
        val result = ExamEvaluator.evaluate(items(8, 10))
        assertEquals(2, result.mistakes.size)
        assertEquals("b", result.mistakes.first().wrongAnswerText)
        assertEquals("a", result.mistakes.first().correctAnswerText)
        assertEquals(35, result.earnedStars)
    }
}
