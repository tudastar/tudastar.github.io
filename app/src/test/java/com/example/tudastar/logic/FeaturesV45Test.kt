package com.example.tudastar.logic

import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.CustomCard
import com.example.tudastar.data.model.PracticeQuestion
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.logic.badges.BadgeCatalog
import com.example.tudastar.logic.badges.BadgeStat
import com.example.tudastar.logic.badges.WeekSummary
import com.example.tudastar.logic.games.DailyPuzzle
import com.example.tudastar.logic.games.HungaryMap
import com.example.tudastar.logic.games.MapQuestion
import com.example.tudastar.logic.games.MapQuizGenerator
import com.example.tudastar.logic.games.MapQuizMode
import com.example.tudastar.logic.games.OddOneOut
import com.example.tudastar.logic.games.SpellingDetective
import com.example.tudastar.logic.games.TeachPet
import com.example.tudastar.logic.games.TimesRace
import com.example.tudastar.logic.progress.Recommendation
import com.example.tudastar.ui.screens.weeklyReportText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.example.tudastar.platform.minusDays
import kotlinx.datetime.LocalDate
import kotlin.random.Random

class FeaturesV45Test {

    private val topic = Category.displayOrder.first()

    private fun card(id: String, readCount: Int) = Card(
        id = id, category = topic, pack = 1, title = id, summary = "", everyday = "", explanation = "", example = "",
        didYouKnow = "", takeaways = emptyList(), readTime = 1, quiz = emptyList(), isRead = readCount > 0, readCount = readCount
    )

    @Test
    fun `okos ajanlas - az olvasatlan kartyak tobbnyire elorebb kerulnek`() {
        val cards = (0 until 10).map { card("new$it", 0) } + (0 until 10).map { card("old$it", 3) }
        val random = Random(42)
        var newInTop5 = 0
        repeat(200) {
            newInTop5 += Recommendation.order(cards, emptySet(), random).take(5).count { it.readCount == 0 }
        }
        assertTrue("átlag: ${newInTop5 / 200.0}", newInTop5 / 200.0 > 4.5)
    }

    @Test
    fun `okos ajanlas - minden kartya megmarad, csak a sorrend valtozik`() {
        val cards = (0 until 30).map { card("c$it", it % 3) }
        val a = Recommendation.order(cards, emptySet(), Random(1))
        val b = Recommendation.order(cards, emptySet(), Random(2))
        assertEquals(cards.toSet(), a.toSet())
        assertNotEquals(a, b)
    }

    @Test
    fun `okos ajanlas - nagy listan sem omlik ossze (stabil rendezesi kulcs)`() {
        val cards = (0 until 3000).map { card("c$it", it % 4) }
        repeat(5) { assertEquals(3000, Recommendation.order(cards, setOf(topic), Random(it)).size) }
    }

    @Test
    fun `kituntetes kuszobertekre jar, egyszer`() {
        val first = BadgeCatalog.newlyEarned(mapOf(BadgeStat.CARDS_READ to 25), emptySet()).map { it.id }
        assertTrue("read_1" in first && "read_25" in first)
        assertFalse("read_100" in first)
        assertTrue(BadgeCatalog.newlyEarned(mapOf(BadgeStat.CARDS_READ to 25), first.toSet()).isEmpty())
        assertEquals(BadgeCatalog.all.size, BadgeCatalog.all.map { it.id }.toSet().size)
    }

    @Test
    fun `helyesiras - legalabb 140 feladat, a helyes es a hibas alak kulonbozik`() {
        val items = SpellingDetective.items
        assertTrue(items.size >= 140)
        items.forEach { assertNotEquals(it.correct, it.wrong) }
        assertEquals(items.size, items.map { it.correct to it.sentence }.toSet().size)
        items.mapNotNull { it.sentence }.forEach { assertTrue(it, "___" in it) }
        val q = SpellingDetective.question(items.first(), Random(3))
        assertEquals(items.first().correct, q.correctOption)
    }

    @Test
    fun `kakukktojas - egy szo sem tartozik ket csaladba, a kilogo mindig mashonnan van`() {
        val all = OddOneOut.families.flatMap { it.members }
        assertEquals(all.size, all.toSet().size)
        val random = Random(5)
        repeat(100) {
            val q = OddOneOut.question(random)
            val intruder = q.correctOption
            val others = q.options.filter { it != intruder }
            val family = OddOneOut.families.first { others.first() in it.members }
            assertTrue(others.all { it in family.members })
            assertFalse(intruder in family.members)
        }
    }

    @Test
    fun `napi rejtveny - egy napon ugyanaz, masik napon mas`() {
        assertEquals(DailyPuzzle.forDay("2026-10-24"), DailyPuzzle.forDay("2026-10-24"))
        assertNotEquals(DailyPuzzle.forDay("2026-10-24"), DailyPuzzle.forDay("2026-10-25"))
        assertEquals(DailyPuzzle.QUESTIONS, DailyPuzzle.forDay("2026-10-24").size)
        DailyPuzzle.forDay("2026-01-01").forEach { assertEquals(it.options.size, it.options.toSet().size) }
    }

    @Test
    fun `napi rejtveny sorozat`() {
        assertEquals(1, DailyPuzzle.nextStreak(5, null, "2026-10-24", "2026-10-23"))
        assertEquals(6, DailyPuzzle.nextStreak(5, "2026-10-23", "2026-10-24", "2026-10-23"))
        assertEquals(5, DailyPuzzle.nextStreak(5, "2026-10-24", "2026-10-24", "2026-10-23"))
        assertEquals(1, DailyPuzzle.nextStreak(5, "2026-10-20", "2026-10-24", "2026-10-23"))
    }

    @Test
    fun `szorzotabla-verseny feladatai 2 es 10 kozott, nem ismetlodnek egymas utan`() {
        val random = Random(9)
        var prev: TimesRace.Task? = null
        repeat(200) {
            val t = TimesRace.task(random, prev)
            assertTrue(t.a in 2..10 && t.b in 2..10)
            assertNotEquals(prev, t)
            prev = t
        }
        assertTrue(TimesRace.stars(true) > TimesRace.stars(false))
    }

    @Test
    fun `tanitsd meg a pajtasodnak - az igaz allitasra igen a valasz`() {
        val qs = (1..5).map {
            PracticeQuestion(QuizQuestion("q$it", "c", "Mennyi $it + $it?", listOf("${2 * it}", "${2 * it + 1}"), 0, ""), "c", "Kártya", topic)
        }
        val round = TeachPet.round(qs, "Bubi", Random(11))
        assertEquals(TeachPet.QUESTIONS, round.size)
        round.forEach { q ->
            val shown = q.prompt.substringAfterLast("– ").removeSuffix("”")
            val n = Regex("Mennyi (\\d+)").find(q.prompt)!!.groupValues[1].toInt()
            assertEquals(if (shown == "${2 * n}") TeachPet.YES else TeachPet.NO, q.correctOption)
        }
    }

    @Test
    fun `heti jelentes szovege`() {
        val days = (6 downTo 0).map { LocalDate(2026, 10, 24).minusDays(it.toLong()) }
        val week = WeekSummary(days, mapOf(BadgeStat.CARDS_READ to 12, BadgeStat.QUIZZES to 3), 4)
        val prev = WeekSummary(days, mapOf(BadgeStat.CARDS_READ to 10), 2)
        val text = weeklyReportText("Lili", week, prev, listOf("Matematika"), emptyList())
        assertTrue(text, "Lili" in text && "4 / 7" in text && "12 (↑ +2)" in text && "Matematika" in text)
    }

    private val map by lazy { HungaryMap.parse(java.io.File("src/main/assets/map/hungary_map.json").readText()) }

    @Test
    fun `terkep - het szomszed, hegysegek, valos tavolsag`() {
        assertEquals(setOf("Ausztria", "Szlovákia", "Ukrajna", "Románia", "Szerbia", "Horvátország", "Szlovénia"), map.borders.map { it.name }.toSet())
        assertTrue(map.places.count { it.kind == "mountain" } >= 12)
        val bp = map.places.first { it.name == "Budapest" }.point
        val debrecen = map.places.first { it.name == "Debrecen" }.point
        val km = map.distanceKm(bp, debrecen)
        assertTrue("Budapest–Debrecen: $km km", km in 180f..215f)
    }

    @Test
    fun `terkep - hol van mod koppintasos kerdeseket ad`() {
        val qs = MapQuizGenerator.generate(map, MapQuizMode.WHERE, 10, Random(4))
        assertEquals(10, qs.size)
        assertTrue(qs.all { it is MapQuestion.TapPoint })
        val neighbours = MapQuizGenerator.generate(map, MapQuizMode.NEIGHBOURS, 5, Random(4))
        assertTrue(neighbours.all { it is MapQuestion.Choice && (it.highlightBorder == it.answer || it.highlightBorder == null) })
    }

    @Test
    fun `sajat kartya kartyava alakul`() {
        val c = CustomCard(7, topic, "Cím", "Első mondat. Második mondat.", "Kérdés?", listOf("a", "b", "c"), 1, true, 0).toCard()
        assertEquals("own_7", c.id)
        assertTrue(c.isCustom)
        assertEquals("Első mondat.", c.summary)
        assertEquals(1, c.quiz.single().answer)
    }
}
