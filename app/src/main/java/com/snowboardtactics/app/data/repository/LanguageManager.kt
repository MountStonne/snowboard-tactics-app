package com.snowboardtactics.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.snowboardtactics.app.data.model.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.languageDataStore by preferencesDataStore(name = "settings")
private val KEY_LANGUAGE = stringPreferencesKey("language")

class LanguageManager(private val context: Context) {

    // Cold flow of the current language. Defaults to ZH when nothing is stored.
    val language: Flow<Language> = context.languageDataStore.data.map { prefs ->
        Language.fromCode(prefs[KEY_LANGUAGE])
    }

    suspend fun setLanguage(language: Language) {
        context.languageDataStore.edit { it[KEY_LANGUAGE] = language.code }
    }

    companion object {
        @Volatile
        private var INSTANCE: LanguageManager? = null

        fun get(context: Context): LanguageManager =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: LanguageManager(context.applicationContext).also { INSTANCE = it }
            }
    }
}
