package com.example.tudastar.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

/**
 * Ellenőrzi, hogy az előre legyártott tartalomadatbázis (assets/db) a jelenlegi JSON-tananyagból készült.
 * Ha elbukik: futtasd a projekt gyökeréből: python tools/build_content_db.py
 */
class ContentDbUpToDateTest {

    private val assets = File("src/main/assets")

    private fun contentHash(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        for (dir in listOf("content", "content_2felev")) {
            val files = File(assets, dir).listFiles { f -> f.name.endsWith(".json") }.orEmpty().sortedBy { it.name }
            for (file in files) {
                digest.update("$dir/${file.name}\n".toByteArray(Charsets.UTF_8))
                val text = file.readBytes().toString(Charsets.ISO_8859_1).replace("\r\n", "\n")
                digest.update(text.toByteArray(Charsets.ISO_8859_1))
                digest.update("\n".toByteArray(Charsets.UTF_8))
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    @Test
    fun `a tartalomadatbazis naprakesz`() {
        val manifestFile = File(assets, "db/content_manifest.json")
        assertTrue("Hiányzik az assets/db/content_manifest.json – futtasd: python tools/build_content_db.py", manifestFile.exists())
        assertTrue("Hiányzik az assets/db/content.db – futtasd: python tools/build_content_db.py", File(assets, "db/content.db").exists())
        val manifestHash = JSONObject(manifestFile.readText()).getString("contentHash")
        assertEquals(
            "A JSON-tananyag változott, de a tartalomadatbázis nem – futtasd: python tools/build_content_db.py",
            manifestHash,
            contentHash()
        )
    }
}
