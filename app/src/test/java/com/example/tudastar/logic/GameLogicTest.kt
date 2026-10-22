package com.example.tudastar.logic

import com.example.tudastar.logic.games.HungarianLetters
import com.example.tudastar.logic.games.MentalMathGenerator
import com.example.tudastar.logic.games.TimelineGameData
import com.example.tudastar.logic.progress.DailyQuestRules
import com.example.tudastar.logic.progress.ReviewRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameLogicTest {

    @Test
    fun `kettos es harmas betuk egy lapkan`() {
        assertEquals(listOf("GY", "Ö", "NY", "Ö", "R", "Ű"), HungarianLetters.split("gyönyörű"))
        assertEquals(listOf("DZS", "U", "N", "G", "E", "L"), HungarianLetters.split("dzsungel"))
        assertEquals(listOf("CS", "I", "L", "L", "A", "G"), HungarianLetters.split("CSILLAG"))
        assertEquals(listOf("A", "S", "SZ", "O", "NY"), HungarianLetters.split("ASSZONY"))
        assertEquals(listOf("C", "A", "T"), HungarianLetters.split("cat", lang = "en"))
    }

    @Test
    fun `a kevert lapkak mas sorrendben vannak, de ugyanazok`() {
        val letters = HungarianLetters.split("KÖZMONDÁS")
        repeat(20) { seed ->
            val scrambled = HungarianLetters.scrambled(letters, Random(seed))
            assertNotEquals(letters, scrambled)
            assertEquals(letters.sorted(), scrambled.sorted())
        }
    }

    @Test
    fun `fejszamolas feladatok helyesek es 4 osztalyos tartomanyban vannak`() {
        val random = Random(42)
        repeat(500) {
            val type = random.nextInt(MentalMathGenerator.TASK_TYPES)
            val task = MentalMathGenerator.task(type, random)
            assertTrue("Túl nagy eredmény: $task", task.answer in 0..10_000)
            // a szöveges feladatokat ellenőrizzük vissza is
            Regex("""^(\d+) · (\d+) = \?$""").find(task.text)?.let { m ->
                assertEquals(m.groupValues[1].toInt() * m.groupValues[2].toInt(), task.answer)
            }
            Regex("""^(\d+) : (\d+) = \?$""").find(task.text)?.let { m ->
                assertEquals(0, m.groupValues[1].toInt() % m.groupValues[2].toInt())
                assertEquals(m.groupValues[1].toInt() / m.groupValues[2].toInt(), task.answer)
            }
            Regex("""^(\d+) − (\d+) = \?$""").find(task.text)?.let { m ->
                assertTrue(task.answer > 0)
                assertEquals(m.groupValues[1].toInt() - m.groupValues[2].toInt(), task.answer)
            }
        }
    }

    @Test
    fun `iskolai kerekites`() {
        assertEquals(1240, MentalMathGenerator.roundTo(1244, 10))
        assertEquals(1250, MentalMathGenerator.roundTo(1245, 10))
        assertEquals(3500, MentalMathGenerator.roundTo(3450, 100))
        assertEquals(3400, MentalMathGenerator.roundTo(3449, 100))
    }

    @Test
    fun `idovonal kor egyertelmu sorrendu`() {
        repeat(50) {
            val round = TimelineGameData.getNewRound(4)
            assertEquals(4, round.size)
            assertEquals(4, round.map { it.year }.toSet().size)
        }
        assertTrue(TimelineGameData.isCorrectOrder(TimelineGameData.allEvents.sortedBy { it.year }))
    }

    @Test
    fun `leitner dobozok`() {
        val today = 100L
        assertEquals(ReviewRules.Outcome.Reschedule(2, today + 3), ReviewRules.afterAnswer(1, correct = true, today = today))
        assertEquals(ReviewRules.Outcome.Reschedule(3, today + 7), ReviewRules.afterAnswer(2, correct = true, today = today))
        assertEquals(ReviewRules.Outcome.Learned, ReviewRules.afterAnswer(3, correct = true, today = today))
        assertEquals(ReviewRules.Outcome.Reschedule(1, today + 1), ReviewRules.afterAnswer(3, correct = false, today = today))
    }

    @Test
    fun `napi sorozat`() {
        assertEquals(4, DailyQuestRules.nextStreak(3, lastCompletedDay = "2026-10-21", yesterday = "2026-10-21"))
        assertEquals(1, DailyQuestRules.nextStreak(3, lastCompletedDay = "2026-10-19", yesterday = "2026-10-21"))
        assertEquals(1, DailyQuestRules.nextStreak(0, lastCompletedDay = null, yesterday = "2026-10-21"))
    }
}
