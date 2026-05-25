package com.snowboardtactics.app.data.model

enum class Language(val code: String) {
    EN("en"),
    ZH("zh");

    companion object {
        fun fromCode(code: String?): Language = entries.firstOrNull { it.code == code } ?: ZH
    }
}
