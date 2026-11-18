package com.example.tudastar.logic.games

/**
 * Betűvadász (akasztófa helyett lufikkal): a szó betűit kell kitalálni, minden rossz tipp kipukkaszt egy lufit.
 * Egy betű tippelése a szó összes azonos betűjét felfedi. A kettős betűket (SZ, CS...) betűnként kell tippelni.
 */
class LetterHuntRound(word: String, val maxLives: Int = 6) {

    val word: String = word.uppercase()

    private val guessed = mutableSetOf<Char>()

    val guessedLetters: Set<Char> get() = guessed

    val wrongGuesses: Int get() = guessed.count { it !in word }

    val livesLeft: Int get() = (maxLives - wrongGuesses).coerceAtLeast(0)

    val isWon: Boolean get() = word.all { !it.isLetter() || it in guessed }

    val isLost: Boolean get() = livesLeft == 0 && !isWon

    val isOver: Boolean get() = isWon || isLost

    /** A szó a még ki nem talált betűk helyén alávonással: "K _ _ É S". */
    fun masked(): String = word.map { if (!it.isLetter() || it in guessed) it else '_' }.joinToString(" ")

    /** Tipp. Igazat ad vissza, ha a betű szerepel a szóban. Már tippelt betű vagy vége után nem számít. */
    fun guess(letter: Char): Boolean {
        val c = letter.uppercaseChar()
        if (isOver || c in guessed) return c in word
        guessed += c
        return c in word
    }

    /** Csillag a szóért: megfejtve 1, plusz a megmaradt lufik fele (legfeljebb 3). */
    fun stars(): Int = if (isWon) (1 + livesLeft / 2).coerceAtMost(3) else 0

    companion object {
        /** A magyar ábécé betűi (a kettős betűk nélkül, azokat betűnként kell tippelni). */
        const val HUNGARIAN_KEYBOARD = "AÁBCDEÉFGHIÍJKLMNOÓÖŐPQRSTUÚÜŰVWXYZ"
    }
}
