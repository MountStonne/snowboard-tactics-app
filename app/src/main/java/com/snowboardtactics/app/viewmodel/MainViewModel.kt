package com.snowboardtactics.app.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snowboardtactics.app.data.ALL_TACTICS
import com.snowboardtactics.app.data.model.Language
import com.snowboardtactics.app.data.model.SkillFocus
import com.snowboardtactics.app.data.repository.LanguageManager
import com.snowboardtactics.app.data.repository.UserDataRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val userDataRepository: UserDataRepository,
    private val languageManager: LanguageManager,
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow<DrawerCategory>(DrawerCategory.All)
    val selectedCategory: StateFlow<DrawerCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filter = MutableStateFlow(FilterState())
    val filter: StateFlow<FilterState> = _filter.asStateFlow()

    /** Number of favorited tactics — drives the drawer's "Favorites (N)" badge. */
    val favoritesCount: StateFlow<Int> = userDataRepository.allUserData
        .map { map -> map.values.count { it.isFavorite } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** The filtered/searched list of tactics, reactive to all state inputs. */
    val entries: StateFlow<List<TacticListEntry>> = combine(
        _selectedCategory,
        _searchQuery,
        _filter,
        userDataRepository.allUserData,
        languageManager.language,
    ) { category, query, filter, userData, language ->
        ALL_TACTICS
            .map { t ->
                val u = userData[t.id]
                TacticListEntry(
                    tactic = t,
                    isFavorite = u?.isFavorite == true,
                    rating = u?.rating,
                )
            }
            .filter { entry ->
                matchesCategory(entry, category) &&
                    matchesSearch(entry, query, language) &&
                    matchesFilter(entry, filter)
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectCategory(category: DrawerCategory) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: FilterState) {
        _filter.value = filter
    }

    fun toggleFavorite(tacticId: String) {
        val current = entries.value.firstOrNull { it.tactic.id == tacticId }?.isFavorite ?: false
        userDataRepository.setFavorite(tacticId, !current)
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (languageManager.language.first() == Language.ZH) Language.EN else Language.ZH
            languageManager.setLanguage(next)
        }
    }

    private fun matchesCategory(entry: TacticListEntry, category: DrawerCategory): Boolean =
        when (category) {
            DrawerCategory.All -> true
            DrawerCategory.FavoritesOnly -> entry.isFavorite
            is DrawerCategory.Focus -> entry.tactic.mainFocus == category.focus
        }

    private fun matchesSearch(entry: TacticListEntry, query: String, language: Language): Boolean {
        if (query.isBlank()) return true
        val q = query.trim().lowercase()
        return entry.tactic.name.get(language).lowercase().contains(q)
    }

    private fun matchesFilter(entry: TacticListEntry, f: FilterState): Boolean {
        if (f.mainFocus.isNotEmpty() && entry.tactic.mainFocus !in f.mainFocus) return false
        if (f.altFocus.isNotEmpty() && entry.tactic.altFocus.none { it in f.altFocus }) return false
        if (f.favoritesOnly && !entry.isFavorite) return false
        val rating = entry.rating
        if (rating == null) {
            if (!f.showUnrated) return false
        } else {
            if (rating < f.difficultyMin || rating > f.difficultyMax) return false
        }
        return true
    }

    class Factory(
        private val userDataRepository: UserDataRepository,
        private val languageManager: LanguageManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MainViewModel(userDataRepository, languageManager) as T

        companion object {
            fun fromContext(context: Context) = Factory(
                UserDataRepository.get(context),
                LanguageManager.get(context),
            )
        }
    }
}

/** Count of tactics per main focus — for drawer badges. Precomputed at init. */
val TACTIC_COUNTS_BY_FOCUS: Map<SkillFocus, Int> =
    ALL_TACTICS.groupingBy { it.mainFocus }.eachCount()
