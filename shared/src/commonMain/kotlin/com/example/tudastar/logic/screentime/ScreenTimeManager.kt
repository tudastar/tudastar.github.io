package com.example.tudastar.logic.screentime

import com.example.tudastar.platform.Platform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.tudastar.platform.HuDates
import com.example.tudastar.platform.Time
import com.example.tudastar.platform.plusDays

data class DailyUsage(
    val dateKey: String,
    val label: String,
    val seconds: Int
)

/**
 * Szülői képernyőidő és szemkímélő szünet-menedzser.
 * Segít a szülőknek egészséges keretek között tartani a digitális tanulást.
 *
 * Csak akkor számol, amikor az app előtérben van (a MainActivity RESUMED állapotában hívja a tickOneSecond-ot).
 */
class ScreenTimeManager(platform: Platform, prefsName: String = "tudastar_screentime") {

    private val prefs = platform.prefs(prefsName)

    // Napi limit percekben (0 = nincs limit)
    var dailyLimitMinutes: Int
        get() = prefs.getInt("daily_limit_minutes", 30)
        set(value) {
            prefs.edit().putInt("daily_limit_minutes", value).apply()
            checkLimit()
        }

    // Szünet emlékeztető percekben (pl. 15 vagy 20 perc)
    var breakIntervalMinutes: Int
        get() = prefs.getInt("break_interval_minutes", 15)
        set(value) = prefs.edit().putInt("break_interval_minutes", value).apply()

    private val _secondsSpentToday = MutableStateFlow(0)
    val secondsSpentToday: StateFlow<Int> = _secondsSpentToday.asStateFlow()

    private val _bonusMinutesToday = MutableStateFlow(0)
    val bonusMinutesToday: StateFlow<Int> = _bonusMinutesToday.asStateFlow()

    private val _isLimitReached = MutableStateFlow(false)
    val isLimitReached: StateFlow<Boolean> = _isLimitReached.asStateFlow()

    private val _shouldTakeBreak = MutableStateFlow(false)
    val shouldTakeBreak: StateFlow<Boolean> = _shouldTakeBreak.asStateFlow()

    private var sessionSeconds = 0
    private var currentDayKey = Time.dayKey()

    init {
        loadDay(currentDayKey)
    }

    private fun loadDay(key: String) {
        currentDayKey = key
        _secondsSpentToday.value = prefs.getInt("spent_$key", 0)
        _bonusMinutesToday.value = prefs.getInt("bonus_$key", 0)
        checkLimit()
    }

    /** Éjfélkor új napot kezd (ha az app nyitva maradt). */
    private fun rollOverIfNewDay() {
        val todayKey = Time.dayKey()
        if (todayKey != currentDayKey) {
            flush()
            loadDay(todayKey)
        }
    }

    fun tickOneSecond() {
        rollOverIfNewDay()
        sessionSeconds += 1
        _secondsSpentToday.value += 1

        // Helyi mentés 10 másodpercenként az I/O terhelés csökkentése érdekében
        if (_secondsSpentToday.value % 10 == 0) {
            flush()
        }

        checkLimit()
        checkBreak()
    }

    /** Azonnali mentés (pl. amikor az app háttérbe kerül). */
    fun flush() {
        prefs.edit().putInt("spent_$currentDayKey", _secondsSpentToday.value).apply()
    }

    /** A szülő ma plusz időt ad (a napi limit felett). */
    fun addBonusMinutesToday(minutes: Int) {
        rollOverIfNewDay()
        val newBonus = _bonusMinutesToday.value + minutes
        prefs.edit().putInt("bonus_$currentDayKey", newBonus).apply()
        _bonusMinutesToday.value = newBonus
        checkLimit()
    }

    /** A mai napra hátralévő idő másodpercben, vagy null, ha nincs limit. */
    fun remainingSecondsToday(): Int? {
        if (dailyLimitMinutes <= 0) return null
        val limitSec = (dailyLimitMinutes + _bonusMinutesToday.value) * 60
        return (limitSec - _secondsSpentToday.value).coerceAtLeast(0)
    }

    /** Az elmúlt napok használata (a mai nappal együtt), a legrégebbivel kezdve. */
    fun getRecentDays(days: Int = 7): List<DailyUsage> {
        val first = Time.today().plusDays(-(days - 1).toLong())
        return (0 until days).map {
            val date = first.plusDays(it.toLong())
            val key = date.toString()
            val seconds = if (key == currentDayKey) _secondsSpentToday.value else prefs.getInt("spent_$key", 0)
            DailyUsage(key, HuDates.shortWithWeekday(date), seconds)
        }
    }

    private fun checkLimit() {
        _isLimitReached.value = remainingSecondsToday() == 0
    }

    private fun checkBreak() {
        if (breakIntervalMinutes > 0) {
            val breakSec = breakIntervalMinutes * 60
            if (sessionSeconds >= breakSec) {
                _shouldTakeBreak.value = true
            }
        }
    }

    fun dismissBreak() {
        sessionSeconds = 0
        _shouldTakeBreak.value = false
    }
}
