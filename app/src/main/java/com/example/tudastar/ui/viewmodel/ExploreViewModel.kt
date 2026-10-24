package com.example.tudastar.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tudastar.data.model.Card
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.repository.TudastarRepository
import com.example.tudastar.logic.companion.CompanionManager
import com.example.tudastar.logic.companion.isUnlockedFor
import com.example.tudastar.logic.parent.ParentSettings
import com.example.tudastar.logic.progress.Recommendation
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A Felfedezés fül szűrői (SavedStateHandle-ben, így a folyamat leállítását is túlélik) és a kártyalista. */
class ExploreViewModel(
    private val repository: TudastarRepository,
    private val companionManager: CompanionManager,
    private val parentSettings: ParentSettings,
    private val handle: SavedStateHandle
) : ViewModel() {

    /** Elérhető-e a téma (ingyenes, csillagért feloldott, vagy a szülő mindet feloldotta). */
    fun isUnlocked(category: Category): Boolean =
        category.isUnlockedFor(companionManager.petState.value, parentSettings.allTopicsFree)

    var searchQuery by mutableStateOf(handle.get<String>("query") ?: "")
        private set
    var selectedCategory by mutableStateOf(handle.get<String>("category")?.let { Category.fromString(it) })
        private set
    var onlyCurriculum by mutableStateOf(handle.get<Boolean>("curriculum") ?: false)
        private set

    var cards by mutableStateOf<List<Card>>(emptyList())
        private set
    var isLoading by mutableStateOf(true)
        private set
    var isRefreshing by mutableStateOf(false)
        private set

    private var loadJob: Job? = null

    /**
     * A böngészett kártyák véletlen sorrendje (kártya-azonosító -> hely). Témaváltáskor és frissítéskor
     * újrakeveredik; visszalépéskor megmarad, hogy a gyerek ne veszítse el, hol tartott.
     */
    private var order: Map<String, Int> = emptyMap()

    fun updateQuery(query: String) {
        searchQuery = query
        handle["query"] = query
        reload(debounce = true)
    }

    fun updateCategory(category: Category?) {
        selectedCategory = category
        handle["category"] = category?.name
        reload(reshuffle = true)
    }

    fun toggleCurriculum() {
        onlyCurriculum = !onlyCurriculum
        handle["curriculum"] = onlyCurriculum
        reload(reshuffle = true)
    }

    /** Lehúzásos frissítés: újratöltés új, véletlen sorrenddel. */
    fun refresh() {
        isRefreshing = true
        reload(reshuffle = true)
    }

    /** Mentés/mentés törlése közvetlenül a listából (a sorrend nem változik). */
    fun toggleBookmark(card: Card) {
        viewModelScope.launch {
            val bookmarked = repository.toggleBookmark(card.id)
            cards = cards.map { if (it.id == card.id) it.copy(isBookmarked = bookmarked) else it }
        }
    }

    /**
     * Újratöltés (pl. visszatéréskor, hogy az olvasott/mentett jelölések frissek legyenek).
     * Böngészéskor a kártyák véletlen sorrendben jönnek (hogy ne mindig az első néhány kártyát olvassa);
     * keresésnél relevancia szerint (a címben talált kártyák elöl).
     */
    fun reload(debounce: Boolean = false, reshuffle: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            // Gépelés közben nem keresünk minden betűre
            if (debounce) delay(250)
            if (cards.isEmpty()) isLoading = true
            cards = if (searchQuery.isNotBlank()) {
                // Keresésnél minden kártya látszik (a zárolt témáké lakattal)
                repository.search(searchQuery, selectedCategory, onlyCurriculum)
            } else {
                val loaded = repository.getCards(selectedCategory, onlyCurriculum).filter { isUnlocked(it.category) }
                if (reshuffle || order.isEmpty() || loaded.any { it.id !in order }) {
                    // Okos ajánlás: olvasatlan, gyenge téma, tanmenet előrébb; a sokszor olvasott hátrébb
                    val weak = repository.getWeakCategories().toSet()
                    order = Recommendation.order(loaded, weak).mapIndexed { index, card -> card.id to index }.toMap()
                }
                loaded.sortedBy { order[it.id] }
            }
            isLoading = false
            isRefreshing = false
        }
    }
}
