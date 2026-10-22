package com.example.tudastar.logic.progress

/**
 * Ismétlés Leitner-dobozokkal: a hibázott kérdés az 1. dobozba kerül.
 * Jó válasznál eggyel feljebb lép, és egyre ritkábban jön elő (1, 3, 7 nap múlva);
 * a 3. dobozból jó válasszal "megtanultnak" számít és kikerül. Rossz válasznál vissza az 1. dobozba.
 */
object ReviewRules {
    private val INTERVAL_DAYS = mapOf(1 to 1L, 2 to 3L, 3 to 7L)
    const val MAX_BOX = 3

    sealed interface Outcome {
        data object Learned : Outcome
        data class Reschedule(val box: Int, val dueDay: Long) : Outcome
    }

    fun afterAnswer(box: Int, correct: Boolean, today: Long): Outcome = when {
        !correct -> Outcome.Reschedule(1, today + INTERVAL_DAYS.getValue(1))
        box >= MAX_BOX -> Outcome.Learned
        else -> {
            val next = box + 1
            Outcome.Reschedule(next, today + INTERVAL_DAYS.getValue(next))
        }
    }
}
