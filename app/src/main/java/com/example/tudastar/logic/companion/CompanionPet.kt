package com.example.tudastar.logic.companion

import android.content.Context
import com.example.tudastar.data.model.Category
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WardrobeItem(
    val id: String,
    val name: String,
    val icon: String,
    val category: String, // "HAT", "GLASSES", "ACCESSORY"
    val priceStars: Int,
    val description: String
)

/**
 * A gardrób árai a tanulási jutalmakhoz igazítva: egy átlagos tanulós nap (2 kártya, egy kvíz,
 * egy próbadolgozat, egy-két játék, napi küldetés) kb. 60–90 csillagot hoz, így egy alap tárgy
 * egy nap, a különlegesek egy-két hét tanulás.
 */
object PetWardrobeCatalog {
    val items = listOf(
        // FEJFEDŐK
        WardrobeItem("hat_bow", "Masni", "🎀", "HAT", 0, "Az első ajándék a pajtásodtól"),
        WardrobeItem("hat_cap", "Sportos Sapka", "🧢", "HAT", 80, "Hátrafelé fordított laza sapka"),
        WardrobeItem("hat_flowers", "Virágkoszorú", "🌼", "HAT", 120, "Mezei virágokból font koszorú"),
        WardrobeItem("hat_headphones", "Fejhallgató", "🎧", "HAT", 260, "Zenehallgatáshoz tanulás után"),
        WardrobeItem("hat_wizard", "Varázslósüveg", "🧙‍♀️", "HAT", 350, "Csillagokkal díszített süveg"),
        WardrobeItem("hat_astro", "Űrhajós Sisak", "🧑‍🚀", "HAT", 500, "Üvegrostos sisak az űrkutatáshoz"),
        WardrobeItem("hat_crown", "Királyi Korona", "👑", "HAT", 650, "Aranykorona drágakövekkel – a legnagyobb kincs"),

        // SZEMÜVEGEK
        WardrobeItem("glass_prof", "Bölcs Szemüveg", "👓", "GLASSES", 150, "Kerek szemüveg a komoly olvasáshoz"),
        WardrobeItem("glass_cool", "Vagány Napszemüveg", "😎", "GLASSES", 180, "Fekete lencsés napszemüveg"),
        WardrobeItem("glass_heart", "Szívecskés Szemüveg", "💖", "GLASSES", 220, "Szív alakú divatszemüveg"),
        WardrobeItem("glass_star", "Csillagszemüveg", "🤩", "GLASSES", 320, "Ha minden csillag a tiéd"),

        // KIEGÉSZÍTŐK
        WardrobeItem("acc_flower", "Vadvirág Csokor", "🌺", "ACCESSORY", 70, "Illatos mezei virágok"),
        WardrobeItem("acc_book", "Aranylexikon", "📚", "ACCESSORY", 180, "A tudás vastag könyve"),
        WardrobeItem("acc_palette", "Festőpaletta", "🎨", "ACCESSORY", 220, "Kis művészeknek"),
        WardrobeItem("acc_telescope", "Távcső", "🔭", "ACCESSORY", 300, "A csillagok kutatásához"),
        WardrobeItem("acc_medal", "Bajnoki Aranyérem", "🥇", "ACCESSORY", 400, "Csillogó első helyezett medál"),
        WardrobeItem("acc_wand", "Csillagpálca", "✨", "ACCESSORY", 450, "Varázslatos szikrákat szóró pálca"),
        WardrobeItem("acc_trophy", "Tudásserleg", "🏆", "ACCESSORY", 600, "Csak az igazi tudásbajnokoknak")
    )
}

data class PetData(
    val characterId: String = "owl", // "owl", "fox", "bear"
    val name: String = "Bubi",
    val level: Int = 1,
    val xp: Int = 0,
    val happiness: Int = 100,
    val stars: Int = CompanionRules.STARTING_STARS,
    val totalStarsEarned: Int = 0,
    val equippedHat: String? = "hat_bow",
    val equippedGlasses: String? = null,
    val equippedAccessory: String? = null,
    val unlockedItemIds: Set<String> = setOf("hat_bow"),
    val unlockedTopics: Set<String> = emptySet(),
    val unlockedPalettes: Set<String> = emptySet(),
    val unlockedBackgrounds: Set<String> = emptySet(),
    val needs: PetNeeds = PetNeeds.FULL,
    val sleepingUntil: Long = 0L,
    val unlockedRoomItems: Set<String> = emptySet(),
    val room: Map<RoomSlot, String> = emptyMap()
) {
    val isSleeping: Boolean get() = sleepingUntil > System.currentTimeMillis()
    val urgentNeed: PetNeed? get() = PetCareRules.mostUrgent(needs)
}

/** Gondozás eredménye. */
enum class CareResult { OK, NOT_NEEDED, NO_STARS, SLEEPING }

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

    /** Kezdő csillagegyenleg új telepítéskor és új gyerekprofilnál. */
    const val STARTING_STARS = 50

    /** A tanulás a pajtásnak is örömet okoz. */
    const val LEARNING_FUN_BONUS = 5f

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
}

class CompanionManager(context: Context, prefsName: String = "tudastar_companion") {

    private val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val _petState = MutableStateFlow(loadPet())
    val petState: StateFlow<PetData> = _petState.asStateFlow()

    private fun loadNeeds(): PetNeeds =
        PetNeeds(PetNeed.entries.associateWith { prefs.getFloat("need_${it.name}", 100f) })

    /**
     * A szükségletek valós idejű csökkenése a legutóbbi frissítés óta (akkor is, ha az app zárva volt).
     * Ha közben lejárt az alvás, a pajtás kipihenten ébred.
     */
    private fun withElapsedTime(pet: PetData, now: Long = System.currentTimeMillis()): PetData {
        val last = prefs.getLong("needs_updated", now)
        val hours = (now - last).coerceAtLeast(0) / 3_600_000f
        var needs = PetCareRules.decay(pet.needs, hours, sleeping = pet.sleepingUntil > last)
        var sleepingUntil = pet.sleepingUntil
        if (sleepingUntil in 1..now) {
            needs = needs.with(PetNeed.ENERGY, 100f)
            sleepingUntil = 0L
        }
        return pet.copy(needs = needs, sleepingUntil = sleepingUntil, happiness = PetCareRules.mood(needs))
    }

    private fun loadPet(): PetData {
        val unlocked = prefs.getStringSet("unlocked_items", setOf("hat_bow")) ?: setOf("hat_bow")

        val pet = PetData(
            characterId = prefs.getString("char_id", "owl") ?: "owl",
            name = prefs.getString("name", "Bubi") ?: "Bubi",
            level = prefs.getInt("level", 1),
            xp = prefs.getInt("xp", 0),
            happiness = prefs.getInt("happiness", 100),
            stars = prefs.getInt("stars", CompanionRules.STARTING_STARS),
            totalStarsEarned = prefs.getInt("stars_earned_total", 0),
            equippedHat = prefs.getString("equipped_hat", "hat_bow"),
            equippedGlasses = prefs.getString("equipped_glasses", null),
            equippedAccessory = prefs.getString("equipped_acc", null),
            unlockedItemIds = HashSet(unlocked),
            unlockedTopics = HashSet(prefs.getStringSet("unlocked_topics", emptySet()) ?: emptySet()),
            unlockedPalettes = HashSet(prefs.getStringSet("unlocked_palettes", emptySet()) ?: emptySet()),
            unlockedBackgrounds = HashSet(prefs.getStringSet("unlocked_backgrounds", emptySet()) ?: emptySet()),
            needs = loadNeeds(),
            sleepingUntil = prefs.getLong("sleeping_until", 0L),
            unlockedRoomItems = HashSet(prefs.getStringSet("unlocked_room", emptySet()) ?: emptySet()),
            room = (prefs.getString("room", "") ?: "").split(",").filter { ":" in it }.associate {
                val (slot, id) = it.split(":", limit = 2)
                RoomSlot.valueOf(slot) to id
            }
        )
        return withElapsedTime(pet)
    }

    /** A szükségletek frissítése (a pajtás képernyője percenként hívja). */
    fun refreshNeeds() = savePet(withElapsedTime(_petState.value))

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
            .putStringSet("unlocked_topics", pet.unlockedTopics)
            .putStringSet("unlocked_palettes", pet.unlockedPalettes)
            .putStringSet("unlocked_backgrounds", pet.unlockedBackgrounds)
            .putLong("sleeping_until", pet.sleepingUntil)
            .putStringSet("unlocked_room", pet.unlockedRoomItems)
            .putString("room", pet.room.entries.joinToString(",") { "${it.key.name}:${it.value}" })
            .putLong("needs_updated", System.currentTimeMillis())
            .apply {
                PetNeed.entries.forEach { putFloat("need_${it.name}", pet.needs[it]) }
            }
            .apply()
        _petState.value = pet
    }

    /** Gondozás (etetés, itatás, fürdetés, játék, simogatás). XP nem jár érte – XP csak tanulásért jár. */
    fun care(action: CareAction): CareResult {
        val current = withElapsedTime(_petState.value)
        if (current.isSleeping) return CareResult.SLEEPING
        if (!PetCareRules.isNeeded(action, current.needs)) return CareResult.NOT_NEEDED
        if (current.stars < action.price) return CareResult.NO_STARS
        val needs = PetCareRules.apply(action, current.needs)
        savePet(current.copy(stars = current.stars - action.price, needs = needs, happiness = PetCareRules.mood(needs)))
        return CareResult.OK
    }

    /** Altatás: rövid alvás, utána a pajtás kipihenten ébred. */
    fun sleep(): CareResult {
        val current = withElapsedTime(_petState.value)
        if (current.isSleeping) return CareResult.SLEEPING
        if (current.needs[PetNeed.ENERGY] >= PetCareRules.SATISFIED_ABOVE) return CareResult.NOT_NEEDED
        savePet(current.copy(sleepingUntil = System.currentTimeMillis() + PetCareRules.SLEEP_MILLIS))
        return CareResult.OK
    }

    fun buyRoomItem(item: RoomItem): Boolean {
        val current = _petState.value
        if (item.id in current.unlockedRoomItems) return true
        if (current.stars < item.price) return false
        savePet(current.copy(
            stars = current.stars - item.price,
            unlockedRoomItems = current.unlockedRoomItems + item.id,
            room = current.room + (item.slot to item.id)
        ))
        return true
    }

    /** Megvett bútor ki/be helyezése a szobában (helyenként egy tárgy). */
    fun toggleRoomItem(item: RoomItem) {
        val current = _petState.value
        if (item.id !in current.unlockedRoomItems) return
        val room = if (current.room[item.slot] == item.id) current.room - item.slot else current.room + (item.slot to item.id)
        savePet(current.copy(room = room))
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

    /** Téma feloldása csillagért. Hamisat ad vissza, ha nincs elég csillag. */
    fun unlockTopic(topicId: String, price: Int): Boolean {
        val current = _petState.value
        if (topicId in current.unlockedTopics) return true
        if (current.stars < price) return false
        savePet(current.copy(stars = current.stars - price, unlockedTopics = current.unlockedTopics + topicId))
        return true
    }

    /** Kinézet (színpaletta) feloldása csillagért. Hamisat ad vissza, ha nincs elég csillag. */
    fun unlockPalette(paletteId: String, price: Int): Boolean {
        val current = _petState.value
        if (paletteId in current.unlockedPalettes) return true
        if (current.stars < price) return false
        savePet(current.copy(stars = current.stars - price, unlockedPalettes = current.unlockedPalettes + paletteId))
        return true
    }

    /** Háttér feloldása csillagért. Hamisat ad vissza, ha nincs elég csillag. */
    fun unlockBackground(backgroundId: String, price: Int): Boolean {
        val current = _petState.value
        if (backgroundId in current.unlockedBackgrounds) return true
        if (current.stars < price) return false
        savePet(current.copy(stars = current.stars - price, unlockedBackgrounds = current.unlockedBackgrounds + backgroundId))
        return true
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

    /** A pajtás örül (pl. amikor tanítottunk neki valamit). */
    fun cheer() {
        val current = withElapsedTime(_petState.value)
        val needs = current.needs.with(PetNeed.FUN, current.needs[PetNeed.FUN] + 20f)
        savePet(current.copy(needs = needs, happiness = PetCareRules.mood(needs)))
    }

    /** Tanulási jutalom: csillag és XP. Igazat ad vissza, ha a pajtás szintet lépett. */
    fun rewardLearning(stars: Int, xp: Int): Boolean {
        val current = _petState.value
        val (newLevel, newXp) = CompanionRules.applyXp(current.level, current.xp, xp)
        val needs = current.needs.with(PetNeed.FUN, current.needs[PetNeed.FUN] + CompanionRules.LEARNING_FUN_BONUS)
        savePet(
            current.copy(
                stars = current.stars + stars,
                totalStarsEarned = current.totalStarsEarned + stars,
                level = newLevel,
                xp = newXp,
                needs = needs,
                happiness = PetCareRules.mood(needs)
            )
        )
        return newLevel > current.level
    }
}

/** Elérhető-e a téma: ingyenes, a szülő mindet feloldotta, vagy csillagért már feloldották. */
fun Category.isUnlockedFor(pet: PetData, allTopicsFree: Boolean): Boolean =
    unlockPrice == 0 || allTopicsFree || name in pet.unlockedTopics
