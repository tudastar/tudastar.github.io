package com.example.tudastar.logic

import com.example.tudastar.logic.companion.CompanionRules
import org.junit.Assert.assertEquals
import org.junit.Test

class CompanionRulesTest {

    @Test
    fun `szintlepes 100 XP-nkent`() {
        assertEquals(1 to 90, CompanionRules.applyXp(1, 40, 50))
        assertEquals(2 to 10, CompanionRules.applyXp(1, 90, 20))
        assertEquals(4 to 5, CompanionRules.applyXp(1, 0, 305))
    }

    @Test
    fun `negativ XP nem csokkent`() {
        assertEquals(3 to 20, CompanionRules.applyXp(3, 20, -50))
    }

    @Test
    fun `boldogsag csokkenes also hatarral`() {
        assertEquals(100, CompanionRules.decayHappiness(100, 0))
        assertEquals(80, CompanionRules.decayHappiness(100, 2))
        assertEquals(30, CompanionRules.decayHappiness(100, 30))
        assertEquals(20, CompanionRules.decayHappiness(20, 5))
    }
}
