package com.example.tudastar.logic.games

import kotlin.random.Random

data class MathTask(
    val text: String,
    val answer: Int,
    val unit: String = ""
)

/**
 * Fejszámolós feladatok 4. osztályos szinten: szorzótábla, bennfoglalás, 10-zel/100-zal szorzás,
 * kerek számok összeadása és kivonása 10 000-ig, mértékváltás és kerekítés.
 */
object MentalMathGenerator {

    private data class Conversion(val from: String, val to: String, val factor: Int, val maxValue: Int)

    private val conversions = listOf(
        Conversion("km", "m", 1000, 9),
        Conversion("m", "cm", 100, 9),
        Conversion("dm", "cm", 10, 20),
        Conversion("kg", "dkg", 100, 9),
        Conversion("dkg", "g", 10, 30),
        Conversion("t", "kg", 1000, 5),
        Conversion("l", "dl", 10, 20),
        Conversion("hl", "l", 100, 9),
        Conversion("óra", "perc", 60, 5),
        Conversion("perc", "másodperc", 60, 5)
    )

    const val TASK_TYPES = 7

    fun generate(count: Int = 10, random: Random = Random.Default): List<MathTask> =
        List(count) { task(random.nextInt(TASK_TYPES), random) }

    fun task(type: Int, random: Random): MathTask = when (type) {
        0 -> {
            val a = random.nextInt(2, 11)
            val b = random.nextInt(2, 11)
            MathTask("$a · $b = ?", a * b)
        }
        1 -> {
            val b = random.nextInt(2, 11)
            val q = random.nextInt(2, 11)
            MathTask("${b * q} : $b = ?", q)
        }
        2 -> {
            val n = random.nextInt(2, 100)
            val m = listOf(10, 100, 1000).random(random)
            if (n * m > 10_000) MathTask("$n · 10 = ?", n * 10) else MathTask("$n · $m = ?", n * m)
        }
        3 -> {
            val a = random.nextInt(10, 81) * 100
            val b = random.nextInt(1, 20) * 100
            MathTask("$a + $b = ?", a + b)
        }
        4 -> {
            val a = random.nextInt(20, 100) * 100
            val b = random.nextInt(1, a / 100) * 100
            MathTask("$a − $b = ?", a - b)
        }
        5 -> {
            val c = conversions.random(random)
            val v = random.nextInt(1, c.maxValue + 1)
            MathTask("$v ${c.from} = ? ${c.to}", v * c.factor, c.to)
        }
        else -> {
            val n = random.nextInt(1001, 10_000)
            if (random.nextBoolean()) {
                MathTask("Kerekítsd tízesre: $n", roundTo(n, 10))
            } else {
                MathTask("Kerekítsd százasra: $n", roundTo(n, 100))
            }
        }
    }

    /** Iskolai kerekítés: 0–4 lefelé, 5–9 felfelé. */
    fun roundTo(n: Int, step: Int): Int = ((n + step / 2) / step) * step
}
