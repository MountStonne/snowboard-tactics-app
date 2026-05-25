package com.snowboardtactics.app.data.model

enum class SkillFocus(val en: String, val zh: String) {
    EDGING("Edging", "用刃"),
    PIVOT("Pivot", "轴转"),
    POSITION_AND_BALANCE("Position & Balance", "站姿与平衡"),
    PRESSURE("Pressure", "压力"),
    TIMING_AND_COORDINATION("Timing & Coordination", "时机与协调性");

    fun label(language: Language): String = when (language) {
        Language.EN -> en
        Language.ZH -> zh
    }

    companion object {
        // Tolerant lookup used by the Excel→Kotlin generator and by import code.
        // Accepts EN, ZH, and a few common variants ("Pivot/Steering", "轴转 (Pivot)", etc.).
        fun fromAny(raw: String): SkillFocus? {
            val s = raw.trim()
                .substringBefore('(').trim()       // strip "(English)" suffix in ZH file
                .replace("/Steering", "")          // "Pivot/Steering" → "Pivot"
                .trim()
            return entries.firstOrNull {
                it.en.equals(s, ignoreCase = true) || it.zh == s
            }
        }
    }
}
