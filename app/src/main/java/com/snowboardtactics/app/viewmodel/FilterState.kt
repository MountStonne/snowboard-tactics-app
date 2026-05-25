package com.snowboardtactics.app.viewmodel

import com.snowboardtactics.app.data.model.SkillFocus

/** Snapshot of the filter sheet's selections. Default = "match everything". */
data class FilterState(
    val mainFocus: Set<SkillFocus> = emptySet(),
    val altFocus: Set<SkillFocus> = emptySet(),
    val difficultyMin: Int = 1,
    val difficultyMax: Int = 10,
    val showUnrated: Boolean = true,
    val favoritesOnly: Boolean = false,
) {
    /**
     * Number of selected/active items — used to badge the filter icon.
     * Each picked chip counts as 1; difficulty range, "show unrated off", and
     * "favorites only" each count as 1.
     */
    val activeCount: Int =
        mainFocus.size + altFocus.size +
            (if (difficultyMin != 1 || difficultyMax != 10) 1 else 0) +
            (if (!showUnrated) 1 else 0) +
            (if (favoritesOnly) 1 else 0)

    val isActive: Boolean get() = activeCount > 0
}
