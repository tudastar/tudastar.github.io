package com.example.tudastar.logic.progress

import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import kotlin.math.pow
import kotlin.random.Random

/**
 * Okos ajánlás a Felfedezés listához: súlyozott véletlen sorrend (Efraimidis–Spirakis-módszer).
 * Előrébb kerülnek az olvasatlan kártyák, a gyenge témák (ahol sokat hibázott), a tanmenet és a
 * saját kártyák; a kétszer vagy többször olvasott kártyák jócskán hátrébb (de nem tűnnek el).
 */
object Recommendation {

    fun weight(card: Card, weakCategories: Set<Category>): Double {
        var w = when {
            card.readCount == 0 && !card.isRead -> 3.0
            card.readCount <= 1 -> 1.0
            else -> 0.15
        }
        if (card.category in weakCategories) w *= 1.5
        if (card.isCurriculum) w *= 1.4
        if (card.isCustom) w *= 1.3
        return w
    }

    /** A kártyák sorrendje: nagyobb súly nagyobb eséllyel előrébb, de minden frissítéskor más. */
    fun order(cards: List<Card>, weakCategories: Set<Category>, random: Random = Random.Default): List<Card> =
        // A kulcsot kártyánként egyszer kell kisorsolni (a rendező többször is lekérdezné)
        cards.map { it to random.nextDouble().pow(1.0 / weight(it, weakCategories)) }
            .sortedByDescending { it.second }
            .map { it.first }
}
