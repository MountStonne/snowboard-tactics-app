package com.snowboardtactics.app.viewmodel

import com.snowboardtactics.app.data.model.Tactic

/** Row shown in the list — tactic content joined with the user's data for it. */
data class TacticListEntry(
    val tactic: Tactic,
    val isFavorite: Boolean,
    val rating: Int?,
)
