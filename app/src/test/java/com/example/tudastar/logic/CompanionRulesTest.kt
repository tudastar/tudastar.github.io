package com.example.tudastar.logic

import com.example.tudastar.logic.companion.CareAction
import com.example.tudastar.logic.companion.CompanionRules
import com.example.tudastar.logic.companion.PetCareRules
import com.example.tudastar.logic.companion.PetNeed
import com.example.tudastar.logic.companion.PetNeeds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionRulesTest {

    @Test
    fun `szintlepes 100 XP-nkent`() {
        assertEquals(1 to 90, CompanionRules.applyXp(1, 40, 50))
        assertEquals(2 to 10, CompanionRules.applyXp(1, 90, 20))
        assertEquals(4 to 5, CompanionRules.applyXp(1, 0, 305))
    }

    @Test
    fun `kezdo egyenleg 50 csillag`() {
        assertEquals(50, CompanionRules.STARTING_STARS)
        assertEquals(50, com.example.tudastar.logic.companion.PetData().stars)
    }

    @Test
    fun `negativ XP nem csokkent`() {
        assertEquals(3 to 20, CompanionRules.applyXp(3, 20, -50))
    }

    @Test
    fun `szuksegletek idovel fogynak, alvas kozben az energia nem`() {
        val after = PetCareRules.decay(PetNeeds.FULL, hours = 12f)
        assertEquals(50f, after[PetNeed.FOOD], 0.01f)
        assertTrue(after[PetNeed.WATER] < after[PetNeed.FOOD])
        val sleeping = PetCareRules.decay(PetNeeds.FULL, hours = 12f, sleeping = true)
        assertEquals(100f, sleeping[PetNeed.ENERGY], 0.01f)
        assertEquals(0f, PetCareRules.decay(PetNeeds.FULL, hours = 1000f)[PetNeed.HYGIENE], 0.01f)
    }

    @Test
    fun `a legsurgosebb keres a legalacsonyabb szukseglet`() {
        assertNull(PetCareRules.mostUrgent(PetNeeds.FULL))
        val needs = PetNeeds.FULL.with(PetNeed.FOOD, 30f).with(PetNeed.WATER, 10f)
        assertEquals(PetNeed.WATER, PetCareRules.mostUrgent(needs))
        assertTrue(PetCareRules.isSick(needs.with(PetNeed.FUN, 0f)))
    }

    @Test
    fun `gondozas csak akkor kell, ha nincs tele`() {
        assertFalse(PetCareRules.isNeeded(CareAction.APPLE, PetNeeds.FULL))
        val hungry = PetNeeds.FULL.with(PetNeed.FOOD, 50f)
        assertTrue(PetCareRules.isNeeded(CareAction.APPLE, hungry))
        assertEquals(75f, PetCareRules.apply(CareAction.APPLE, hungry)[PetNeed.FOOD], 0.01f)
        assertEquals(100f, PetCareRules.apply(CareAction.SANDWICH, hungry.with(PetNeed.FOOD, 90f))[PetNeed.FOOD], 0.01f)
    }

    @Test
    fun `hangulatot a legalacsonyabb szukseglet erosen huzza le`() {
        assertEquals(100, PetCareRules.mood(PetNeeds.FULL))
        val oneEmpty = PetNeeds.FULL.with(PetNeed.FOOD, 0f)
        assertEquals(48, PetCareRules.mood(oneEmpty))
    }
}
