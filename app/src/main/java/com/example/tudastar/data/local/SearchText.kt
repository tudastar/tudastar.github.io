package com.example.tudastar.data.local

import java.text.Normalizer

/**
 * Ékezet- és kisbetű-független keresőszöveg előállítása.
 * "Mátyás KIRÁLY, Ősi" -> "matyas kiraly osi", így a "matyas" keresés is megtalálja a "Mátyás"-t.
 *
 * A magyar (és gyakori nyugat-európai) ékezetes betűket táblából cseréli, mert a karakterenkénti
 * ICU-hívások (Normalizer, Character.getType) az első indításkori ~1000 kártyás indexelést
 * debug buildben több tíz másodpercre lassították. A ritka egyéb betűkre marad a Normalizer.
 */
object SearchText {

    private const val ACCENTED = "áàâäãåéèêëíìîïóòôöõőúùûüűýÿçñ"
    private const val PLAIN    = "aaaaaaeeeeiiiioooooouuuuuyycn"

    fun normalize(text: String): String {
        val sb = StringBuilder(text.length)
        var pendingSpace = false
        for (raw in text) {
            val ch = raw.lowercaseChar()
            val mapped: Char? = when {
                ch in 'a'..'z' || ch in '0'..'9' -> ch
                ch.code < 128 -> null
                else -> {
                    val i = ACCENTED.indexOf(ch)
                    when {
                        i >= 0 -> PLAIN[i]
                        Character.isLetterOrDigit(ch) -> stripRare(ch)
                        else -> null
                    }
                }
            }
            if (mapped == null) {
                pendingSpace = true
            } else {
                if (pendingSpace && sb.isNotEmpty()) sb.append(' ')
                pendingSpace = false
                sb.append(mapped)
            }
        }
        return sb.toString()
    }

    private fun stripRare(ch: Char): Char {
        val decomposed = Normalizer.normalize(ch.toString(), Normalizer.Form.NFD)
        return decomposed.firstOrNull() ?: ch
    }

    /** A keresőkifejezés szavai, normalizálva (üres szavak nélkül). */
    fun terms(query: String): List<String> =
        normalize(query).split(' ').filter { it.isNotBlank() }
}
