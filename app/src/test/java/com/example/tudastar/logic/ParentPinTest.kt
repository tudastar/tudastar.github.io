package com.example.tudastar.logic

import com.example.tudastar.logic.parent.ParentSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentPinTest {

    @Test
    fun `pin formatum`() {
        assertTrue(ParentSettings.isValidPin("0427"))
        assertFalse(ParentSettings.isValidPin("123"))
        assertFalse(ParentSettings.isValidPin("12a4"))
        assertFalse(ParentSettings.isValidPin("12345"))
    }

    @Test
    fun `a hash sozott es determinisztikus`() {
        val salt1 = ByteArray(16) { 1 }
        val salt2 = ByteArray(16) { 2 }
        assertEquals(ParentSettings.hash(salt1, "1234"), ParentSettings.hash(salt1, "1234"))
        assertNotEquals(ParentSettings.hash(salt1, "1234"), ParentSettings.hash(salt2, "1234"))
        assertNotEquals("1234", ParentSettings.hash(salt1, "1234"))
    }
}
