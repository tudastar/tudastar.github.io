package com.example.tudastar.logic.badges

import com.example.tudastar.platform.Time
import com.example.tudastar.platform.Platform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.tudastar.platform.minusDays
import kotlinx.datetime.LocalDate

/** Számlált tevékenységek (kitüntetésekhez és a heti összefoglalóhoz). */
enum class BadgeStat(val label: String) {
    CARDS_READ("elolvasott kártya"),
    QUIZZES("kitöltött kvíz"),
    PERFECT_QUIZ("hibátlan kvíz"),
    GAMES("lejátszott játék"),
    QUESTS("teljesített napi küldetés"),
    STARS("gyűjtött csillag"),
    CARE("gondoskodás a pajtásról"),
    TEACH("pajtásnak tanított kártya"),
    CUSTOM_CARD("saját kártya"),
    SPELLING("helyesírás-detektív helyes válasz"),
    PUZZLE("napi rejtvény"),
    MAP("térképes találat"),

    // "Legjobb érték" jellegű statisztikák (nem összeadódnak, a maximum számít)
    STREAK("napos sorozat"),
    PET_LEVEL("pajtásszint"),
    TOPICS("felfedezett téma")
}

data class Badge(
    val id: String,
    val icon: String,
    val name: String,
    val description: String,
    val stat: BadgeStat,
    val threshold: Int
)

object BadgeCatalog {
    const val BONUS_STARS = 10

    val all = listOf(
        Badge("read_1", "📖", "Első lépés", "Elolvastad az első kártyádat", BadgeStat.CARDS_READ, 1),
        Badge("read_25", "📚", "Könyvmoly", "25 kártyát olvastál el", BadgeStat.CARDS_READ, 25),
        Badge("read_100", "🦉", "Bölcs bagoly", "100 kártyát olvastál el", BadgeStat.CARDS_READ, 100),
        Badge("read_250", "🏛️", "Tudástár-mester", "250 kártyát olvastál el", BadgeStat.CARDS_READ, 250),
        Badge("quiz_10", "✏️", "Kvízbajnok", "10 kvízt töltöttél ki", BadgeStat.QUIZZES, 10),
        Badge("quiz_50", "🎓", "Kvízprofesszor", "50 kvízt töltöttél ki", BadgeStat.QUIZZES, 50),
        Badge("perfect_1", "💯", "Hibátlan!", "Egy kvízt hiba nélkül oldottál meg", BadgeStat.PERFECT_QUIZ, 1),
        Badge("perfect_10", "🌟", "Tökéletes tízes", "10 hibátlan kvíz", BadgeStat.PERFECT_QUIZ, 10),
        Badge("games_10", "🎮", "Játékos elme", "10 játékot játszottál", BadgeStat.GAMES, 10),
        Badge("games_50", "🕹️", "Játékmester", "50 játékot játszottál", BadgeStat.GAMES, 50),
        Badge("quest_1", "🏅", "Küldetés teljesítve", "Teljesítetted az első napi küldetést", BadgeStat.QUESTS, 1),
        Badge("quest_20", "🎖️", "Kitartó felfedező", "20 napi küldetés", BadgeStat.QUESTS, 20),
        Badge("streak_3", "🔥", "Háromnapos tűz", "3 nap egymás után tanultál", BadgeStat.STREAK, 3),
        Badge("streak_7", "☄️", "Egy teljes hét", "7 nap egymás után tanultál", BadgeStat.STREAK, 7),
        Badge("streak_30", "🌋", "Hónapnyi lendület", "30 nap egymás után tanultál", BadgeStat.STREAK, 30),
        Badge("stars_500", "⭐", "Csillaggyűjtő", "500 csillagot gyűjtöttél", BadgeStat.STARS, 500),
        Badge("stars_2000", "🌠", "Csillagszóró", "2000 csillagot gyűjtöttél", BadgeStat.STARS, 2000),
        Badge("care_20", "💕", "Gondos gazdi", "20-szor gondoskodtál a pajtásodról", BadgeStat.CARE, 20),
        Badge("care_100", "🏡", "Legjobb barát", "100-szor gondoskodtál a pajtásodról", BadgeStat.CARE, 100),
        Badge("pet_5", "🐣", "Növekvő pajtás", "A pajtásod elérte az 5. szintet", BadgeStat.PET_LEVEL, 5),
        Badge("pet_10", "🦚", "Pompás pajtás", "A pajtásod elérte a 10. szintet", BadgeStat.PET_LEVEL, 10),
        Badge("teach_5", "🧑‍🏫", "Kis tanító", "5 kártyát tanítottál meg a pajtásodnak", BadgeStat.TEACH, 5),
        Badge("custom_1", "✍️", "Szerző", "Írtál egy saját kártyát", BadgeStat.CUSTOM_CARD, 1),
        Badge("spelling_50", "🔍", "Helyesírás-detektív", "50 helyes válasz a detektív játékban", BadgeStat.SPELLING, 50),
        Badge("puzzle_7", "🧩", "Rejtvényfejtő", "7 napi rejtvényt fejtettél meg", BadgeStat.PUZZLE, 7),
        Badge("map_50", "🗺️", "Térképész", "50 helyes találat a térképen", BadgeStat.MAP, 50),
        Badge("topics_5", "🧭", "Sokoldalú", "5 különböző témában olvastál", BadgeStat.TOPICS, 5),
        Badge("topics_10", "🌍", "Világjáró", "10 különböző témában olvastál", BadgeStat.TOPICS, 10)
    )

    /** Az adott értékekkel újonnan megszerzett kitüntetések. */
    fun newlyEarned(values: Map<BadgeStat, Int>, alreadyEarned: Set<String>): List<Badge> =
        all.filter { it.id !in alreadyEarned && (values[it.stat] ?: 0) >= it.threshold }

    /** A következő elérhető kitüntetés egy statisztikában (haladásjelzéshez). */
    fun next(stat: BadgeStat, earned: Set<String>): Badge? =
        all.filter { it.stat == stat && it.id !in earned }.minByOrNull { it.threshold }
}

/** Heti összesítés (gyereknek és szülőnek). */
data class WeekSummary(val days: List<LocalDate>, val totals: Map<BadgeStat, Int>, val activeDays: Int) {
    operator fun get(stat: BadgeStat): Int = totals[stat] ?: 0
}

/**
 * Kitüntetések és tevékenységnapló (profilonként). Minden számláló összesítve és naponként is tárolódik,
 * így a heti összefoglaló is ebből készül.
 */
class BadgeManager(platform: Platform, prefsName: String = "tudastar_badges") {

    private val prefs = platform.prefs(prefsName)

    private val _earned = MutableStateFlow(prefs.getStringSet("earned", emptySet())?.toSet() ?: emptySet())
    val earned: StateFlow<Set<String>> = _earned.asStateFlow()

    fun value(stat: BadgeStat): Int = prefs.getInt("total_${stat.name}", 0)

    fun values(): Map<BadgeStat, Int> = BadgeStat.entries.associateWith { value(it) }

    fun earnedAt(id: String): Long = prefs.getLong("at_$id", 0L)

    /** Számláló növelése (az aznapi naplóba is). */
    fun record(stat: BadgeStat, amount: Int = 1) {
        if (amount <= 0) return
        val dayKey = "day_${Time.today()}_${stat.name}"
        prefs.edit()
            .putInt("total_${stat.name}", value(stat) + amount)
            .putInt(dayKey, prefs.getInt(dayKey, 0) + amount)
            .apply()
    }

    /**
     * Egyszeri visszamenőleges beszámítás: a kitüntetések bevezetése előtti haladás (elolvasott kártyák,
     * kvízek, csillagok) is számít. A napi naplóba nem kerül (a heti összefoglalót nem torzítja).
     */
    fun backfillOnce(cardsRead: Int, quizzes: Int, totalStars: Int, topics: Collection<String>) {
        if (prefs.getBoolean("backfilled", false)) return
        recordMax(BadgeStat.CARDS_READ, cardsRead)
        recordMax(BadgeStat.QUIZZES, quizzes)
        recordMax(BadgeStat.STARS, totalStars)
        topics.forEach { recordTopic(it) }
        prefs.edit().putBoolean("backfilled", true).apply()
    }

    /** Témakör felfedezése (a különböző témák száma kitüntetést ér). */
    fun recordTopic(topic: String) {
        val topics = (prefs.getStringSet("topics", emptySet()) ?: emptySet()) + topic
        prefs.edit().putStringSet("topics", topics).apply()
        recordMax(BadgeStat.TOPICS, topics.size)
    }

    /** "Legjobb érték" frissítése (sorozat, pajtásszint, témák száma). */
    fun recordMax(stat: BadgeStat, value: Int) {
        if (value > value(stat)) prefs.edit().putInt("total_${stat.name}", value).apply()
    }

    /** Új kitüntetések kiosztása; a visszaadott listáért bónuszcsillag jár. */
    fun checkNew(): List<Badge> {
        val new = BadgeCatalog.newlyEarned(values(), _earned.value)
        if (new.isEmpty()) return emptyList()
        val now = Time.nowMillis()
        val all = _earned.value + new.map { it.id }
        prefs.edit().putStringSet("earned", all).apply {
            new.forEach { putLong("at_${it.id}", now) }
        }.apply()
        _earned.value = all
        return new
    }

    /** Az utolsó 7 nap (ma is) összesítése; `weeksAgo` = 1 az előző hét. */
    fun week(weeksAgo: Int = 0): WeekSummary {
        val end = Time.today().minusDays(7L * weeksAgo)
        val days = (6 downTo 0).map { end.minusDays(it.toLong()) }
        val totals = BadgeStat.entries.associateWith { stat ->
            days.sumOf { prefs.getInt("day_${it}_${stat.name}", 0) }
        }
        val active = days.count { day ->
            listOf(BadgeStat.CARDS_READ, BadgeStat.QUIZZES, BadgeStat.GAMES).any { prefs.getInt("day_${day}_${it.name}", 0) > 0 }
        }
        return WeekSummary(days, totals, active)
    }

    /** Egy nap egy statisztikája (heti oszlopdiagramhoz). */
    fun day(date: LocalDate, stat: BadgeStat): Int = prefs.getInt("day_${date}_${stat.name}", 0)
}
