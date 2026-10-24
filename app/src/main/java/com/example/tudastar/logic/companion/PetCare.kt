package com.example.tudastar.logic.companion

/**
 * Tamagocsi-szerű pajtás: öt szükséglet, amelyek valós időben csökkennek (akkor is, ha az app zárva van).
 * A pajtás mindig a legsürgetőbb szükségletét kéri; elhanyagolva szomorú és "beteg" lesz, de soha nem hal meg.
 */
enum class PetNeed(val label: String, val emoji: String, val request: String, val lossPerHour: Float) {
    FOOD("Jóllakottság", "🍎", "Éhes vagyok! Adsz valamit enni? 🍎", 100f / 24f),
    WATER("Innivaló", "💧", "Úgy innék valamit! 💧", 100f / 18f),
    ENERGY("Energia", "⚡", "Fáradt vagyok, altass el! 😴", 100f / 36f),
    HYGIENE("Tisztaság", "🛁", "Fürdenék egyet! 🛁", 100f / 50f),
    FUN("Jókedv", "🎾", "Unatkozom, játssz velem! 🎾", 100f / 25f)
}

/** A szükségletek 0–100 között (100 = teljesen rendben). */
data class PetNeeds(val values: Map<PetNeed, Float>) {
    operator fun get(need: PetNeed): Float = values[need] ?: 100f

    fun with(need: PetNeed, value: Float) = PetNeeds(values + (need to value.coerceIn(0f, 100f)))

    companion object {
        val FULL = PetNeeds(PetNeed.entries.associateWith { 100f })
    }
}

/** Gondozó művelet: ára csillagban és hatása a szükségletekre. */
enum class CareAction(val label: String, val emoji: String, val price: Int, val effects: Map<PetNeed, Float>, val thanks: String) {
    APPLE("Alma", "🍎", 2, mapOf(PetNeed.FOOD to 25f), "Nyamm, ropogós alma!"),
    SANDWICH("Szendvics", "🥪", 4, mapOf(PetNeed.FOOD to 45f), "Ez aztán laktató volt, köszönöm!"),
    STRAWBERRY("Eper", "🍓", 3, mapOf(PetNeed.FOOD to 20f, PetNeed.FUN to 10f), "Hmm, édes eper, a kedvencem!"),
    WATER("Víz", "💧", 0, mapOf(PetNeed.WATER to 35f), "Glugy-glugy, de jólesett!"),
    COCOA("Kakaó", "🥛", 2, mapOf(PetNeed.WATER to 60f, PetNeed.FUN to 5f), "Finom meleg kakaó, köszi!"),
    BATH("Fürdetés", "🛁", 0, mapOf(PetNeed.HYGIENE to 100f), "Buborékos fürdő! Most olyan tiszta vagyok! 🫧"),
    PLAY("Labdázás", "🎾", 0, mapOf(PetNeed.FUN to 25f, PetNeed.ENERGY to -10f), "Hurrá, labdázzunk még!"),
    CUDDLE("Simogatás", "💕", 0, mapOf(PetNeed.FUN to 10f), "Annyira szeretlek!")
}

object PetCareRules {
    const val SLEEP_MILLIS = 45_000L
    const val URGENT_BELOW = 40f
    const val SATISFIED_ABOVE = 95f

    /** Az eltelt idő alatti csökkenés. Alvás közben az energia nem fogy. */
    fun decay(needs: PetNeeds, hours: Float, sleeping: Boolean = false): PetNeeds {
        if (hours <= 0f) return needs
        return PetNeeds(PetNeed.entries.associateWith { need ->
            val loss = if (sleeping && need == PetNeed.ENERGY) 0f else need.lossPerHour * hours
            (needs[need] - loss).coerceIn(0f, 100f)
        })
    }

    /** Hangulat 0–100: az átlag, de egy nagyon alacsony szükséglet erősen lehúzza. */
    fun mood(needs: PetNeeds): Int {
        val avg = PetNeed.entries.map { needs[it] }.average().toFloat()
        val lowest = PetNeed.entries.minOf { needs[it] }
        return ((avg * 0.6f + lowest * 0.4f)).toInt().coerceIn(0, 100)
    }

    /** A legsürgetőbb kérés (ha van szükséglet a sürgősségi határ alatt). */
    fun mostUrgent(needs: PetNeeds): PetNeed? =
        PetNeed.entries.filter { needs[it] < URGENT_BELOW }.minByOrNull { needs[it] }

    fun isSick(needs: PetNeeds): Boolean = PetNeed.entries.any { needs[it] <= 0f }

    /** Van-e értelme a gondozásnak (ha minden érintett szükséglet tele van, nem fogad el többet). */
    fun isNeeded(action: CareAction, needs: PetNeeds): Boolean =
        action.effects.filterValues { it > 0 }.keys.any { needs[it] < SATISFIED_ABOVE }

    fun apply(action: CareAction, needs: PetNeeds): PetNeeds =
        action.effects.entries.fold(needs) { acc, (need, delta) -> acc.with(need, acc[need] + delta) }
}

/** A pajtás szobájának helyei. */
enum class RoomSlot(val label: String) {
    WALL_LEFT("Fal (bal)"),
    WALL_RIGHT("Fal (jobb)"),
    BED("Ágy"),
    PLANT("Növény"),
    LAMP("Lámpa"),
    TOY("Játék")
}

data class RoomItem(val id: String, val name: String, val icon: String, val slot: RoomSlot, val price: Int)

object RoomCatalog {
    val items = listOf(
        RoomItem("wall_picture", "Festmény", "🖼️", RoomSlot.WALL_LEFT, 60),
        RoomItem("wall_window", "Ablak", "🪟", RoomSlot.WALL_LEFT, 90),
        RoomItem("wall_rainbow", "Szivárvány", "🌈", RoomSlot.WALL_LEFT, 140),
        RoomItem("shelf_books", "Könyvespolc", "📚", RoomSlot.WALL_RIGHT, 150),
        RoomItem("shelf_planet", "Bolygómodell", "🪐", RoomSlot.WALL_RIGHT, 180),
        RoomItem("shelf_stars", "Csillagfüzér", "🌟", RoomSlot.WALL_RIGHT, 130),
        RoomItem("bed_bed", "Puha ágy", "🛏️", RoomSlot.BED, 200),
        RoomItem("bed_sofa", "Kanapé", "🛋️", RoomSlot.BED, 240),
        RoomItem("plant_pot", "Cserepes növény", "🪴", RoomSlot.PLANT, 80),
        RoomItem("plant_sunflower", "Napraforgó", "🌻", RoomSlot.PLANT, 100),
        RoomItem("plant_cactus", "Kaktusz", "🌵", RoomSlot.PLANT, 90),
        RoomItem("lamp_bulb", "Lámpa", "💡", RoomSlot.LAMP, 70),
        RoomItem("lamp_lantern", "Lampion", "🏮", RoomSlot.LAMP, 110),
        RoomItem("toy_teddy", "Plüssmaci", "🧸", RoomSlot.TOY, 120),
        RoomItem("toy_ball", "Labda", "⚽", RoomSlot.TOY, 70),
        RoomItem("toy_kite", "Papírsárkány", "🪁", RoomSlot.TOY, 150),
        RoomItem("toy_puzzle", "Kirakó", "🧩", RoomSlot.TOY, 90)
    )

    fun byId(id: String?) = items.firstOrNull { it.id == id }
}
