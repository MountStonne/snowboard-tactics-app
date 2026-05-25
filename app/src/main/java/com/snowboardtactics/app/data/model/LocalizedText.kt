package com.snowboardtactics.app.data.model

data class LocalizedText(val en: String, val zh: String) {
    fun get(language: Language): String = when (language) {
        Language.EN -> en
        Language.ZH -> zh
    }
}
