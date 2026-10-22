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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A Felfedezés fül szűrői (SavedStateHandle-ben, így a folyamat leállítását is túlélik) és a kártyalista. */
class ExploreViewModel(
    private val repository: TudastarRepository,
    private val handle: SavedStateHandle
) : ViewModel() {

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

    private var loadJob: Job? = null

    fun updateQuery(query: String) {
        searchQuery = query
        handle["query"] = query
        reload(debounce = true)
    }

    fun updateCategory(category: Category?) {
        selectedCategory = category
        handle["category"] = category?.name
        reload()
    }

    fun toggleCurriculum() {
        onlyCurriculum = !onlyCurriculum
        handle["curriculum"] = onlyCurriculum
        reload()
    }

    /** Újratöltés (pl. visszatéréskor, hogy az olvasott/mentett jelölések frissek legyenek). */
    fun reload(debounce: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            // Gépelés közben nem keresünk minden betűre
            if (debounce) delay(250)
            if (cards.isEmpty()) isLoading = true
            cards = if (searchQuery.isNotBlank()) {
                repository.search(searchQuery, selectedCategory, onlyCurriculum)
            } else {
                repository.getCards(selectedCategory, onlyCurriculum)
            }
            isLoading = false
        }
    }
}
