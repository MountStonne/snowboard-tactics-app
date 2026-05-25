package com.snowboardtactics.app.util

import androidx.compose.runtime.compositionLocalOf
import com.snowboardtactics.app.data.model.Language

/**
 * Current UI language, read by composables via `LocalLanguage.current`.
 * MainActivity collects it from [com.snowboardtactics.app.data.repository.LanguageManager]
 * and provides it via [androidx.compose.runtime.CompositionLocalProvider].
 */
val LocalLanguage = compositionLocalOf<Language> {
    error("LocalLanguage not provided — wrap your UI in CompositionLocalProvider(LocalLanguage provides …)")
}
