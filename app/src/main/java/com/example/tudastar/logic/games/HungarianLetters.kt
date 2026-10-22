package com.example.tudastar.logic.games

import kotlin.random.Random

/**
 * Magyar szavak betűkre bontása a szókirakóhoz: a kettős és hármas betűk (CS, DZ, DZS, GY, LY, NY, SZ, TY, ZS)
 * egy lapkára kerülnek. Balról jobbra, mohón bont (a ritka kétértelmű szavaknál, pl. "község", ez eltérhet
 * a helyesírási elválasztástól, de a játékot nem zavarja: a kirakott szó betűsora így is egyezik).
 */
object HungarianLetters {
    private val MULTI_LETTERS = listOf("DZS", "CS", "DZ", "GY", "LY", "NY", "SZ", "TY", "ZS")

    fun split(word: String, lang: String = "hu"): List<String> {
        val upper = word.uppercase()
        if (lang != "hu") return upper.map { it.toString() }
        val letters = mutableListOf<String>()
        var i = 0
        while (i < upper.length) {
            val multi = MULTI_LETTERS.firstOrNull { upper.startsWith(it, i) }
            if (multi != null) {
                letters += multi
                i += multi.length
            } else {
                letters += upper[i].toString()
                i++
            }
        }
        return letters
    }

    /** Megkevert lapkák; ha a keverés véletlenül az eredeti sorrendet adná, újrakever (rövid szavaknál számít). */
    fun scrambled(letters: List<String>, random: Random = Random.Default): List<String> {
        if (letters.size < 2 || letters.toSet().size < 2) return letters
        var result: List<String>
        do {
            result = letters.shuffled(random)
        } while (result == letters)
        return result
    }
}
