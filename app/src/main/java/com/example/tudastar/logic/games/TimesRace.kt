package com.example.tudastar.logic.games

import kotlin.random.Random

/** Szorzótábla-verseny: a gyerek és a pajtás egymás ellen, a pajtás tempója választható. */
object TimesRace {
    const val GOAL = 15
    const val WIN_STARS = 12
    const val LOSE_STARS = 4

    enum class Level(val label: String, val icon: String, val meanMillis: Long, val accuracy: Double) {
        CALM("Kényelmes tempó", "🐢", 6_000, 0.8),
        NORMAL("Közepes tempó", "🐇", 4_200, 0.85),
        FAST("Villámgyors", "🚀", 2_900, 0.9)
    }

    data class Task(val a: Int, val b: Int) {
        val answer: Int get() = a * b
        val text: String get() = "$a × $b = ?"
    }

    /** Új feladat 2–10 között (az előzővel nem egyezik). */
    fun task(random: Random = Random.Default, previous: Task? = null): Task {
        while (true) {
            val t = Task(random.nextInt(2, 11), random.nextInt(2, 11))
            if (t != previous) return t
        }
    }

    /** A pajtás "gondolkodási ideje": az átlag ±35%. */
    fun petDelayMillis(level: Level, random: Random = Random.Default): Long =
        (level.meanMillis * (0.65 + random.nextDouble() * 0.7)).toLong()

    fun petAnswersRight(level: Level, random: Random = Random.Default): Boolean = random.nextDouble() < level.accuracy

    fun stars(won: Boolean): Int = if (won) WIN_STARS else LOSE_STARS
}
