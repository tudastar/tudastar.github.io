package com.example.tudastar.logic

import com.example.tudastar.logic.games.HungaryMap
import com.example.tudastar.logic.games.MapQuestion
import com.example.tudastar.logic.games.MapQuizGenerator
import com.example.tudastar.logic.games.MapQuizMode
import com.example.tudastar.logic.games.SayingsData
import com.example.tudastar.logic.games.SayingsQuizGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class MapAndSayingsTest {

    private val map by lazy { HungaryMap.parse(File("src/main/assets/map/hungary_map.json").readText()) }

    @Test
    fun `a terkep 19 varmegyet es Budapestet tartalmaz szekhelyekkel`() {
        assertEquals(20, map.counties.size)
        assertEquals(19, map.counties.count { it.name != "Budapest" && it.seat != null })
        assertEquals(6, map.regions.size)
        assertTrue(map.rivers.any { it.name == "Duna" } && map.rivers.any { it.name == "Tisza" })
        assertTrue(map.lakes.any { it.name == "Balaton" })
    }

    @Test
    fun `minden szekhely a sajat varmegyejeben van (pont a sokszogben)`() {
        for (county in map.counties.filter { it.name != "Pest" }) {
            val seat = map.places.first { it.name == county.seat }
            assertEquals("${county.seat} helye", county.name, map.countyAt(seat.point)?.name)
        }
        // Pest vármegye székhelye Budapest, amely önálló terület
        assertEquals("Budapest", map.countyAt(map.places.first { it.name == "Budapest" }.point)?.name)
    }

    @Test
    fun `terkepes kerdesek ervenyesek minden modban`() {
        for (mode in MapQuizMode.entries) {
            val questions = MapQuizGenerator.generate(map, mode, 10, Random(7))
            assertEquals("$mode", 10, questions.size)
            for (q in questions) {
                if (q is MapQuestion.Choice) {
                    assertEquals(4, q.options.size)
                    assertEquals(4, q.options.toSet().size)
                    assertTrue(q.answer in q.options)
                } else if (q is MapQuestion.TapPoint) {
                    assertTrue(map.places.any { it.name == q.answer && it.point == q.target })
                } else {
                    assertTrue(map.counties.any { it.name == q.answer })
                }
            }
        }
    }

    @Test
    fun `szolasok egyediek es a kerdesek ervenyesek`() {
        assertTrue(SayingsData.all.size >= 80)
        assertEquals(SayingsData.all.size, SayingsData.all.map { it.full }.toSet().size)
        for (saying in SayingsData.all) {
            for (askMeaning in listOf(false, true)) {
                val q = SayingsQuizGenerator.question(saying, askMeaning, random = Random(3))
                assertEquals(4, q.options.toSet().size)
                assertTrue(q.answer in q.options)
            }
        }
        assertEquals(10, SayingsQuizGenerator.round(10, Random(1)).size)
    }
}
