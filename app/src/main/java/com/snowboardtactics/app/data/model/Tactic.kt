package com.snowboardtactics.app.data.model

data class Tactic(
    val id: String,
    val name: LocalizedText,
    val what: LocalizedText,
    val why: LocalizedText,
    val how: LocalizedText,
    val mainFocus: SkillFocus,
    val altFocus: List<SkillFocus>
)
