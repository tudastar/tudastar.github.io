package com.example.tudastar.platform

import com.example.tudastar.logic.parent.ParentSettings
import com.example.tudastar.util.json.JSONArray
import com.example.tudastar.util.json.JSONObject
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Calendar
import java.util.Locale
import kotlin.random.Random

/**
 * A közös (Android + böngésző) kód platformfüggetlen pótlásai pontosan ugyanazt adják-e,
 * mint a korábban használt Java API-k – így a meglévő telefonos adatok (PIN, mentések) változatlanul érvényesek.
 */
class MultiplatformCompatTest {

    @Test
    fun `sha256 bajtra egyezik a MessageDigesttel`() {
        val random = Random(42)
        for (len in (0..200) + listOf(1000, 4096, 10_000)) {
            val data = random.nextBytes(len)
            val expected = MessageDigest.getInstance("SHA-256").digest(data)
            val actual = Sha256().also { it.update(data) }.digest()
            assertTrue("hossz: $len", expected.contentEquals(actual))
        }
        // Darabolt frissítés ugyanazt adja
        val data = random.nextBytes(777)
        val chunked = Sha256().also { h -> data.toList().chunked(61).forEach { h.update(it.toByteArray()) } }.digest()
        assertTrue(MessageDigest.getInstance("SHA-256").digest(data).contentEquals(chunked))
    }

    @Test
    fun `a PIN-hash egyezik a korabbi Java-valtozattal`() {
        fun legacyHash(salt: ByteArray, pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(salt)
            digest.update(pin.toByteArray(Charsets.UTF_8))
            return Base64.getEncoder().encodeToString(digest.digest())
        }
        val random = Random(7)
        repeat(50) {
            val salt = random.nextBytes(16)
            val pin = (1..4).map { random.nextInt(10) }.joinToString("")
            assertEquals(legacyHash(salt, pin), ParentSettings.hash(salt, pin))
        }
    }

    @Test
    fun `biztonsagos veletlen bajtok`() {
        val a = secureRandomBytes(16)
        val b = secureRandomBytes(16)
        assertEquals(16, a.size)
        assertTrue(!a.contentEquals(b))
    }

    @Test
    fun `magyar datumformak egyeznek a Java magyar locale-javal`() {
        val hu = Locale.forLanguageTag("hu-HU")
        val cal = Calendar.getInstance()
        var date = LocalDate(2026, 1, 1)
        repeat(400) {
            cal.clear()
            cal.set(date.year, date.month.ordinal, date.day)
            assertEquals(SimpleDateFormat("yyyy. MMMM d.", hu).format(cal.time), HuDates.long(date))
            assertEquals(SimpleDateFormat("MMM d. (EEE)", hu).format(cal.time), HuDates.shortWithWeekday(date))
            date = date.plusDays(1)
        }
    }

    @Test
    fun `egy tizedesjegy magyar formaban`() {
        val hu = Locale.forLanguageTag("hu-HU")
        for (v in listOf(0.15, 1.0, 1.25, 2.35, 3.333, 3.75, 4.449, 4.45, 4.96, 5.0)) {
            assertEquals(String.format(hu, "%.1f", v), formatOneDecimal(v))
        }
    }

    @Test
    fun `json reteg az org-json viselkedeset koveti`() {
        val o = JSONObject("""{"a":1,"b":"x","c":[1,2,{"d":true}],"e":null,"f":2.5,"big":12345678901}""")
        assertEquals(1, o.getInt("a"))
        assertEquals("x", o.optString("b"))
        assertEquals("", o.optString("nincs"))
        assertEquals(7, o.optInt("nincs", 7))
        assertTrue(o.isNull("e"))
        assertEquals(2.5, o.getDouble("f"), 0.0)
        assertEquals(12345678901L, o.getLong("big"))
        assertTrue(o.getJSONArray("c").getJSONObject(2).getBoolean("d"))
        assertEquals(listOf("a", "b", "c", "e", "f", "big"), o.keys().asSequence().toList())

        // Oda-vissza alakítás és az org.json-nal való kölcsönös olvashatóság
        val built = JSONObject().put("s", "árvíztűrő \"tükör\"\n").put("n", 3).put("arr", JSONArray(listOf("p", "q"))).put("nul", null)
        val viaOrgJson = org.json.JSONObject(built.toString())
        assertEquals("árvíztűrő \"tükör\"\n", viaOrgJson.getString("s"))
        assertEquals(3, viaOrgJson.getInt("n"))
        assertTrue(!viaOrgJson.has("nul"))
        val back = JSONObject(viaOrgJson.toString())
        assertEquals("q", back.getJSONArray("arr").getString(1))
    }
}
