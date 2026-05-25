package com.snowboardtactics.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.snowboardtactics.app.data.ALL_TACTICS
import com.snowboardtactics.app.data.model.SkillFocus
import com.snowboardtactics.app.util.LocalLanguage
import com.snowboardtactics.app.util.UiStrings
import com.snowboardtactics.app.viewmodel.DrawerCategory
import com.snowboardtactics.app.viewmodel.TACTIC_COUNTS_BY_FOCUS

@Composable
fun DrawerContent(
    // ModalDrawerSheet MUST receive the same DrawerState that ModalNavigationDrawer
    // owns. Without it, Android 13+ predictive-back doesn't register the drawer's
    // BackHandler correctly when navigating LIST -> DETAIL/SETTINGS -> back. There's
    // a ~2s reconciliation window where the system's OnBackPressedDispatcher is in
    // an inconsistent state, and tapping the hamburger during that window
    // white-screens the app. Wiring drawerState all the way through fixes it.
    drawerState: DrawerState,
    selected: DrawerCategory,
    favoritesCount: Int,
    onCategoryClick: (DrawerCategory) -> Unit,
    onSettingsClick: () -> Unit,
) {
    val language = LocalLanguage.current
    ModalDrawerSheet(drawerState = drawerState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = UiStrings.appName.get(language),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
            Text(
                text = UiStrings.drawerSectionCategories.get(language),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )

            DrawerRow(
                label = "${UiStrings.allTactics.get(language)} (${ALL_TACTICS.size})",
                icon = { androidx.compose.material3.Icon(Icons.Outlined.Apps, contentDescription = null) },
                selected = selected is DrawerCategory.All,
                onClick = { onCategoryClick(DrawerCategory.All) },
            )

            SkillFocus.entries.forEach { focus ->
                val count = TACTIC_COUNTS_BY_FOCUS[focus] ?: 0
                DrawerRow(
                    label = "${focus.label(language)} ($count)",
                    icon = null,
                    selected = selected is DrawerCategory.Focus && selected.focus == focus,
                    onClick = { onCategoryClick(DrawerCategory.Focus(focus)) },
                )
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))

            DrawerRow(
                label = "${UiStrings.favorites.get(language)} ($favoritesCount)",
                icon = { androidx.compose.material3.Icon(Icons.Filled.Star, contentDescription = null) },
                selected = selected is DrawerCategory.FavoritesOnly,
                onClick = { onCategoryClick(DrawerCategory.FavoritesOnly) },
            )

            DrawerRow(
                label = UiStrings.settings.get(language),
                icon = { androidx.compose.material3.Icon(Icons.Filled.Settings, contentDescription = null) },
                selected = false,
                onClick = onSettingsClick,
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DrawerRow(
    label: String,
    icon: (@Composable () -> Unit)?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(label) },
        icon = icon,
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding).fillMaxWidth(),
    )
}
