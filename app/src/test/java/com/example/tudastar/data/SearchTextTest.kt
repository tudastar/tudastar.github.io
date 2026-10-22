package com.example.tudastar.data

import com.example.tudastar.data.local.SearchText
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchTextTest {

    @Test
    fun `ekezetek es nagybetuk eltunnek`() {
        assertEquals("matyas kiraly osi", SearchText.normalize("Mátyás KIRÁLY, Ősi"))
        assertEquals("tunderrozsa gyumolcs", SearchText.normalize("Tündérrózsa  gyümölcs!"))
    }

    @Test
    fun `hosszu ekezetes betuk is normalizalodnak`() {
        assertEquals("oouu", SearchText.normalize("őóűú"))
    }

    @Test
    fun `keresoszavak szetbontasa`() {
        assertEquals(listOf("alfold", "tisza"), SearchText.terms("  Alföld, Tisza  "))
        assertEquals(emptyList<String>(), SearchText.terms("  ?! "))
    }
}
