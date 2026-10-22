package com.example.tudastar.logic.screentime

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Szülői képernyőidő és szemkímélő szünet-menedzser.
 * Segít a szülőknek egészséges keretek között tartani a digitális tanulást.
 */
class ScreenTimeManager(context: Context) {

    private val prefs = context.getSharedPreferences("tudastar_screentime", Context.MODE_PRIVATE)

    // Napi limit percekben (0 = nincs limit)
    var dailyLimitMinutes: Int
        get() = prefs.getInt("daily_limit_minutes", 30)
        set(value) = prefs.edit().putInt("daily_limit_minutes", value).apply()

    // Szünet emlékeztető percekben (pl. 15 vagy 20 perc)
    var breakIntervalMinutes: Int
        get() = prefs.getInt("break_interval_minutes", 15)
        set(value) = prefs.edit().putInt("break_interval_minutes", value).apply()

    private val _secondsSpentToday = MutableStateFlow(0)
    val secondsSpentToday: StateFlow<Int> = _secondsSpentToday.asStateFlow()

    private val _isLimitReached = MutableStateFlow(false)
    val isLimitReached: StateFlow<Boolean> = _isLimitReached.asStateFlow()

    private val _shouldTakeBreak = MutableStateFlow(false)
    val shouldTakeBreak: StateFlow<Boolean> = _shouldTakeBreak.asStateFlow()

    private var sessionSeconds = 0

    init {
        loadTodaySeconds()
    }

    private fun getTodayKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    private fun loadTodaySeconds() {
        val todayKey = getTodayKey()
        val saved = prefs.getInt("spent_$todayKey", 0)
        _secondsSpentToday.value = saved
        checkLimit()
    }

    fun tickOneSecond() {
        sessionSeconds += 1
        _secondsSpentToday.value += 1

        // Helyi mentés 10 másodpercenként az I/O terhelés csökkentése érdekében
        if (_secondsSpentToday.value % 10 == 0) {
            val todayKey = getTodayKey()
            prefs.edit().putInt("spent_$todayKey", _secondsSpentToday.value).apply()
        }

        checkLimit()
        checkBreak()
    }

    private fun checkLimit() {
        if (dailyLimitMinutes > 0) {
            val limitSec = dailyLimitMinutes * 60
            _isLimitReached.value = _secondsSpentToday.value >= limitSec
        } else {
            _isLimitReached.value = false
        }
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
