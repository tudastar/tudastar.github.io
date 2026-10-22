package com.example.tudastar.logic.companion

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit

data class WardrobeItem(
    val id: String,
    val name: String,
    val icon: String,
    val category: String, // "HAT", "GLASSES", "ACCESSORY"
    val priceStars: Int,
    val description: String
)

object PetWardrobeCatalog {
    val items = listOf(
        // FEJFEDŐK
        WardrobeItem("hat_bow", "Rózsaszín Masni", "🎀", "HAT", 15, "Cuki masni a mindennapokra"),
        WardrobeItem("hat_cap", "Sportos Sapka", "🧢", "HAT", 20, "Hátrafelé fordított laza sapka"),
        WardrobeItem("hat_wizard", "Varázslósüveg", "🧙‍♀️", "HAT", 30, "Csillagokkal díszített süveg"),
        WardrobeItem("hat_astro", "Űrhajós Sisak", "🧑‍🚀", "HAT", 40, "Üvegrostos sisak az űrkutatáshoz"),
        WardrobeItem("hat_crown", "Királyi Korona", "👑", "HAT", 50, "Aranykorona drágakövekkel"),

        // SZEMÜVEGEK
        WardrobeItem("glass_prof", "Bölcs Szemüveg", "👓", "GLASSES", 25, "Kerek szemüveg a komoly olvasáshoz"),
        WardrobeItem("glass_cool", "Vagány Napszemüveg", "😎", "GLASSES", 25, "Fekete lencsés napszemüveg"),
        WardrobeItem("glass_heart", "Szívecskés Szemüveg", "💖", "GLASSES", 35, "Rózsaszín szívalakú divatszemüveg"),

        // KIEGÉSZÍTŐK
        WardrobeItem("acc_flower", "Vadvirág Csokor", "🌺", "ACCESSORY", 15, "Illatos mezei virágok"),
        WardrobeItem("acc_book", "Aranylexikon", "📚", "ACCESSORY", 20, "A tudás vastag könyve"),
        WardrobeItem("acc_medal", "Bajnoki Aranyérem", "🥇", "ACCESSORY", 30, "Csillogó első helyezett medál"),
        WardrobeItem("acc_wand", "Csillagpálca", "✨", "ACCESSORY", 40, "Varázslatos szikrákat szóró pálca")
    )
}

data class PetData(
    val characterId: String = "owl", // "owl", "fox", "bear"
    val name: String = "Bubi",
    val level: Int = 1,
    val xp: Int = 0,
    val happiness: Int = 100,
    val stars: Int = 120,
    val totalStarsEarned: Int = 0,
    val equippedHat: String? = "hat_bow",
    val equippedGlasses: String? = null,
    val equippedAccessory: String? = null,
    val unlockedItemIds: Set<String> = setOf("hat_bow")
)

typealias Pet = PetData

data class PetCharacter(val id: String, val icon: String, val defaultName: String, val description: String)

object PetCharacters {
    val all = listOf(
        PetCharacter("owl", "🦉", "Bubi", "Bölcs Bubi, a bagoly"),
        PetCharacter("fox", "🦊", "Lili", "Kíváncsi Lili, a róka"),
        PetCharacter("bear", "🐻", "Misi", "Bátor Misi, a maci")
    )

    fun icon(id: String): String = all.firstOrNull { it.id == id }?.icon ?: "🦉"
}

/** Pajtás-szabályok, Android-függőség nélkül (unit tesztelhető). */
object CompanionRules {
    const val XP_PER_LEVEL = 100
    const val SNACK_PRICE_STARS = 5
    const val HAPPINESS_DECAY_PER_DAY = 10
    const val MIN_HAPPINESS_AFTER_DECAY = 30

    /** XP hozzáadása szintlépéssel: 100 XP-nként eggyel nő a szint. Visszaadja: (új szint, új XP). */
    fun applyXp(level: Int, xp: Int, amount: Int): Pair<Int, Int> {
        var newLevel = level
        var newXp = xp + amount.coerceAtLeast(0)
        while (newXp >= XP_PER_LEVEL) {
            newXp -= XP_PER_LEVEL
            newLevel++
        }
        return newLevel to newXp
    }

    /** A pajtás boldogsága naponta kicsit csökken, ha nem foglalkozunk vele, de sosem lesz szomorú. */
    fun decayHappiness(happiness: Int, daysAway: Long): Int {
        if (daysAway <= 0) return happiness
        val decayed = happiness - (daysAway * HAPPINESS_DECAY_PER_DAY).toInt()
        return decayed.coerceAtLeast(minOf(happiness, MIN_HAPPINESS_AFTER_DECAY))
    }
}

class CompanionManager(context: Context) {

    private val prefs = context.getSharedPreferences("tudastar_companion", Context.MODE_PRIVATE)

    private val _petState = MutableStateFlow(loadPet())
    val petState: StateFlow<PetData> = _petState.asStateFlow()

    private fun currentDay(): Long = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())

    private fun loadPet(): PetData {
        val unlocked = prefs.getStringSet("unlocked_items", setOf("hat_bow")) ?: setOf("hat_bow")
        val lastDay = prefs.getLong("last_visit_day", currentDay())

        val pet = PetData(
            characterId = prefs.getString("char_id", "owl") ?: "owl",
            name = prefs.getString("name", "Bubi") ?: "Bubi",
            level = prefs.getInt("level", 1),
            xp = prefs.getInt("xp", 0),
            happiness = CompanionRules.decayHappiness(prefs.getInt("happiness", 100), currentDay() - lastDay),
            stars = prefs.getInt("stars", 120),
            totalStarsEarned = prefs.getInt("stars_earned_total", 0),
            equippedHat = prefs.getString("equipped_hat", "hat_bow"),
            equippedGlasses = prefs.getString("equipped_glasses", null),
            equippedAccessory = prefs.getString("equipped_acc", null),
            unlockedItemIds = HashSet(unlocked)
        )
        prefs.edit().putLong("last_visit_day", currentDay()).putInt("happiness", pet.happiness).apply()
        return pet
    }

    private fun savePet(pet: PetData) {
        prefs.edit()
            .putString("char_id", pet.characterId)
            .putString("name", pet.name)
            .putInt("level", pet.level)
            .putInt("xp", pet.xp)
            .putInt("happiness", pet.happiness)
            .putInt("stars", pet.stars)
            .putInt("stars_earned_total", pet.totalStarsEarned)
            .putString("equipped_hat", pet.equippedHat)
            .putString("equipped_glasses", pet.equippedGlasses)
            .putString("equipped_acc", pet.equippedAccessory)
            .putStringSet("unlocked_items", pet.unlockedItemIds)
            .putLong("last_visit_day", currentDay())
            .apply()
        _petState.value = pet
    }

    /** Simogatás: csak boldogságot ad, XP-t nem (XP csak tanulásért jár). */
    fun petAnimal() {
        val current = _petState.value
        savePet(current.copy(happiness = (current.happiness + 15).coerceAtMost(100)))
    }

    /** Finom falat: csillagba kerül. Hamisat ad vissza, ha nincs elég csillag. */
    fun feedSnack(): Boolean {
        val current = _petState.value
        if (current.stars < CompanionRules.SNACK_PRICE_STARS) return false
        savePet(
            current.copy(
                stars = current.stars - CompanionRules.SNACK_PRICE_STARS,
                happiness = (current.happiness + 20).coerceAtMost(100)
            )
        )
        return true
    }

    fun buyItem(item: WardrobeItem): Boolean {
        val current = _petState.value
        if (current.stars >= item.priceStars && item.id !in current.unlockedItemIds) {
            val newStars = current.stars - item.priceStars
            val newUnlocked = current.unlockedItemIds + item.id
            savePet(current.copy(stars = newStars, unlockedItemIds = newUnlocked))
            return true
        }
        return false
    }

    fun toggleEquip(item: WardrobeItem) {
        val current = _petState.value
        if (item.id !in current.unlockedItemIds) return

        val newPet = when (item.category) {
            "HAT" -> current.copy(equippedHat = if (current.equippedHat == item.id) null else item.id)
            "GLASSES" -> current.copy(equippedGlasses = if (current.equippedGlasses == item.id) null else item.id)
            "ACCESSORY" -> current.copy(equippedAccessory = if (current.equippedAccessory == item.id) null else item.id)
            else -> current
        }
        savePet(newPet)
    }

    /** Karakterválasztás: a figura nevét is a karakterhez igazítja (Bubi, Lili, Misi). */
    fun selectCharacter(charId: String) {
        val current = _petState.value
        val name = PetCharacters.all.firstOrNull { it.id == charId }?.defaultName ?: current.name
        savePet(current.copy(characterId = charId, name = name))
    }

    /** Tanulási jutalom: csillag és XP. Igazat ad vissza, ha a pajtás szintet lépett. */
    fun rewardLearning(stars: Int, xp: Int): Boolean {
        val current = _petState.value
        val (newLevel, newXp) = CompanionRules.applyXp(current.level, current.xp, xp)
        savePet(
            current.copy(
                stars = current.stars + stars,
                totalStarsEarned = current.totalStarsEarned + stars,
                level = newLevel,
                xp = newXp
            )
        )
        return newLevel > current.level
    }
}
