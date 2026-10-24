package com.example.tudastar.logic.progress

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DailyQuestState(
    val dayKey: String,
    val cardsRead: Int,
    val quizzesDone: Int,
    val gamesPlayed: Int,
    val bonusClaimed: Boolean,
    val streakDays: Int,
    val gameStarsToday: Int = 0
) {
    val cardsGoalDone: Boolean get() = cardsRead >= DailyQuestRules.CARDS_GOAL
    val quizGoalDone: Boolean get() = quizzesDone >= DailyQuestRules.QUIZ_GOAL
    val gameGoalDone: Boolean get() = gamesPlayed >= DailyQuestRules.GAME_GOAL
    val isComplete: Boolean get() = cardsGoalDone && quizGoalDone && gameGoalDone

    /** Tanult-e ma bármit (az esti emlékeztető ez alapján szól vagy hallgat). */
    val learnedToday: Boolean get() = cardsRead + quizzesDone + gamesPlayed > 0
}

object DailyQuestRules {
    const val CARDS_GOAL = 2
    const val QUIZ_GOAL = 1
    const val GAME_GOAL = 1
    const val BONUS_STARS = 20
    const val BONUS_XP = 20

    /** Játékokból naponta legfeljebb ennyi csillag gyűjthető (hogy a tanulás érjen többet). */
    const val DAILY_GAME_STAR_CAP = 60

    /** A kért játékcsillagból ennyi adható még ma. */
    fun allowedGameStars(alreadyToday: Int, requested: Int): Int =
        requested.coerceAtLeast(0).coerceAtMost((DAILY_GAME_STAR_CAP - alreadyToday).coerceAtLeast(0))

    /** Napi sorozat: ha tegnap is teljesült a küldetés, folytatódik, különben újraindul. */
    fun nextStreak(previousStreak: Int, lastCompletedDay: String?, yesterday: String): Int =
        if (lastCompletedDay == yesterday) previousStreak + 1 else 1
}

/**
 * Napi küldetés: 2 új kártya + 1 kvíz/próbateszt + 1 játék. Teljesítéskor egyszer napi bónusz jár,
 * és nő a napi sorozat (streak).
 */
class DailyQuestManager(context: Context, prefsName: String = "tudastar_daily") {

    private val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<DailyQuestState> = _state.asStateFlow()

    private fun dayKey(offsetDays: Int = 0): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun load(): DailyQuestState {
        val today = dayKey()
        val sameDay = prefs.getString("day", null) == today
        val lastCompleted = prefs.getString("last_completed_day", null)
        val streakAlive = lastCompleted == today || lastCompleted == dayKey(-1)
        return DailyQuestState(
            dayKey = today,
            cardsRead = if (sameDay) prefs.getInt("cards", 0) else 0,
            quizzesDone = if (sameDay) prefs.getInt("quizzes", 0) else 0,
            gamesPlayed = if (sameDay) prefs.getInt("games", 0) else 0,
            bonusClaimed = sameDay && prefs.getBoolean("claimed", false),
            streakDays = if (streakAlive) prefs.getInt("streak", 0) else 0,
            gameStarsToday = if (sameDay) prefs.getInt("game_stars", 0) else 0
        )
    }

    /** Napváltáskor (ha az app nyitva maradt) a számlálók nulláról indulnak. */
    private fun current(): DailyQuestState {
        val s = _state.value
        return if (s.dayKey == dayKey()) s else load().also { _state.value = it }
    }

    private fun save(s: DailyQuestState) {
        prefs.edit()
            .putString("day", s.dayKey)
            .putInt("cards", s.cardsRead)
            .putInt("quizzes", s.quizzesDone)
            .putInt("games", s.gamesPlayed)
            .putBoolean("claimed", s.bonusClaimed)
            .putInt("game_stars", s.gameStarsToday)
            .apply()
        _state.value = s
    }

    fun onCardRead() = save(current().let { it.copy(cardsRead = it.cardsRead + 1) })

    fun onQuizDone() = save(current().let { it.copy(quizzesDone = it.quizzesDone + 1) })

    fun onGamePlayed() = save(current().let { it.copy(gamesPlayed = it.gamesPlayed + 1) })

    /** A napi határon belül adható játékcsillag (és le is foglalja). */
    fun takeGameStars(requested: Int): Int {
        val s = current()
        val allowed = DailyQuestRules.allowedGameStars(s.gameStarsToday, requested)
        if (allowed > 0) save(s.copy(gameStarsToday = s.gameStarsToday + allowed))
        return allowed
    }

    /** Ha a küldetés most teljesült először ma, lezárja és igazat ad vissza (ekkor jár a bónusz). */
    fun claimIfComplete(): Boolean {
        val s = current()
        if (!s.isComplete || s.bonusClaimed) return false
        val streak = DailyQuestRules.nextStreak(
            previousStreak = prefs.getInt("streak", 0),
            lastCompletedDay = prefs.getString("last_completed_day", null),
            yesterday = dayKey(-1)
        )
        prefs.edit().putInt("streak", streak).putString("last_completed_day", s.dayKey).apply()
        save(s.copy(bonusClaimed = true, streakDays = streak))
        return true
    }

    fun learnedToday(): Boolean = current().learnedToday
}
