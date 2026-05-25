package com.snowboardtactics.app.viewmodel

import com.snowboardtactics.app.data.model.SkillFocus

sealed interface DrawerCategory {
    data object All : DrawerCategory
    data class Focus(val focus: SkillFocus) : DrawerCategory
    data object FavoritesOnly : DrawerCategory
}
