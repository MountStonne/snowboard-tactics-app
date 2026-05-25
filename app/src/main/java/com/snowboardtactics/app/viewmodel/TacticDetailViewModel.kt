package com.snowboardtactics.app.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snowboardtactics.app.data.ALL_TACTICS
import com.snowboardtactics.app.data.db.UserTacticDataEntity
import com.snowboardtactics.app.data.model.Language
import com.snowboardtactics.app.data.model.Tactic
import com.snowboardtactics.app.data.repository.LanguageManager
import com.snowboardtactics.app.data.repository.UserDataRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TacticDetailViewModel(
    tacticId: String,
    private val userDataRepository: UserDataRepository,
    private val languageManager: LanguageManager,
) : ViewModel() {

    val tactic: Tactic = ALL_TACTICS.firstOrNull { it.id == tacticId }
        ?: error("Unknown tactic id: $tacticId")

    val userData: StateFlow<UserTacticDataEntity?> = userDataRepository
        .observe(tactic.id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun toggleFavorite() {
        val current = userData.value?.isFavorite == true
        userDataRepository.setFavorite(tactic.id, !current)
    }

    fun setRating(rating: Int?) {
        userDataRepository.setRating(tactic.id, rating)
    }

    fun setNote(note: String) {
        userDataRepository.setNote(tactic.id, note)
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (languageManager.language.first() == Language.ZH) Language.EN else Language.ZH
            languageManager.setLanguage(next)
        }
    }

    class Factory(
        private val tacticId: String,
        private val userDataRepository: UserDataRepository,
        private val languageManager: LanguageManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TacticDetailViewModel(tacticId, userDataRepository, languageManager) as T

        companion object {
            fun fromContext(context: Context, tacticId: String) = Factory(
                tacticId,
                UserDataRepository.get(context),
                LanguageManager.get(context),
            )
        }
    }
}
