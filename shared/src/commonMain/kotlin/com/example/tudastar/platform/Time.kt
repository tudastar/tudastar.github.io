package com.example.tudastar.platform

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.math.roundToLong

/** Idő és dátum közös kódban (a java.time / SimpleDateFormat / Calendar helyett). */
object Time {
    fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

    fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

    /** "yyyy-MM-dd" alakú napkulcs, a mai naptól [offsetDays] nappal eltolva. */
    fun dayKey(offsetDays: Int = 0): String = today().plusDays(offsetDays.toLong()).toString()

    /** A mai nap sorszáma 1970-01-01 óta (java.time LocalDate.toEpochDay megfelelője). */
    fun todayEpochDay(): Long = today().toEpochDays().toLong()

    fun localDateTime(millis: Long): LocalDateTime =
        Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault())
}

fun LocalDate.plusDays(days: Long): LocalDate = plus(DatePeriod(days = days.toInt()))
fun LocalDate.minusDays(days: Long): LocalDate = minus(DatePeriod(days = days.toInt()))

/** Magyar dátumformák (a java.text magyar locale-jának kimenetével egyezően). */
object HuDates {
    private val MONTHS = listOf(
        "január", "február", "március", "április", "május", "június",
        "július", "augusztus", "szeptember", "október", "november", "december"
    )
    private val MONTHS_SHORT = listOf("jan.", "febr.", "márc.", "ápr.", "máj.", "jún.", "júl.", "aug.", "szept.", "okt.", "nov.", "dec.")

    /** Rövid napnév: H, K, Sze, Cs, P, Szo, V. */
    fun weekdayShort(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "H"
        DayOfWeek.TUESDAY -> "K"
        DayOfWeek.WEDNESDAY -> "Sze"
        DayOfWeek.THURSDAY -> "Cs"
        DayOfWeek.FRIDAY -> "P"
        DayOfWeek.SATURDAY -> "Szo"
        DayOfWeek.SUNDAY -> "V"
    }

    private fun two(n: Int) = n.toString().padStart(2, '0')

    /** "2026. november 18." */
    fun long(date: LocalDate): String = "${date.year}. ${MONTHS[date.month.number - 1]} ${date.day}."

    /** "nov. 18. (Sze)" */
    fun shortWithWeekday(date: LocalDate): String =
        "${MONTHS_SHORT[date.month.number - 1]} ${date.day}. (${weekdayShort(date.dayOfWeek)})"

    /** "nov. 18. 14:05" */
    fun shortDateTime(millis: Long): String {
        val t = Time.localDateTime(millis)
        return "${MONTHS_SHORT[t.month.number - 1]} ${t.day}. ${two(t.hour)}:${two(t.minute)}"
    }
}

/**
 * Egy tizedesjegyre kerekített szám magyar tizedesvesszővel ("4,5"), a Java String.format("%.1f")
 * kerekítésével (fél felfelé; a lebegőpontos hiba előbb 9 tizedesre simítva, pl. 0,15 → 0,2).
 */
fun formatOneDecimal(value: Double): String {
    val scaled = kotlin.math.abs(value) * 10
    val smoothed = (scaled * 1e9).roundToLong() / 1e9
    val tenths = kotlin.math.floor(smoothed + 0.5).toLong()
    val sign = if (value < 0 && tenths != 0L) "-" else ""
    return "$sign${tenths / 10},${tenths % 10}"
}
