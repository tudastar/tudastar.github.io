package com.example.tudastar.data

import com.example.tudastar.data.local.SearchText
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A Kotlin SearchText.normalize ugyanazt adja-e, mint a tools/build_content_db.py normalize függvénye.
 * Ha eltérnének, a keresés az előre legyártott adatbázisban nem találná meg a kártyákat.
 */
class SearchTextSamplesTest {

    @Test
    fun `kotlin es python normalizalas egyezik`() {
        val stream = javaClass.classLoader!!.getResourceAsStream("normalization_samples.json")
        val samples = JSONObject(stream.bufferedReader(Charsets.UTF_8).readText())
        assertTrue(samples.length() > 1000)
        for (key in samples.keys()) {
            assertEquals("Eltérés: $key", samples.getString(key), SearchText.normalize(key))
        }
    }
}
